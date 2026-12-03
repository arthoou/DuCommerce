package com.arthou.ducommerce.network;

import com.arthou.ducommerce.DuCommerce;
import com.arthou.ducommerce.client.CommerceClient;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record ClientboundOpenCashRegisterPacket(BlockPos pos, ItemStack currency, List<ItemStack> offers, boolean configure) implements CustomPacketPayload {
    public static final Type<ClientboundOpenCashRegisterPacket> TYPE = new Type<>(DuCommerce.id("open_cash_register"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundOpenCashRegisterPacket> STREAM_CODEC = StreamCodec.of(
            (buffer, packet) -> {
                buffer.writeBlockPos(packet.pos);
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, packet.currency);
                buffer.writeVarInt(packet.offers.size());
                for (ItemStack offer : packet.offers) {
                    ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, offer);
                }
                buffer.writeBoolean(packet.configure);
            },
            buffer -> {
                BlockPos pos = buffer.readBlockPos();
                ItemStack currency = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
                int size = buffer.readVarInt();
                List<ItemStack> offers = new ArrayList<>(size);
                for (int index = 0; index < size; index++) {
                    offers.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer));
                }
                return new ClientboundOpenCashRegisterPacket(pos, currency, offers, buffer.readBoolean());
            }
    );

    @Override
    public Type<ClientboundOpenCashRegisterPacket> type() {
        return TYPE;
    }

    public static void handle(ClientboundOpenCashRegisterPacket packet, IPayloadContext context) {
        CommerceClient.openCashRegister(packet.pos, packet.currency, packet.offers, packet.configure);
    }
}
