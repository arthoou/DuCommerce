package com.arthou.ducommerce.client;

import com.arthou.ducommerce.registry.CommerceBlocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

public final class DuCommerceClient {
    private DuCommerceClient() {
    }

    public static void init(IEventBus modBus) {
        modBus.addListener(DuCommerceClient::registerRenderers);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(CommerceBlocks.VENDING_BOX_ENTITY.get(), VendingBoxItemRenderer::new);
    }
}
