package com.arthou.ducommerce.api;

import com.arthou.ducommerce.block.VendingBoxBlockEntity;
import com.arthou.ducommerce.server.CommercePurchases;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.chunk.LevelChunk;

import java.util.UUID;

/** Server-thread API. Distances are measured to block centers in the player's current level. */
public final class CommercePaybroApi {
    private CommercePaybroApi() {
    }

    public static JsonObject shops(ServerPlayer player) {
        if (!player.server.isSameThread()) {
            return CommercePurchases.failure("server_thread_required");
        }
        JsonArray rows = new JsonArray();
        BlockPos origin = player.blockPosition();
        // Only already-loaded chunks intersecting the eight-block neighbourhood; never load or scan a world.
        for (int x = (origin.getX() - 8) >> 4; x <= (origin.getX() + 8) >> 4; x++) {
            for (int z = (origin.getZ() - 8) >> 4; z <= (origin.getZ() + 8) >> 4; z++) {
                LevelChunk chunk = player.serverLevel().getChunkSource().getChunkNow(x, z);
                if (chunk == null) {
                    continue;
                }
                chunk.getBlockEntities().forEach((pos, entity) -> {
                    if (!(entity instanceof VendingBoxBlockEntity shop) || shop.isRemoved()
                        || !shop.hasOwner() || shop.getSaleItem().isEmpty() || shop.isOwner(player)
                        || !CommercePurchases.canAccess(player, pos)) {
                        return;
                    }
                    JsonObject row = new JsonObject();
                    row.addProperty("dimension", player.serverLevel().dimension().location().toString());
                    row.addProperty("x", pos.getX());
                    row.addProperty("y", pos.getY());
                    row.addProperty("z", pos.getZ());
                    JsonObject position = new JsonObject();
                    position.addProperty("x", pos.getX());
                    position.addProperty("y", pos.getY());
                    position.addProperty("z", pos.getZ());
                    row.add("pos", position);
                    row.addProperty("ownerName", shop.getOwnerName());
                    row.addProperty("ownerId", shop.hasOwner() ? shop.getOwnerId().toString() : "");
                    row.addProperty("itemName", shop.getSaleItem().isEmpty() ? "" : shop.getSaleItem().getHoverName().getString());
                    row.addProperty("itemId", shop.getSaleItem().isEmpty() ? ""
                        : BuiltInRegistries.ITEM.getKey(shop.getSaleItem().getItem()).toString());
                    row.addProperty("customName", shop.getSaleItem().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
                    row.addProperty("priceCents", shop.getPriceCents());
                    row.addProperty("stock", shop.getAvailableStock());
                    row.addProperty("kind", BuiltInRegistries.BLOCK.getKey(shop.getBlockState().getBlock()).getPath());
                    rows.add(row);
                });
            }
        }
        JsonObject result = new JsonObject();
        result.addProperty("success", true);
        result.add("shops", rows);
        return result;
    }

    public static JsonObject buy(ServerPlayer player, BlockPos pos, int count, UUID operationId) {
        return CommercePurchases.buy(player, pos, count, operationId, null);
    }

    /** A changed unit price rejects the review; retry successful operations with the same request fields. */
    public static JsonObject buy(ServerPlayer player, BlockPos pos, int count, UUID operationId, long expectedPriceCents) {
        return CommercePurchases.buy(player, pos, count, operationId, expectedPriceCents);
    }
}
