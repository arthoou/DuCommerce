package com.arthou.ducommerce.registry;

import com.arthou.ducommerce.DuCommerce;
import com.arthou.ducommerce.block.CashRegisterBlock;
import com.arthou.ducommerce.block.CashRegisterBlockEntity;
import com.arthou.ducommerce.block.SaleDisplayBlock;
import com.arthou.ducommerce.block.SaleShelfBlock;
import com.arthou.ducommerce.block.VendingBoxBlock;
import com.arthou.ducommerce.block.VendingBoxBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class CommerceBlocks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(Registries.BLOCK, DuCommerce.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, DuCommerce.MOD_ID);

    public static final DeferredHolder<Block, VendingBoxBlock> VENDING_BOX = BLOCKS.register(
        "vending_box",
        () -> new VendingBoxBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(4.0F, 3600000.0F)
            .noOcclusion())
    );

    public static final DeferredHolder<Block, SaleDisplayBlock> SALE_DISPLAY = BLOCKS.register(
        "sale_display", () -> new SaleDisplayBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(4.0F, 3600000.0F).noOcclusion())
    );

    public static final DeferredHolder<Block, SaleShelfBlock> SALE_SHELF = BLOCKS.register(
        "sale_shelf", () -> new SaleShelfBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD).strength(4.0F, 3600000.0F).noOcclusion())
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<VendingBoxBlockEntity>> VENDING_BOX_ENTITY =
        BLOCK_ENTITY_TYPES.register(
            "vending_box",
            () -> BlockEntityType.Builder.of(VendingBoxBlockEntity::new,
                VENDING_BOX.get(), SALE_DISPLAY.get(), SALE_SHELF.get()).build(null)
        );

    public static final DeferredHolder<Block, Block> CASH_REGISTER = BLOCKS.register(
        "cash_register",
        () -> new CashRegisterBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(-1.0F, 3600000.0F)
            .noOcclusion())
    );

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<CashRegisterBlockEntity>> CASH_REGISTER_ENTITY =
        BLOCK_ENTITY_TYPES.register(
            "cash_register",
            () -> BlockEntityType.Builder.of(CashRegisterBlockEntity::new, CASH_REGISTER.get()).build(null)
        );

    private CommerceBlocks() {
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        BLOCK_ENTITY_TYPES.register(modBus);
    }
}
