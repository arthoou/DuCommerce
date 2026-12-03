package com.arthou.ducommerce.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class SaleShelfBlock extends VendingBoxBlock {
    public static final MapCodec<SaleShelfBlock> CODEC = simpleCodec(SaleShelfBlock::new);
    private static final VoxelShape NORTH = shape(0);
    private static final VoxelShape EAST = shape(1);
    private static final VoxelShape SOUTH = shape(2);
    private static final VoxelShape WEST = shape(3);

    public SaleShelfBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> EAST;
            case SOUTH -> SOUTH;
            case WEST -> WEST;
            default -> NORTH;
        };
    }

    private static VoxelShape shape(int turns) {
        VoxelShape result = Shapes.empty();
        double[][] boxes = {{0, 0, 3, 16, 2, 16}, {0, 8, 3, 16, 10, 16}, {0, 2, 14, 16, 16, 16},
            {0, 2, 3, 1, 16, 14}, {15, 2, 3, 16, 16, 14}};
        for (double[] box : boxes) {
            double minX = box[0], minZ = box[2], maxX = box[3], maxZ = box[5];
            for (int i = 0; i < turns; i++) {
                double oldMinX = minX, oldMaxX = maxX;
                minX = 16 - maxZ;
                maxX = 16 - minZ;
                minZ = oldMinX;
                maxZ = oldMaxX;
            }
            result = Shapes.or(result, Block.box(minX, box[1], minZ, maxX, box[4], maxZ));
        }
        return result;
    }
}
