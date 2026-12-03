package com.arthou.ducommerce.forge;

import com.arthou.ducommerce.DuCommerce;
import com.arthou.ducommerce.client.DuCommerceClient;
import com.arthou.ducommerce.network.CommerceNetwork;
import com.arthou.ducommerce.registry.CommerceBlocks;
import com.arthou.ducommerce.registry.CommerceCreativeTabs;
import com.arthou.ducommerce.registry.CommerceItems;
import com.arthou.ducommerce.server.CommerceProtectionEvents;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.neoforge.common.NeoForge;

@Mod(DuCommerce.MOD_ID)
public final class DuCommerceNeoForgeMod {
    public DuCommerceNeoForgeMod(IEventBus modBus) {
        modBus.addListener(CommerceNetwork::register);
        CommerceBlocks.register(modBus);
        CommerceItems.register(modBus);
        CommerceCreativeTabs.register(modBus);

        NeoForge.EVENT_BUS.addListener(CommerceProtectionEvents::onBreakBlock);

        if (FMLLoader.getDist() == Dist.CLIENT) {
            DuCommerceClient.init(modBus);
        }
    }
}
