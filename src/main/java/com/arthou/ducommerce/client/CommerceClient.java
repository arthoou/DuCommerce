package com.arthou.ducommerce.client;

import com.arthou.ducommerce.client.screen.CashRegisterScreen;
import com.arthou.ducommerce.client.screen.VendingBoxScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class CommerceClient {
    private CommerceClient() {
    }

    public static void openVendingBox(BlockPos pos, String ownerName, ItemStack saleItem, long priceCents,
                                      List<ItemStack> stock, boolean ownerMode) {
        Minecraft.getInstance().setScreen(new VendingBoxScreen(pos, ownerName, saleItem, priceCents, stock, ownerMode));
    }

    public static void openCashRegister(BlockPos pos, ItemStack currency, List<ItemStack> offers, boolean configure) {
        Minecraft.getInstance().setScreen(new CashRegisterScreen(pos, currency, offers, configure));
    }

    public static void applySnapshot(BlockPos pos, String ownerName, ItemStack saleItem, long priceCents, List<ItemStack> stock, Component feedback) {
        if (Minecraft.getInstance().screen instanceof VendingBoxScreen screen && screen.matches(pos)) {
            screen.applySnapshot(ownerName, saleItem, priceCents, stock, feedback);
        }
    }
}
