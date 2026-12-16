package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.VenomWeaver;
import com.hp.caveexpansion.entity.WeaverSpit;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class VenomWeaverRenderer extends MobRenderer<VenomWeaver, VenomWeaverModel> {
    private static final ResourceLocation BODY = texture("venom_weaver");
    private static final ResourceLocation GLOW = texture("venom_weaver_glowmask");

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/" + name + ".png");
    }

    VenomWeaverRenderer(EntityRendererProvider.Context context) {
        super(context, new VenomWeaverModel(context.bakeLayer(ForestRenderers.VENOM_WEAVER)), 0.74F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override public ResourceLocation getTextureLocation(VenomWeaver mob) { return BODY; }

    @Override
    public void render(VenomWeaver mob, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        super.render(mob, yaw, partial, pose, buffers, light);
        var branch = mob.anchor();
        if (branch == null || mob.isInvisible() || !mob.isAlive()) return;
        var pos = mob.getPosition(partial);
        float x = (float)(branch.getX() + 0.5 - pos.x);
        float y = (float)(branch.getY() - pos.y);
        float z = (float)(branch.getZ() + 0.5 - pos.z);
        var thread = buffers.getBuffer(RenderType.lines());
        var matrix = pose.last();
        thread.addVertex(matrix, 0, 0.6F, 0).setColor(0xD9D4DDF1).setNormal(matrix, x, y - 0.6F, z);
        thread.addVertex(matrix, x, y, z).setColor(0xD9D4DDF1).setNormal(matrix, x, y - 0.6F, z);
    }

    static final class Spit extends EntityRenderer<WeaverSpit> {
        private static final ResourceLocation SILK = texture("weaver_silk");
        private static final ResourceLocation VENOM = texture("weaver_venom");

        Spit(EntityRendererProvider.Context context) { super(context); }

        @Override public ResourceLocation getTextureLocation(WeaverSpit spit) { return spit.venom() ? VENOM : SILK; }

        @Override
        public void render(WeaverSpit spit, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(entityRenderDispatcher.cameraOrientation());
            float size = spit.venom() ? 0.62F : 0.84F;
            pose.scale(size, size, size);
            VertexConsumer vertices = buffers.getBuffer(RenderType.entityCutoutNoCull(getTextureLocation(spit)));
            vertex(vertices, pose.last(), light, 0, 1);
            vertex(vertices, pose.last(), light, 1, 1);
            vertex(vertices, pose.last(), light, 1, 0);
            vertex(vertices, pose.last(), light, 0, 0);
            pose.popPose();
            super.render(spit, yaw, partial, pose, buffers, light);
        }

        private static void vertex(VertexConsumer vertices, PoseStack.Pose pose, int light, int u, int v) {
            vertices.addVertex(pose, u - 0.5F, 0.5F - v, 0).setColor(-1).setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 1, 0);
        }
    }
}
