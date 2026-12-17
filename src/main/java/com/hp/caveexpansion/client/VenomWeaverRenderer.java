package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.VenomWeaver;
import com.hp.caveexpansion.entity.WeaverSpit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class VenomWeaverRenderer extends MobRenderer<VenomWeaver, VenomWeaverModel.State, VenomWeaverModel> {
    private static final Identifier BODY = texture("venom_weaver");
    private static final Identifier GLOW = texture("venom_weaver_glowmask");

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/" + name + ".png");
    }

    VenomWeaverRenderer(EntityRendererProvider.Context context) {
        super(context, new VenomWeaverModel(context.bakeLayer(ForestRenderers.VENOM_WEAVER)), 0.74F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override
    public VenomWeaverModel.State createRenderState() {
        return new VenomWeaverModel.State();
    }

    @Override
    public void extractRenderState(VenomWeaver mob, VenomWeaverModel.State state, float partial) {
        super.extractRenderState(mob, state, partial);
        state.hanging = mob.hanging(partial);
        state.attackTime = mob.attackTime(partial);
        var branch = mob.anchor();
        if (branch == null || mob.isInvisible() || !mob.isAlive()) {
            state.hasAnchor = false;
            return;
        }
        var pos = mob.getPosition(partial);
        state.hasAnchor = true;
        state.anchorX = (float) (branch.getX() + 0.5 - pos.x);
        state.anchorY = (float) (branch.getY() - pos.y);
        state.anchorZ = (float) (branch.getZ() + 0.5 - pos.z);
        state.lineWidth = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
    }

    @Override
    public Identifier getTextureLocation(VenomWeaverModel.State state) {
        return BODY;
    }

    @Override
    public void submit(VenomWeaverModel.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, pose, collector, camera);
        if (!state.hasAnchor) return;
        float x = state.anchorX;
        float y = state.anchorY;
        float z = state.anchorZ;
        float dy = y - 0.6F;
        float len = Mth.sqrt(x * x + dy * dy + z * z);
        float nx = len > 1.0E-4F ? x / len : 0;
        float ny = len > 1.0E-4F ? dy / len : 1;
        float nz = len > 1.0E-4F ? z / len : 0;
        float lineWidth = state.lineWidth;
        collector.submitCustomGeometry(pose, RenderTypes.lines(), (matrix, thread) -> {
            thread.addVertex(matrix, 0, 0.6F, 0).setColor(0xD9D4DDF1)
                    .setNormal(matrix, nx, ny, nz).setLineWidth(lineWidth);
            thread.addVertex(matrix, x, y, z).setColor(0xD9D4DDF1)
                    .setNormal(matrix, nx, ny, nz).setLineWidth(lineWidth);
        });
    }

    static final class Spit extends EntityRenderer<WeaverSpit, Spit.State> {
        static final class State extends EntityRenderState {
            boolean venom;
        }

        private static final Identifier SILK = texture("weaver_silk");
        private static final Identifier VENOM = texture("weaver_venom");

        Spit(EntityRendererProvider.Context context) {
            super(context);
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(WeaverSpit spit, State state, float partial) {
            super.extractRenderState(spit, state, partial);
            state.venom = spit.venom();
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            pose.pushPose();
            pose.mulPose(camera.orientation);
            float size = state.venom ? 0.62F : 0.84F;
            pose.scale(size, size, size);
            int light = state.lightCoords;
            collector.submitCustomGeometry(pose, RenderTypes.entityCutout(state.venom ? VENOM : SILK), (matrix, vertices) -> {
                vertex(vertices, matrix, light, 0, 1);
                vertex(vertices, matrix, light, 1, 1);
                vertex(vertices, matrix, light, 1, 0);
                vertex(vertices, matrix, light, 0, 0);
            });
            pose.popPose();
            super.submit(state, pose, collector, camera);
        }

        private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, int light, int u, int v) {
            vertices.addVertex(pose, u - 0.5F, 0.5F - v, 0).setColor(-1).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        }
    }
}
