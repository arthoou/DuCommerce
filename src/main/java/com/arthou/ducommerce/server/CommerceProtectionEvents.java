package com.arthou.ducommerce.server;

import com.arthou.ducommerce.block.VendingBoxBlockEntity;
import com.arthou.ducommerce.block.VendingBoxBlock;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockEvent;

public final class CommerceProtectionEvents {
    private CommerceProtectionEvents() {
    }

    public static void onBreakBlock(BlockEvent.BreakEvent event) {
        BlockState state = event.getState();
        if (!(state.getBlock() instanceof VendingBoxBlock)) {
            return;
        }

        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof VendingBoxBlockEntity vendingBox)) {
            return;
        }

        if (!vendingBox.canBeBrokenBy(event.getPlayer())) {
            event.setCanceled(true);
            event.getPlayer().displayClientMessage(Component.translatable(
                "message.ducommerce.vending_box.protected",
                vendingBox.getOwnerName()
            ), true);
            return;
        }

        if (event.getPlayer() instanceof ServerPlayer serverPlayer && !vendingBox.hasOwner()) {
            vendingBox.setOwner(serverPlayer);
        }
    }
}
