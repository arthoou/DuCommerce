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

public record ClientboundOpenVendingBoxPayload(BlockPos pos, String ownerName, ItemStack saleItem, long priceCents,
                                               List<ItemStack> stock, boolean ownerMode) implements CustomPacketPayload {
    public static final Type<ClientboundOpenVendingBoxPayload> TYPE = new Type<>(DuCommerce.id("open_vending_box"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ClientboundOpenVendingBoxPayload> STREAM_CODEC = StreamCodec.of(
        (buffer, packet) -> {
            buffer.writeBlockPos(packet.pos);
            buffer.writeUtf(packet.ownerName, 64);
            ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, packet.saleItem);
            buffer.writeVarLong(packet.priceCents);
            buffer.writeVarInt(packet.stock.size());
            for (ItemStack stack : packet.stock) {
                ItemStack.OPTIONAL_STREAM_CODEC.encode(buffer, stack);
            }
            buffer.writeBoolean(packet.ownerMode);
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
            return new ClientboundOpenVendingBoxPayload(pos, ownerName, saleItem, priceCents, stock, buffer.readBoolean());
        }
    );

    @Override
    public Type<ClientboundOpenVendingBoxPayload> type() {
        return TYPE;
    }

    public static void handle(ClientboundOpenVendingBoxPayload payload, IPayloadContext context) {
        CommerceClient.openVendingBox(payload.pos, payload.ownerName, payload.saleItem, payload.priceCents, payload.stock, payload.ownerMode);
    }
}
