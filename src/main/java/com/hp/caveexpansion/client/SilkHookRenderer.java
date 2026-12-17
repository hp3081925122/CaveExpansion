package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.SilkHook;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class SilkHookRenderer extends EntityRenderer<SilkHook, SilkHookRenderer.State> {
    private static final Identifier HOOK = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/silk_hook.png");

    static final class State extends EntityRenderState {
        boolean visible;
        Vec3 toHand = Vec3.ZERO;
        float lineWidth = 1.0F;
        boolean living;
    }

    SilkHookRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(SilkHook hook) {
        return hook.getBoundingBoxForCulling();
    }

    @Override
    public void extractRenderState(SilkHook hook, State state, float partial) {
        super.extractRenderState(hook, state, partial);
        if (hook.isClientRetracted() || !(hook.getOwner() instanceof Player player)) {
            state.visible = false;
            state.toHand = Vec3.ZERO;
            return;
        }
        state.visible = true;
        state.living = hook.isLivingHook();
        state.toHand = handPosition(player, hook.hand(), partial).subtract(hook.getPosition(partial));
        state.lineWidth = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        if (!state.visible) return;
        Vec3 toHand = state.toHand;
        Vec3 normal = toHand.lengthSqr() > 1.0E-6 ? toHand.normalize() : new Vec3(0, 1, 0);
        float nx = (float) normal.x;
        float ny = (float) normal.y;
        float nz = (float) normal.z;
        float tx = (float) toHand.x;
        float ty = (float) toHand.y;
        float tz = (float) toHand.z;
        float lineWidth = state.lineWidth;
        boolean living = state.living;
        collector.submitCustomGeometry(pose, RenderTypes.lines(), (matrix, thread) -> {
            thread.addVertex(matrix, 0, 0, 0).setColor(living ? 0xFFD9FF8E : 0xFFFBE9C8)
                    .setNormal(matrix, nx, ny, nz).setLineWidth(lineWidth);
            thread.addVertex(matrix, tx, ty, tz).setColor(living ? 0xFF4BCA6A : 0xFFE3DBF4)
                    .setNormal(matrix, nx, ny, nz).setLineWidth(lineWidth);
        });

        pose.pushPose();
        pose.mulPose(camera.orientation);
        int light = state.lightCoords;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(HOOK), (matrix, tip) -> {
            corner(tip, matrix, light, 0, 1);
            corner(tip, matrix, light, 1, 1);
            corner(tip, matrix, light, 1, 0);
            corner(tip, matrix, light, 0, 0);
        });
        pose.popPose();
        super.submit(state, pose, collector, camera);
    }

    private Vec3 handPosition(Player player, InteractionHand hand, float partial) {
        var arm = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        if (player == Minecraft.getInstance().player && entityRenderDispatcher.options.getCameraType().isFirstPerson()) {
            // 近裁面随视场角改变，让绳尾留在屏幕上的持物手旁。
            float fov = entityRenderDispatcher.options.fov().get().intValue();
            Vec3 grip = entityRenderDispatcher.camera.getNearPlane(fov).getPointOnPlane(side * 0.55F, -0.36F);
            return player.getEyePosition(partial).add(grip.scale(960.0 / fov));
        }
        float angle = Mth.lerp(partial, player.yBodyRotO, player.yBodyRot) * Mth.DEG_TO_RAD;
        Vec3 grip = new Vec3(-side * 0.35, player.isCrouching() ? -0.62 : -0.48, 0.6);
        return player.getEyePosition(partial).add(grip.scale(player.getScale()).yRot(-angle));
    }

    private static void corner(VertexConsumer tip, PoseStack.Pose matrix, int light, int u, int v) {
        tip.addVertex(matrix, (u - 0.5F) * 0.4F, (0.5F - v) * 0.4F, 0)
                .setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light).setNormal(matrix, 0, 1, 0);
    }
}
