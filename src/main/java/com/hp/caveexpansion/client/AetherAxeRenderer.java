package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.AetherAxe;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

final class AetherAxeRenderer extends EntityRenderer<AetherAxe> {
    private final ItemRenderer items;

    AetherAxeRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemRenderer();
    }

    @Override
    public ResourceLocation getTextureLocation(AetherAxe axe) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    // 让两片斧刃和锯齿拖弧共用同一旋转平面。斜置转轴，从投掷者视角也能看到完整刃面。
    static void orient(PoseStack pose, AetherAxe axe, float partial) {
        pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partial, axe.yRotO, axe.getYRot())));
        pose.mulPose(Axis.XP.rotationDegrees(-Mth.lerp(partial, axe.xRotO, axe.getXRot())));
        pose.mulPose(Axis.YP.rotationDegrees(46));
        pose.mulPose(Axis.XP.rotationDegrees(16));
        pose.mulPose(Axis.ZP.rotationDegrees(-40 * (axe.tickCount + partial)));
        pose.scale(1.25F, 1.25F, 1.25F);
    }

    @Override
    public void render(AetherAxe axe, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        orient(pose, axe, partial);
        var stack = axe.getItem();
        stack.setEntityRepresentation(axe);
        items.renderStatic(stack, ItemDisplayContext.NONE, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                pose, buffers, axe.level(), axe.getId());
        pose.popPose();
        super.render(axe, yaw, partial, pose, buffers, light);
    }
}
