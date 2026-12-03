package com.arthou.ducommerce.registry;

import com.arthou.ducommerce.DuCommerce;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CommerceCreativeTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, DuCommerce.MOD_ID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main", () ->
        CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.ducommerce.main"))
            .icon(() -> new ItemStack(CommerceItems.VENDING_BOX.get()))
            .displayItems((parameters, output) -> {
                output.accept(CommerceItems.VENDING_BOX.get());
                output.accept(CommerceItems.SALE_DISPLAY.get());
                output.accept(CommerceItems.SALE_SHELF.get());
                output.accept(CommerceItems.CASH_REGISTER.get());
            })
            .build()
    );

    private CommerceCreativeTabs() {
    }

    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
