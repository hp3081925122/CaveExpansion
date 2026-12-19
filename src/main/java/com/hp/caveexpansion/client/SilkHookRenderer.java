package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.SilkHook;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class SilkHookRenderer extends EntityRenderer<SilkHook> {
    private static final ResourceLocation HOOK = new ResourceLocation(MOD_ID, "textures/entity/silk_hook.png");

    SilkHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SilkHook hook) {
        return HOOK;
    }

    @Override
    public void render(SilkHook hook, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        if (hook.isClientRetracted() || !(hook.getOwner() instanceof Player player)) return;
        boolean living = hook.isLivingHook();
        Vec3 toHand = handPosition(player, hook.hand(), partial).subtract(hook.getPosition(partial));
        Vec3 normal = toHand.normalize();
        var thread = buffers.getBuffer(RenderType.lines());
        var matrix = pose.last();
        thread.vertex(matrix.pose(), 0, 0, 0).color(living ? 0xFFD9FF8E : 0xFFFBE9C8)
                .normal(matrix.normal(), (float) normal.x, (float) normal.y, (float) normal.z).endVertex();
        thread.vertex(matrix.pose(), (float) toHand.x, (float) toHand.y, (float) toHand.z).color(living ? 0xFF4BCA6A : 0xFFE3DBF4)
                .normal(matrix.normal(), (float) normal.x, (float) normal.y, (float) normal.z).endVertex();

        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        var tip = buffers.getBuffer(RenderType.entityCutoutNoCull(HOOK));
        corner(tip, pose.last(), light, 0, 1);
        corner(tip, pose.last(), light, 1, 1);
        corner(tip, pose.last(), light, 1, 0);
        corner(tip, pose.last(), light, 0, 0);
        pose.popPose();
        super.render(hook, yaw, partial, pose, buffers, light);
    }

    static Vec3 handPosition(Player player, InteractionHand hand, float partial) {
        var entityRenderDispatcher = Minecraft.getInstance().getEntityRenderDispatcher();
        var arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        if (player == Minecraft.getInstance().player && entityRenderDispatcher.options.getCameraType().isFirstPerson()) {
            // 近裁面随视场角改变，让绳尾留在屏幕上的持物手旁。
            Vec3 grip = entityRenderDispatcher.camera.getNearPlane().getPointOnPlane(side * 0.55F, -0.36F);
            return player.getEyePosition(partial).add(grip.scale(960.0 / entityRenderDispatcher.options.fov().get()));
        }
        float angle = Mth.lerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 grip = new Vec3(-side * 0.35, player.isCrouching() ? -0.62 : -0.48, 0.6);
        return player.getEyePosition(partial).add(grip.yRot(-angle));
    }

    private static void corner(VertexConsumer tip, PoseStack.Pose matrix, int light, int u, int v) {
        tip.vertex(matrix.pose(), (u - 0.5F) * 0.4F, (0.5F - v) * 0.4F, 0)
                .color(-1).uv(u, v).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(light).normal(matrix.normal(), 0, 1, 0).endVertex();
    }
}
