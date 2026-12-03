package com.arthou.ducommerce.network;

import com.arthou.ducommerce.DuCommerce;
import com.arthou.ducommerce.client.CommerceClient;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

public record ClientboundVendingBoxSnapshotPayload(BlockPos pos, String ownerName, ItemStack saleItem, long priceCents,
                                                   List<ItemStack> stock, Component feedback) implements CustomPacketPayload {
    public static final Type<ClientboundVendingBoxSnapshotPayload> TYPE = new Type<>(DuCommerce.id("vending_box_snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundVendingBoxSnapshotPayload> STREAM_CODEC = StreamCodec.of(
        (buffer, packet) -> {
            buffer.writeBlockPos(packet.pos);
            buffer.writeUtf(packet.ownerName, 64);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, packet.saleItem);
            buffer.writeVarLong(packet.priceCents);
            buffer.writeVarInt(packet.stock.size());
            for (ItemStack stack : packet.stock) {
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, stack);
            }
            ComponentSerialization.STREAM_CODEC.encode(buffer, packet.feedback);
        },
        buffer -> {
            BlockPos pos = buffer.readBlockPos();
            String ownerName = buffer.readUtf(64);
            ItemStack saleItem = ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer);
            long priceCents = buffer.readVarLong();
            int stockSize = buffer.readVarInt();
            List<ItemStack> stock = new ArrayList<>(stockSize);
            for (int index = 0; index < stockSize; index++) {
                stock.add(ItemStack.OPTIONAL_STREAM_CODEC.decode(buffer));
            }
            return new ClientboundVendingBoxSnapshotPayload(pos, ownerName, saleItem, priceCents, stock,
                ComponentSerialization.STREAM_CODEC.decode(buffer));
        }
    );

    @Override
    public Type<ClientboundVendingBoxSnapshotPayload> type() {
        return TYPE;
    }

    public static void handle(ClientboundVendingBoxSnapshotPayload payload, IPayloadContext context) {
        CommerceClient.applySnapshot(payload.pos, payload.ownerName, payload.saleItem, payload.priceCents, payload.stock, payload.feedback);
    }
}
