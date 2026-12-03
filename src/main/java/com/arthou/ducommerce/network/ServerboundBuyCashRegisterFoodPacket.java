package com.arthou.ducommerce.network;

import com.arthou.ducommerce.DuCommerce;
import com.arthou.ducommerce.block.CashRegisterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.List;

public record ServerboundBuyCashRegisterFoodPacket(BlockPos pos, int foodIndex, int count) implements CustomPacketPayload {
    private static final int PRICE_PER_ITEM = 2;
    public static final Type<ServerboundBuyCashRegisterFoodPacket> TYPE = new Type<>(DuCommerce.id("buy_cash_register_food"));
    public static final StreamCodec<FriendlyByteBuf, ServerboundBuyCashRegisterFoodPacket> STREAM_CODEC = StreamCodec.of(
            (buffer, packet) -> {
                buffer.writeBlockPos(packet.pos);
                buffer.writeVarInt(packet.foodIndex);
                buffer.writeVarInt(packet.count);
            },
            buffer -> new ServerboundBuyCashRegisterFoodPacket(buffer.readBlockPos(), buffer.readVarInt(), buffer.readVarInt())
    );

    @Override
    public Type<ServerboundBuyCashRegisterFoodPacket> type() {
        return TYPE;
    }

    public static void handle(ServerboundBuyCashRegisterFoodPacket packet, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }

        buy(player, packet);
    }

    private static void buy(ServerPlayer player, ServerboundBuyCashRegisterFoodPacket packet) {
        if (packet.count <= 0 || packet.count > 64 || player.distanceToSqr(packet.pos.getX() + 0.5D, packet.pos.getY() + 0.5D, packet.pos.getZ() + 0.5D) > 64.0D) {
            return;
        }

        if (!(player.level().getBlockEntity(packet.pos) instanceof CashRegisterBlockEntity cashRegister)) {
            return;
        }

        List<ItemStack> offers = cashRegister.getOffers();
        if (packet.foodIndex < 0 || packet.foodIndex >= offers.size()) {
            return;
        }

        ItemStack offer = offers.get(packet.foodIndex);
        ItemStack currency = cashRegister.getCurrency();
        int price = Math.max(1, currency.getCount()) * packet.count;
        if (!player.isCreative() && countCurrency(player, currency) < price) {
            player.sendSystemMessage(Component.translatable("message.ducommerce.cash_register.not_enough_currency", price, currency.getHoverName()));
            return;
        }

        if (!player.isCreative()) {
            removeCurrency(player, currency, price);
        }

        ItemStack bought = offer.copyWithCount(Math.min(offer.getMaxStackSize(), Math.max(1, offer.getCount()) * packet.count));
        if (!player.getInventory().add(bought)) {
            player.drop(bought, false);
        }
    }

    private static int countCurrency(ServerPlayer player, ItemStack currency) {
        int total = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (ItemStack.isSameItemSameComponents(stack, currency)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    private static void removeCurrency(ServerPlayer player, ItemStack currency, int amount) {
        int remaining = amount;
        for (ItemStack stack : player.getInventory().items) {
            if (remaining <= 0) {
                break;
            }
            if (!ItemStack.isSameItemSameComponents(stack, currency)) {
                continue;
            }
            int removed = Math.min(remaining, stack.getCount());
            stack.shrink(removed);
            remaining -= removed;
        }
    }
}
