package com.arthou.ducommerce;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

public final class DuCommerce {
    public static final String MOD_ID = "ducommerce";
    public static final Logger LOGGER = LogUtils.getLogger();

    private DuCommerce() {
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
