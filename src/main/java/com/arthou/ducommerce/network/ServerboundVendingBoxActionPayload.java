package com.arthou.ducommerce.network;

import com.arthou.ducommerce.DuCommerce;
import com.arthou.ducommerce.api.CommercePaybroApi;
import com.arthou.ducommerce.block.VendingBoxBlockEntity;
import com.arthou.ducommerce.server.CommercePurchases;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.UUID;

public record ServerboundVendingBoxActionPayload(BlockPos pos, Action action, int slot, int count,
                                                 long valueCents, UUID operationId) implements CustomPacketPayload {

    public static final Type<ServerboundVendingBoxActionPayload> TYPE = new Type<>(DuCommerce.id("vending_box_action"));
    public static final StreamCodec<FriendlyByteBuf, ServerboundVendingBoxActionPayload> STREAM_CODEC = StreamCodec.of(
        (buffer, packet) -> {
            buffer.writeBlockPos(packet.pos);
            buffer.writeVarInt(packet.action.ordinal());
            buffer.writeVarInt(packet.slot);
            buffer.writeVarInt(packet.count);
            buffer.writeVarLong(packet.valueCents);
            buffer.writeUUID(packet.operationId);
        },
        buffer -> new ServerboundVendingBoxActionPayload(
            buffer.readBlockPos(),
            Action.fromNetwork(buffer.readVarInt()),
            buffer.readVarInt(),
            buffer.readVarInt(),
            buffer.readVarLong(),
            buffer.readUUID()
        )
    );

    @Override
    public Type<ServerboundVendingBoxActionPayload> type() {
        return TYPE;
    }

    public static void handle(ServerboundVendingBoxActionPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        if (!player.server.isSameThread() || !CommercePurchases.canAccess(player, payload.pos)) {
            return;
        }

        if (!(player.level().getBlockEntity(payload.pos) instanceof VendingBoxBlockEntity vendingBox)) {
            return;
        }

        switch (payload.action) {
            case SET_SALE_ITEM -> setSaleItem(player, payload, vendingBox);
            case CLEAR_SALE_ITEM -> clearSaleItem(player, payload, vendingBox);
            case SET_PRICE -> setPrice(player, payload, vendingBox);
            case DEPOSIT_STOCK -> depositStock(player, payload, vendingBox);
            case WITHDRAW_STOCK -> withdrawStock(player, payload, vendingBox);
            case BUY -> buy(player, payload, vendingBox);
            case INVALID -> { }
        }
    }

    private static void setSaleItem(ServerPlayer player, ServerboundVendingBoxActionPayload payload, VendingBoxBlockEntity vendingBox) {
        if (!requireOwner(player, vendingBox)) {
            return;
        }

        ItemStack stack = inventoryStack(player, payload.slot);
        if (stack.isEmpty()) {
            return;
        }

        reply(player, payload, vendingBox, vendingBox.setSaleItem(stack) ? "item_saved" : "stock_mismatch");
    }

    private static void clearSaleItem(ServerPlayer player, ServerboundVendingBoxActionPayload payload, VendingBoxBlockEntity vendingBox) {
        if (!requireOwner(player, vendingBox)) {
            return;
        }

        reply(player, payload, vendingBox, vendingBox.clearSaleItem() ? "item_cleared" : "clear_denied");
    }

    private static void setPrice(ServerPlayer player, ServerboundVendingBoxActionPayload payload, VendingBoxBlockEntity vendingBox) {
        if (!requireOwner(player, vendingBox)) {
            return;
        }

        reply(player, payload, vendingBox, vendingBox.setPriceCents(payload.valueCents) ? "price_saved" : "invalid_price");
    }

    private static void depositStock(ServerPlayer player, ServerboundVendingBoxActionPayload payload, VendingBoxBlockEntity vendingBox) {
        if (!requireOwner(player, vendingBox) || payload.count <= 0 || payload.count > 64) {
            return;
        }

        ItemStack stack = inventoryStack(player, payload.slot);
        int inserted = vendingBox.depositFrom(stack, payload.count);
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        reply(player, payload, vendingBox, inserted > 0 ? "deposited" : "deposit_denied", inserted);
    }

    private static void withdrawStock(ServerPlayer player, ServerboundVendingBoxActionPayload payload, VendingBoxBlockEntity vendingBox) {
        if (!requireOwner(player, vendingBox) || payload.count <= 0 || payload.count > 64) {
            return;
        }

        int removed = vendingBox.withdrawTo(player, payload.slot, payload.count);
        player.inventoryMenu.broadcastChanges();
        player.containerMenu.broadcastChanges();
        reply(player, payload, vendingBox, "withdrawn", removed);
    }

    private static void buy(ServerPlayer player, ServerboundVendingBoxActionPayload payload, VendingBoxBlockEntity vendingBox) {
        JsonObject result = CommercePaybroApi.buy(player, payload.pos, payload.count, payload.operationId, payload.valueCents);
        if (result.get("success").getAsBoolean()) {
            reply(player, payload, vendingBox, "purchase_success",
                result.get("count").getAsInt(), vendingBox.getSaleItem().getHoverName());
        } else {
            String error = result.get("error").getAsString();
            reply(player, payload, vendingBox, error);
        }
    }

    private static void reply(ServerPlayer player, ServerboundVendingBoxActionPayload payload,
                              VendingBoxBlockEntity shop, String key, Object... args) {
        Component feedback = Component.translatable("message.ducommerce.vending_box." + key, args);
        player.sendSystemMessage(feedback);
        CommerceNetwork.sendSnapshot(player, payload.pos, shop, feedback);
    }

    private static boolean requireOwner(ServerPlayer player, VendingBoxBlockEntity vendingBox) {
        if (vendingBox.isOwner(player)) {
            return true;
        }

        player.sendSystemMessage(Component.translatable("message.ducommerce.vending_box.owner_only"));
        return false;
    }

    private static ItemStack inventoryStack(ServerPlayer player, int slot) {
        if (slot < 0 || slot >= player.getInventory().items.size()) {
            return ItemStack.EMPTY;
        }
        return player.getInventory().items.get(slot);
    }

    public enum Action {
        SET_SALE_ITEM,
        CLEAR_SALE_ITEM,
        SET_PRICE,
        DEPOSIT_STOCK,
        WITHDRAW_STOCK,
        BUY,
        INVALID;

        static Action fromNetwork(int ordinal) {
            Action[] values = values();
            if (ordinal < 0 || ordinal >= values.length) {
                return INVALID;
            }
            return values[ordinal];
        }
    }
}
