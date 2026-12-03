package com.arthou.ducommerce.server;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Completed purchases survive chunk unloads, shop removal and server save/reload. */
public final class CommercePurchaseData extends SavedData {
    private static final Factory<CommercePurchaseData> FACTORY =
        new Factory<>(CommercePurchaseData::new, CommercePurchaseData::load);
    private final Map<UUID, Receipt> receipts = new HashMap<>();

    public static CommercePurchaseData get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, "ducommerce_purchases");
    }

    public Receipt get(UUID operationId) {
        return receipts.get(operationId);
    }

    public void record(UUID operationId, Receipt receipt) {
        if (receipts.putIfAbsent(operationId, receipt) != null) {
            throw new IllegalStateException("Commerce operation already completed: " + operationId);
        }
        setDirty();
    }

    public record Receipt(UUID buyerId, String dimension, BlockPos pos, int count, long expectedPriceCents,
                          String resultJson) {
        public boolean matches(UUID buyer, String level, BlockPos position, int quantity, long expectedPrice) {
            return buyerId.equals(buyer) && dimension.equals(level) && pos.equals(position)
                && count == quantity && expectedPriceCents == expectedPrice;
        }

        public JsonObject result() {
            return JsonParser.parseString(resultJson).getAsJsonObject();
        }
    }

    public static CommercePurchaseData load(CompoundTag tag, HolderLookup.Provider registries) {
        CommercePurchaseData data = new CommercePurchaseData();
        ListTag entries = tag.getList("Receipts", Tag.TAG_COMPOUND);
        for (int i = 0; i < entries.size(); i++) {
            CompoundTag entry = entries.getCompound(i);
            if (!entry.hasUUID("Operation") || !entry.hasUUID("Buyer")) {
                continue;
            }
            data.receipts.put(entry.getUUID("Operation"), new Receipt(entry.getUUID("Buyer"),
                entry.getString("Dimension"), BlockPos.of(entry.getLong("Pos")), entry.getInt("Count"),
                entry.getLong("ExpectedPrice"), entry.getString("Result")));
        }
        return data;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag entries = new ListTag();
        receipts.forEach((operation, receipt) -> {
            CompoundTag entry = new CompoundTag();
            entry.putUUID("Operation", operation);
            entry.putUUID("Buyer", receipt.buyerId());
            entry.putString("Dimension", receipt.dimension());
            entry.putLong("Pos", receipt.pos().asLong());
            entry.putInt("Count", receipt.count());
            entry.putLong("ExpectedPrice", receipt.expectedPriceCents());
            entry.putString("Result", receipt.resultJson());
            entries.add(entry);
        });
        tag.put("Receipts", entries);
        return tag;
    }
}
