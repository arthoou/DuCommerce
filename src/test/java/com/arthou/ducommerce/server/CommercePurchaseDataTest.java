package com.arthou.ducommerce.server;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class CommercePurchaseDataTest {
    @Test
    void completedReceiptSurvivesSaveAndLoadWithoutLiveShopOrCurrencyHistory() {
        UUID operation = UUID.randomUUID();
        UUID buyer = UUID.randomUUID();
        BlockPos pos = new BlockPos(-17, 64, 8);
        String json = "{\"success\":true,\"count\":2,\"totalCents\":400,\"stock\":6,\"receiptId\":\"" + operation + "\"}";
        CommercePurchaseData original = new CommercePurchaseData();
        original.record(operation, new CommercePurchaseData.Receipt(buyer, "minecraft:overworld", pos, 2, 200, json));

        CommercePurchaseData restored = CommercePurchaseData.load(original.save(new CompoundTag(), null), null);
        var receipt = restored.get(operation);
        assertNotNull(receipt);
        assertTrue(receipt.matches(buyer, "minecraft:overworld", pos, 2, 200));
        assertTrue(receipt.result().get("success").getAsBoolean());
        assertEquals(operation.toString(), receipt.result().get("receiptId").getAsString());
        assertEquals(6, receipt.result().get("stock").getAsInt());
        assertEquals(json, receipt.resultJson());
    }

    @Test
    void operationCannotBeReboundToAnotherPurchaseOrOverwriteCompletedReceipt() {
        UUID operation = UUID.randomUUID(), buyer = UUID.randomUUID();
        BlockPos pos = new BlockPos(2, 70, -3);
        var receipt = new CommercePurchaseData.Receipt(buyer, "minecraft:overworld", pos, 2, 200, "{\"success\":true}");
        CommercePurchaseData data = new CommercePurchaseData();
        data.record(operation, receipt);
        assertFalse(receipt.matches(UUID.randomUUID(), "minecraft:overworld", pos, 2, 200));
        assertFalse(receipt.matches(buyer, "minecraft:the_nether", pos, 2, 200));
        assertFalse(receipt.matches(buyer, "minecraft:overworld", pos.above(), 2, 200));
        assertFalse(receipt.matches(buyer, "minecraft:overworld", pos, 1, 200));
        assertFalse(receipt.matches(buyer, "minecraft:overworld", pos, 2, 300));
        assertFalse(receipt.matches(buyer, "minecraft:overworld", pos, 2, -1));
        assertThrows(IllegalStateException.class, () -> data.record(operation, receipt));
        assertSame(receipt, data.get(operation));
    }
}
