package com.arthou.ducommerce.registry;

import com.arthou.ducommerce.DuCommerce;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CommerceItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(DuCommerce.MOD_ID);

    public static final DeferredItem<BlockItem> VENDING_BOX = ITEMS.register(
        "vending_box",
        () -> new BlockItem(CommerceBlocks.VENDING_BOX.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> SALE_DISPLAY = ITEMS.register(
        "sale_display", () -> new BlockItem(CommerceBlocks.SALE_DISPLAY.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> SALE_SHELF = ITEMS.register(
        "sale_shelf", () -> new BlockItem(CommerceBlocks.SALE_SHELF.get(), new Item.Properties())
    );

    public static final DeferredItem<BlockItem> CASH_REGISTER = ITEMS.register(
        "cash_register",
        () -> new BlockItem(CommerceBlocks.CASH_REGISTER.get(), new Item.Properties())
    );

    private CommerceItems() {
    }

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
