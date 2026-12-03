package com.arthou.ducommerce.client;

import com.arthou.ducommerce.block.VendingBoxBlockEntity;
import com.arthou.ducommerce.block.VendingBoxBlock;
import com.arthou.ducommerce.registry.CommerceBlocks;
import com.arthou.ducurrency.util.MoneyFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class VendingBoxItemRenderer implements BlockEntityRenderer<VendingBoxBlockEntity> {
    private static final double CENTER = 0.5D;
    private static final double DISPLAY_Y = 0.5D;
    private static final float SCALE = 0.45F;
    private static final float ROTATION_DEGREES_PER_TICK = 4.0F;

    private final ItemRenderer itemRenderer;
    private final Font font;

    public VendingBoxItemRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = Minecraft.getInstance().getItemRenderer();
        this.font = context.getFont();
    }

    @Override
    public void render(VendingBoxBlockEntity blockEntity, float partialTick, PoseStack poseStack, MultiBufferSource buffer,
                       int packedLight, int packedOverlay) {
        ItemStack stack = blockEntity.getSaleItem();
        if (stack.isEmpty()) {
            return;
        }

        Level level = blockEntity.getLevel();
        float age = level == null ? partialTick : level.getGameTime() + partialTick;

        boolean shelf = blockEntity.getBlockState().is(CommerceBlocks.SALE_SHELF.get());
        boolean display = blockEntity.getBlockState().is(CommerceBlocks.SALE_DISPLAY.get());
        if (shelf || display) {
            poseStack.pushPose();
            poseStack.translate(CENTER, 0, CENTER);
            poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - blockEntity.getBlockState().getValue(VendingBoxBlock.FACING).toYRot()));
            if (shelf) {
                renderItem(stack, 0.32D, 0.0D, 0.30F, 0, blockEntity, poseStack, buffer, packedLight);
                if (blockEntity.getAvailableStock() > 1) {
                    renderItem(stack, 0.82D, 0.0D, 0.30F, 0, blockEntity, poseStack, buffer, packedLight);
                }
            } else {
                renderItem(stack, 0.64D, 0.0D, SCALE, age * ROTATION_DEGREES_PER_TICK,
                    blockEntity, poseStack, buffer, packedLight);
            }
            renderLabel(blockEntity, shelf, poseStack, buffer);
            poseStack.popPose();
            return;
        }

        poseStack.pushPose();
        poseStack.translate(CENTER, DISPLAY_Y, CENTER);
        poseStack.mulPose(Axis.YP.rotationDegrees(age * ROTATION_DEGREES_PER_TICK));
        poseStack.scale(SCALE, SCALE, SCALE);
        itemRenderer.renderStatic(
            stack,
            ItemDisplayContext.FIXED,
            packedLight,
            OverlayTexture.NO_OVERLAY,
            poseStack,
            buffer,
            level,
            (int) blockEntity.getBlockPos().asLong()
        );
        poseStack.popPose();
    }

    private void renderItem(ItemStack stack, double y, double z, float scale, float rotation,
                            VendingBoxBlockEntity entity, PoseStack poseStack, MultiBufferSource buffer, int light) {
        poseStack.pushPose();
        poseStack.translate(0, y, z);
        poseStack.mulPose(Axis.YP.rotationDegrees(rotation));
        poseStack.scale(scale, scale, scale);
        itemRenderer.renderStatic(stack, ItemDisplayContext.FIXED, light, OverlayTexture.NO_OVERLAY,
            poseStack, buffer, entity.getLevel(), (int) entity.getBlockPos().asLong());
        poseStack.popPose();
    }

    private void renderLabel(VendingBoxBlockEntity entity, boolean shelf, PoseStack poseStack, MultiBufferSource buffer) {
        Level level = entity.getLevel();
        if (level == null || Minecraft.getInstance().player == null
            || Minecraft.getInstance().player.distanceToSqr(entity.getBlockPos().getCenter()) > 64.0D) return;
        String label = MoneyFormat.currency(entity.getPriceCents()) + " | " + entity.getAvailableStock();
        float scale = Math.min(0.009F, (shelf ? 0.59F : 0.47F) / Math.max(1, font.width(label)));
        poseStack.pushPose();
        poseStack.translate(0, shelf ? 0.60D : 0.17D, shelf ? -0.330D : -0.505D);
        poseStack.mulPose(Axis.YP.rotationDegrees(180));
        poseStack.scale(scale, -scale, scale);
        font.drawInBatch(label, -font.width(label) / 2.0F, 0, 0xFF202020, false, poseStack.last().pose(),
            buffer, Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
        poseStack.popPose();
    }
}
