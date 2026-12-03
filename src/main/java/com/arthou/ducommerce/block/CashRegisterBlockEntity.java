package com.arthou.ducommerce.block;

import com.arthou.ducommerce.registry.CommerceBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

public class CashRegisterBlockEntity extends BlockEntity {
    public static final int DEFAULT_PRICE = 2;

    private ItemStack currency = new ItemStack(Items.DIAMOND, DEFAULT_PRICE);
    private final List<ItemStack> offers = new ArrayList<>();

    public CashRegisterBlockEntity(BlockPos pos, BlockState state) {
        super(CommerceBlocks.CASH_REGISTER_ENTITY.get(), pos, state);
    }

    public ItemStack getCurrency() {
        return currency.isEmpty() ? new ItemStack(Items.DIAMOND, DEFAULT_PRICE) : currency.copy();
    }

    public void setCurrency(ItemStack stack) {
        currency = stack.isEmpty() ? new ItemStack(Items.DIAMOND, DEFAULT_PRICE) : stack.copy();
        setChanged();
    }

    public List<ItemStack> getOffers() {
        return offers.stream()
                .filter(stack -> !stack.isEmpty())
                .map(ItemStack::copy)
                .toList();
    }

    public void setOffers(List<ItemStack> newOffers) {
        offers.clear();
        newOffers.stream()
                .filter(stack -> !stack.isEmpty())
                .map(ItemStack::copy)
                .forEach(offers::add);
        setChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("Currency", getCurrency().save(registries));
        ListTag offerTags = new ListTag();
        for (ItemStack offer : offers) {
            if (!offer.isEmpty()) {
                offerTags.add(offer.save(registries));
            }
        }
        tag.put("Offers", offerTags);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        if (tag.contains("Currency")) {
            currency = ItemStack.parseOptional(registries, tag.getCompound("Currency"));
        }
        offers.clear();
        if (tag.contains("Offers", Tag.TAG_LIST)) {
            ListTag offerTags = tag.getList("Offers", Tag.TAG_COMPOUND);
            for (int index = 0; index < offerTags.size(); index++) {
                ItemStack offer = ItemStack.parseOptional(registries, offerTags.getCompound(index));
                if (!offer.isEmpty()) {
                    offers.add(offer);
                }
            }
        }
    }
}
