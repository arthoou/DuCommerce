package com.arthou.ducommerce.network;

import com.arthou.ducommerce.block.VendingBoxBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.network.registration.HandlerThread;

import java.util.List;

public final class CommerceNetwork {
    private static final String PROTOCOL_VERSION = "3";

    private CommerceNetwork() {
    }

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar(PROTOCOL_VERSION).executesOn(HandlerThread.MAIN);
        registrar.playToClient(
            ClientboundOpenVendingBoxPayload.TYPE,
            ClientboundOpenVendingBoxPayload.STREAM_CODEC,
            ClientboundOpenVendingBoxPayload::handle
        );
        registrar.playToClient(
            ClientboundVendingBoxSnapshotPayload.TYPE,
            ClientboundVendingBoxSnapshotPayload.STREAM_CODEC,
            ClientboundVendingBoxSnapshotPayload::handle
        );
        registrar.playToServer(
            ServerboundVendingBoxActionPayload.TYPE,
            ServerboundVendingBoxActionPayload.STREAM_CODEC,
            ServerboundVendingBoxActionPayload::handle
        );
        registrar.playToClient(
            ClientboundOpenCashRegisterPacket.TYPE,
            ClientboundOpenCashRegisterPacket.STREAM_CODEC,
            ClientboundOpenCashRegisterPacket::handle
        );
        registrar.playToServer(
            ServerboundConfigureCashRegisterPacket.TYPE,
            ServerboundConfigureCashRegisterPacket.STREAM_CODEC,
            ServerboundConfigureCashRegisterPacket::handle
        );
        registrar.playToServer(
            ServerboundBuyCashRegisterFoodPacket.TYPE,
            ServerboundBuyCashRegisterFoodPacket.STREAM_CODEC,
            ServerboundBuyCashRegisterFoodPacket::handle
        );
    }

    public static void openVendingBox(ServerPlayer viewer, BlockPos pos, VendingBoxBlockEntity vendingBox, boolean ownerMode) {
        PacketDistributor.sendToPlayer(viewer, new ClientboundOpenVendingBoxPayload(
            pos,
            vendingBox.getOwnerName(),
            vendingBox.getSaleItem(),
            vendingBox.getPriceCents(),
            vendingBox.getStockSnapshot(),
            ownerMode
        ));
    }

    public static void sendSnapshot(ServerPlayer viewer, BlockPos pos, VendingBoxBlockEntity vendingBox) {
        sendSnapshot(viewer, pos, vendingBox, Component.empty());
    }

    public static void sendSnapshot(ServerPlayer viewer, BlockPos pos, VendingBoxBlockEntity vendingBox, Component feedback) {
        PacketDistributor.sendToPlayer(viewer, new ClientboundVendingBoxSnapshotPayload(
            pos,
            vendingBox.getOwnerName(),
            vendingBox.getSaleItem(),
            vendingBox.getPriceCents(),
            vendingBox.getStockSnapshot(),
            feedback
        ));
    }

    public static void setSaleItem(BlockPos pos, int inventorySlot) {
        sendAction(pos, ServerboundVendingBoxActionPayload.Action.SET_SALE_ITEM, inventorySlot, 0, 0L);
    }

    public static void clearSaleItem(BlockPos pos) {
        sendAction(pos, ServerboundVendingBoxActionPayload.Action.CLEAR_SALE_ITEM, 0, 0, 0L);
    }

    public static void setPrice(BlockPos pos, long priceCents) {
        sendAction(pos, ServerboundVendingBoxActionPayload.Action.SET_PRICE, 0, 0, priceCents);
    }

    public static void depositStock(BlockPos pos, int inventorySlot, int count) {
        sendAction(pos, ServerboundVendingBoxActionPayload.Action.DEPOSIT_STOCK, inventorySlot, count, 0L);
    }

    public static void withdrawStock(BlockPos pos, int stockSlot, int count) {
        sendAction(pos, ServerboundVendingBoxActionPayload.Action.WITHDRAW_STOCK, stockSlot, count, 0L);
    }

    public static void buy(BlockPos pos, int count, long expectedPriceCents) {
        sendAction(pos, ServerboundVendingBoxActionPayload.Action.BUY, 0, count, expectedPriceCents);
    }

    private static void sendAction(BlockPos pos, ServerboundVendingBoxActionPayload.Action action, int slot, int count, long valueCents) {
        PacketDistributor.sendToServer(new ServerboundVendingBoxActionPayload(pos, action, slot, count, valueCents, java.util.UUID.randomUUID()));
    }

    public static void openCashRegister(ServerPlayer viewer, BlockPos pos, ItemStack currency, List<ItemStack> offers, boolean configure) {
        PacketDistributor.sendToPlayer(viewer, new ClientboundOpenCashRegisterPacket(pos, currency, offers, configure));
    }

    public static void buyCashRegisterFood(BlockPos pos, int foodIndex, int count) {
        PacketDistributor.sendToServer(new ServerboundBuyCashRegisterFoodPacket(pos, foodIndex, count));
    }

    public static void configureCashRegister(BlockPos pos, ItemStack currency, List<ItemStack> offers) {
        PacketDistributor.sendToServer(new ServerboundConfigureCashRegisterPacket(pos, currency, offers));
    }
}
