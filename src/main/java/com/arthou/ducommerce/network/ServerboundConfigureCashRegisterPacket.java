package com.arthou.ducommerce.network;

import com.arthou.ducommerce.DuCommerce;
import com.arthou.ducommerce.block.CashRegisterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record ServerboundConfigureCashRegisterPacket(BlockPos pos, ItemStack currency, List<ItemStack> offers) implements CustomPacketPayload {
    public static final Type<ServerboundConfigureCashRegisterPacket> TYPE = new Type<>(DuCommerce.id("configure_cash_register"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ServerboundConfigureCashRegisterPacket> STREAM_CODEC = StreamCodec.of(
            (buffer, packet) -> {
                buffer.writeBlockPos(packet.pos);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, packet.currency);
                buffer.writeVarInt(packet.offers.size());
                for (ItemStack offer : packet.offers) {
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, offer);
                }
            },
            buffer -> {
                BlockPos pos = buffer.readBlockPos();
                ItemStack currency = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
                int size = buffer.readVarInt();
                List<ItemStack> offers = new ArrayList<>(size);
                for (int index = 0; index < size; index++) {
                    offers.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer));
                }
                return new ServerboundConfigureCashRegisterPacket(pos, currency, offers);
            }
    );

    @Override
    public Type<ServerboundConfigureCashRegisterPacket> type() {
        return TYPE;
    }

    public static void handle(ServerboundConfigureCashRegisterPacket packet, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player) || !player.isCreative()) {
            return;
        }
        if (player.distanceToSqr(packet.pos.getX() + 0.5D, packet.pos.getY() + 0.5D, packet.pos.getZ() + 0.5D) > 64.0D) {
            return;
        }
        if (!(player.level().getBlockEntity(packet.pos) instanceof CashRegisterBlockEntity cashRegister)) {
            return;
        }

        ItemStack currency = packet.currency.isEmpty() ? new ItemStack(Items.DIAMOND, CashRegisterBlockEntity.DEFAULT_PRICE) : packet.currency.copy();
        currency.setCount(Math.max(1, Math.min(64, currency.getCount())));
        cashRegister.setCurrency(currency);
        cashRegister.setOffers(packet.offers);
    }
}
