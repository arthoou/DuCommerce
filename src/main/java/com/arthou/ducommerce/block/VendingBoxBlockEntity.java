package com.arthou.ducommerce.block;

import com.arthou.ducommerce.registry.CommerceBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class VendingBoxBlockEntity extends BlockEntity {
    public static final int STOCK_SIZE = 54;
    public static final long DEFAULT_PRICE_CENTS = 100L;

    private UUID ownerId;
    private String ownerName = "";
    private ItemStack saleItem = ItemStack.EMPTY;
    private long priceCents = DEFAULT_PRICE_CENTS;
    private final NonNullList<ItemStack> stock = NonNullList.withSize(STOCK_SIZE, ItemStack.EMPTY);

    public VendingBoxBlockEntity(BlockPos pos, BlockState state) {
        super(CommerceBlocks.VENDING_BOX_ENTITY.get(), pos, state);
    }

    public boolean hasOwner() {
        return ownerId != null;
    }

    public UUID getOwnerId() {
        return ownerId;
    }

    public String getOwnerName() {
        return ownerName == null || ownerName.isBlank() ? "Unknown" : ownerName;
    }

    public void setOwner(ServerPlayer player) {
        ownerId = player.getUUID();
        ownerName = player.getGameProfile().getName();
        setChangedAndNotify();
    }

    public boolean isOwner(Player player) {
        return ownerId != null && ownerId.equals(player.getUUID());
    }

    public boolean canBeBrokenBy(Player player) {
        return player.isShiftKeyDown() && (!hasOwner() || isOwner(player));
    }

    public ItemStack getSaleItem() {
        return saleItem.isEmpty() ? ItemStack.EMPTY : saleItem.copy();
    }

    public boolean setSaleItem(ItemStack stack) {
        if (stack.isEmpty()) {
            return false;
        }

        ItemStack template = stack.copyWithCount(1);
        if (!isStockEmpty() && !allStockMatches(template)) {
            return false;
        }

        saleItem = template;
        setChangedAndNotify();
        return true;
    }

    public boolean clearSaleItem() {
        if (!isStockEmpty()) {
            return false;
        }
        saleItem = ItemStack.EMPTY;
        setChangedAndNotify();
        return true;
    }

    public long getPriceCents() {
        return priceCents;
    }

    public boolean setPriceCents(long cents) {
        if (cents <= 0 || cents % 100L != 0L) {
            return false;
        }
        priceCents = cents;
        setChangedAndNotify();
        return true;
    }

    public List<ItemStack> getStockSnapshot() {
        List<ItemStack> snapshot = new ArrayList<>(STOCK_SIZE);
        for (ItemStack stack : stock) {
            snapshot.add(stack.isEmpty() ? ItemStack.EMPTY : stack.copy());
        }
        return snapshot;
    }

    public int getAvailableStock() {
        if (saleItem.isEmpty()) {
            return 0;
        }

        int total = 0;
        for (ItemStack stack : stock) {
            if (matchesSaleItem(stack)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    public int depositFrom(ItemStack source, int requested) {
        if (source.isEmpty() || requested <= 0) {
            return 0;
        }

        if (saleItem.isEmpty()) {
            saleItem = source.copyWithCount(1);
        }

        if (!matchesSaleItem(source)) {
            return 0;
        }

        int remaining = Math.min(requested, source.getCount());
        int inserted = 0;

        for (int index = 0; index < stock.size() && remaining > 0; index++) {
            ItemStack stack = stock.get(index);
            if (!matchesSaleItem(stack) || stack.getCount() >= stack.getMaxStackSize()) {
                continue;
            }

            int moved = Math.min(remaining, stack.getMaxStackSize() - stack.getCount());
            stack.grow(moved);
            remaining -= moved;
            inserted += moved;
        }

        for (int index = 0; index < stock.size() && remaining > 0; index++) {
            if (!stock.get(index).isEmpty()) {
                continue;
            }

            int moved = Math.min(remaining, saleItem.getMaxStackSize());
            stock.set(index, saleItem.copyWithCount(moved));
            remaining -= moved;
            inserted += moved;
        }

        if (inserted > 0) {
            source.shrink(inserted);
            setChangedAndNotify();
        }
        return inserted;
    }

    public int withdrawTo(ServerPlayer player, int stockSlot, int requested) {
        if (stockSlot < 0 || stockSlot >= stock.size() || requested <= 0) {
            return 0;
        }

        ItemStack stored = stock.get(stockSlot);
        if (stored.isEmpty()) {
            return 0;
        }

        int moved = Math.min(requested, stored.getCount());
        ItemStack toGive = stored.copyWithCount(moved);
        stored.shrink(moved);
        if (stored.isEmpty()) {
            stock.set(stockSlot, ItemStack.EMPTY);
        }

        if (!player.getInventory().add(toGive)) {
            player.drop(toGive, false);
        }

        setChangedAndNotify();
        return moved;
    }

    public ItemStack extractForSale(int count) {
        if (count <= 0 || saleItem.isEmpty() || getAvailableStock() < count) {
            return ItemStack.EMPTY;
        }

        int remaining = count;
        for (int index = 0; index < stock.size() && remaining > 0; index++) {
            ItemStack stack = stock.get(index);
            if (!matchesSaleItem(stack)) {
                continue;
            }

            int removed = Math.min(remaining, stack.getCount());
            stack.shrink(removed);
            remaining -= removed;
            if (stack.isEmpty()) {
                stock.set(index, ItemStack.EMPTY);
            }
        }

        setChangedAndNotify();
        return saleItem.copyWithCount(count);
    }

    public SaleReservation reserveForSale(int count) {
        return new SaleReservation(count);
    }

    public final class SaleReservation implements AutoCloseable {
        private final List<ItemStack> before = getStockSnapshot();
        private final ItemStack item;
        private boolean committed;

        private SaleReservation(int count) {
            item = extractForSale(count);
        }

        public ItemStack item() {
            return item.copy();
        }

        public void commit() {
            committed = true;
        }

        @Override
        public void close() {
            if (!committed && !item.isEmpty()) {
                for (int slot = 0; slot < stock.size(); slot++) {
                    stock.set(slot, before.get(slot));
                }
                setChangedAndNotify();
            }
        }
    }

    public List<ItemStack> removeAllStock() {
        List<ItemStack> removed = new ArrayList<>();
        for (int index = 0; index < stock.size(); index++) {
            ItemStack stack = stock.get(index);
            if (!stack.isEmpty()) {
                removed.add(stack.copy());
                stock.set(index, ItemStack.EMPTY);
            }
        }
        setChanged();
        return removed;
    }

    private boolean isStockEmpty() {
        for (ItemStack stack : stock) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    private boolean allStockMatches(ItemStack template) {
        for (ItemStack stack : stock) {
            if (!stack.isEmpty() && !ItemStack.isSameItemSameComponents(stack, template)) {
                return false;
            }
        }
        return true;
    }

    private boolean matchesSaleItem(ItemStack stack) {
        return !saleItem.isEmpty() && !stack.isEmpty() && ItemStack.isSameItemSameComponents(stack, saleItem);
    }

    private void setChangedAndNotify() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        if (ownerId != null) {
            tag.putUUID("Owner", ownerId);
            tag.putString("OwnerName", getOwnerName());
        }
        if (!saleItem.isEmpty()) {
            tag.put("SaleItem", saleItem.save(registries));
        }
        tag.putLong("PriceCents", priceCents);

        ListTag stockTags = new ListTag();
        for (int index = 0; index < stock.size(); index++) {
            ItemStack stack = stock.get(index);
            if (stack.isEmpty()) {
                continue;
            }
            CompoundTag entry = new CompoundTag();
            entry.putInt("Slot", index);
            entry.put("Stack", stack.save(registries));
            stockTags.add(entry);
        }
        tag.put("Stock", stockTags);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        ownerId = tag.hasUUID("Owner") ? tag.getUUID("Owner") : null;
        ownerName = tag.getString("OwnerName");
        saleItem = tag.contains("SaleItem", Tag.TAG_COMPOUND)
            ? ItemStack.parseOptional(registries, tag.getCompound("SaleItem"))
            : ItemStack.EMPTY;
        if (!saleItem.isEmpty()) {
            saleItem.setCount(1);
        }

        long savedPrice = tag.getLong("PriceCents");
        priceCents = savedPrice > 0 && savedPrice % 100L == 0L ? savedPrice : DEFAULT_PRICE_CENTS;

        stock.replaceAll(ignored -> ItemStack.EMPTY);
        if (tag.contains("Stock", Tag.TAG_LIST)) {
            ListTag stockTags = tag.getList("Stock", Tag.TAG_COMPOUND);
            for (int index = 0; index < stockTags.size(); index++) {
                CompoundTag entry = stockTags.getCompound(index);
                int slot = entry.getInt("Slot");
                if (slot < 0 || slot >= stock.size()) {
                    continue;
                }
                ItemStack stack = ItemStack.parseOptional(registries, entry.getCompound("Stack"));
                if (!stack.isEmpty()) {
                    stock.set(slot, stack);
                }
            }
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        saveAdditional(tag, registries);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
