package com.arthou.ducommerce.server;

import com.arthou.ducurrency.api.CurrencyBankApi;
import com.arthou.ducommerce.block.VendingBoxBlockEntity;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The single server-thread purchase path for native screens and Paybro. */
public final class CommercePurchases {
    public static final double MAX_DISTANCE_SQR = 64.0D;
    public static final int MAX_BUY_COUNT = 64;

    private CommercePurchases() {
    }

    public static boolean canAccess(ServerPlayer player, BlockPos pos) {
        return pos != null && player.isAlive() && !player.isSpectator()
            && player.serverLevel().isInWorldBounds(pos) && player.serverLevel().hasChunkAt(pos)
            && player.distanceToSqr(pos.getX() + 0.5D, pos.getY() + 0.5D, pos.getZ() + 0.5D) <= MAX_DISTANCE_SQR;
    }

    public static JsonObject buy(ServerPlayer player, BlockPos pos, int count, UUID operationId, Long expectedPrice) {
        if (!player.server.isSameThread()) {
            return failure("server_thread_required");
        }
        if (pos == null || operationId == null || count <= 0 || count > MAX_BUY_COUNT) {
            return failure("invalid_request");
        }
        if (expectedPrice != null && (expectedPrice <= 0 || expectedPrice % 100L != 0)) {
            return failure("invalid_price");
        }
        long expected = expectedPrice == null ? -1L : expectedPrice;
        String dimension = player.serverLevel().dimension().location().toString();
        CommercePurchaseData data = CommercePurchaseData.get(player.server);
        CommercePurchaseData.Receipt previous = data.get(operationId);
        if (previous != null) {
            // Check before consulting live stock/price: a retry never delivers a second item.
            return previous.matches(player.getUUID(), dimension, pos, count, expected)
                ? previous.result() : failure("operation_conflict");
        }
        if (!canAccess(player, pos)) {
            return failure("shop_unavailable");
        }
        if (!(player.serverLevel().getBlockEntity(pos) instanceof VendingBoxBlockEntity shop)) {
            return failure("shop_unavailable");
        }
        ItemStack item = shop.getSaleItem();
        UUID owner = shop.getOwnerId();
        if (owner == null || item.isEmpty()) {
            return failure("not_configured");
        }
        if (shop.isOwner(player)) {
            return failure("owner_buy_denied");
        }
        if (count > item.getMaxStackSize()) {
            return failure("invalid_request");
        }
        long price = shop.getPriceCents();
        if (expectedPrice != null && expectedPrice != price) {
            return failure("price_changed");
        }
        long total;
        try {
            if (price <= 0 || price % 100L != 0) {
                return failure("invalid_price");
            }
            total = Math.multiplyExact(price, count);
        } catch (ArithmeticException overflow) {
            return failure("invalid_price");
        }
        if (shop.getAvailableStock() < count) {
            return failure("out_of_stock");
        }
        List<ItemStack> inventory = planInventory(player.getInventory(), item, count);
        if (inventory == null) {
            return failure("inventory_full");
        }
        if (CurrencyBankApi.balance(player.server, player.getUUID()) < total) {
            return failure("insufficient_balance");
        }
        try {
            Math.addExact(CurrencyBankApi.balance(player.server, owner), total);
        } catch (ArithmeticException overflow) {
            return failure("amount_too_large");
        }

        // Reserve stock before charging; a rejected transfer restores the original slots.
        try (VendingBoxBlockEntity.SaleReservation reserved = shop.reserveForSale(count)) {
            if (reserved.item().isEmpty()) {
                return failure("out_of_stock");
            }
            String description = count + " x " + item.getHoverName().getString() + " @ " + dimension
                + " " + pos.getX() + "," + pos.getY() + "," + pos.getZ();
            if (description.length() > 256) {
                description = description.substring(0, 256);
            }
            CurrencyBankApi.TransferResult transfer = CurrencyBankApi.transfer(player.server, player.getUUID(), owner,
                total, "commerce", description, operationId);
            if (!transfer.success()) {
                return failure(transfer.error());
            }
            JsonObject result = new JsonObject();
            result.addProperty("success", true);
            result.addProperty("operationId", operationId.toString());
            result.addProperty("receiptId", operationId.toString());
            result.addProperty("count", count);
            result.addProperty("itemName", item.getHoverName().getString());
            result.addProperty("priceCents", price);
            result.addProperty("totalCents", total);
            result.addProperty("balanceCents", transfer.senderBalanceCents());
            result.addProperty("stock", shop.getAvailableStock());
            data.record(operationId, new CommercePurchaseData.Receipt(player.getUUID(), dimension,
                pos.immutable(), count, expected, result.toString()));
            reserved.commit();
            for (int slot = 0; slot < inventory.size(); slot++) {
                player.getInventory().items.set(slot, inventory.get(slot));
            }
            player.getInventory().setChanged();
            player.inventoryMenu.broadcastChanges();
            player.containerMenu.broadcastChanges();
            return result;
        }
    }

    /** Build the exact delivery before any stock or bank change; never drop paid goods. */
    static List<ItemStack> planInventory(Inventory inventory, ItemStack item, int count) {
        List<ItemStack> planned = new ArrayList<>(inventory.items.size());
        for (ItemStack stack : inventory.items) {
            planned.add(stack.copy());
        }
        int remaining = count;
        for (ItemStack stack : planned) {
            if (!stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, item)) {
                int moved = Math.min(remaining, Math.max(0, inventory.getMaxStackSize(stack) - stack.getCount()));
                stack.grow(moved);
                remaining -= moved;
            }
        }
        for (int slot = 0; slot < planned.size() && remaining > 0; slot++) {
            if (planned.get(slot).isEmpty()) {
                int moved = Math.min(remaining, inventory.getMaxStackSize(item));
                planned.set(slot, item.copyWithCount(moved));
                remaining -= moved;
            }
        }
        return remaining == 0 ? planned : null;
    }

    public static JsonObject failure(String error) {
        JsonObject result = new JsonObject();
        result.addProperty("success", false);
        result.addProperty("error", error);
        return result;
    }
}
