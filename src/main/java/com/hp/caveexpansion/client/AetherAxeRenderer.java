package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.AetherAxe;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

final class AetherAxeRenderer extends EntityRenderer<AetherAxe, AetherAxeRenderer.State> {
    static final class State extends EntityRenderState {
        float yRot;
        float xRot;
        final ItemStackRenderState item = new ItemStackRenderState();
    }

    private final ItemModelResolver items;

    AetherAxeRenderer(EntityRendererProvider.Context context) {
        super(context);
        items = context.getItemModelResolver();
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(AetherAxe axe, State state, float partial) {
        super.extractRenderState(axe, state, partial);
        state.yRot = Mth.rotLerp(partial, axe.yRotO, axe.getYRot());
        state.xRot = Mth.lerp(partial, axe.xRotO, axe.getXRot());
        items.updateForNonLiving(state.item, axe.getItem(), ItemDisplayContext.NONE, axe);
    }

    // 让两片斧刃和锯齿拖弧共用同一旋转平面。斜置转轴，从投掷者视角也能看到完整刃面。
    static void orient(PoseStack pose, AetherAxe axe, float partial) {
        orient(pose, Mth.rotLerp(partial, axe.yRotO, axe.getYRot()),
                Mth.lerp(partial, axe.xRotO, axe.getXRot()), axe.tickCount + partial);
    }

    private static void orient(PoseStack pose, float yRot, float xRot, float age) {
        pose.mulPose(Axis.YP.rotationDegrees(yRot));
        pose.mulPose(Axis.XP.rotationDegrees(-xRot));
        pose.mulPose(Axis.YP.rotationDegrees(46));
        pose.mulPose(Axis.XP.rotationDegrees(16));
        pose.mulPose(Axis.ZP.rotationDegrees(-40 * age));
        pose.scale(1.25F, 1.25F, 1.25F);
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        pose.pushPose();
        orient(pose, state.yRot, state.xRot, state.ageInTicks);
        state.item.submit(pose, collector, LightCoordsUtil.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }
}
