package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.AnglerSpider;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class AnglerSpiderRenderer extends MobRenderer<AnglerSpider, AnglerSpiderModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/angler_spider.png");
    private static final ResourceLocation EYES = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/angler_spider_glowmask.png");
    private static final ResourceLocation SILK = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/silk_cocoon.png");

    AnglerSpiderRenderer(EntityRendererProvider.Context context) {
        super(context, new AnglerSpiderModel(context.bakeLayer(ForestRenderers.ANGLER_SPIDER)), 0.42F);
        addLayer(new CanopyGlowLayer<>(this, EYES));
    }

    @Override
    public ResourceLocation getTextureLocation(AnglerSpider spider) {
        return BODY;
    }

    @Override
    protected void scale(AnglerSpider spider, PoseStack pose, float partial) {
        pose.scale(0.76F, 0.76F, 0.76F);
    }

    @Override
    public void render(AnglerSpider spider, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        super.render(spider, yaw, partial, pose, buffers, light);
        var anchor = spider.anchor();
        if (anchor == null || spider.isInvisible() || !spider.isAlive()) return;
        var pos = spider.getPosition(partial);
        float dx = (float)(anchor.getX() + 0.5 - pos.x);
        float dz = (float)(anchor.getZ() + 0.5 - pos.z);
        float top = (float)(anchor.getY() - pos.y);
        float length = spider.lineLength(partial);
        var thread = buffers.getBuffer(RenderType.lines());
        var matrix = pose.last();
        thread.addVertex(matrix, 0, 0.35F, 0).setColor(0xB7C5CABF).setNormal(matrix, dx, top - 0.35F, dz);
        thread.addVertex(matrix, dx, top, dz).setColor(0xB7C5CABF).setNormal(matrix, dx, top - 0.35F, dz);
        var caught = spider.captive();
        if (caught != null) {
            var at = caught.getPosition(partial).subtract(pos);
            float width = caught.getBbWidth() + 0.17F;
            float height = Math.max(caught.getBbHeight() + 0.22F, width * 1.05F);
            float y = (float)at.y + caught.getBbHeight() * 0.5F;
            thread.addVertex(matrix, 0, 0.24F, 0).setColor(0xFFE9E5CC).setNormal(matrix, 0, -1, 0);
            thread.addVertex(matrix, (float)at.x, y, (float)at.z).setColor(0xFFF4F0DF).setNormal(matrix, 0, -1, 0);
            pose.pushPose();
            pose.translate(at.x, y, at.z);
            pose.mulPose(Axis.YP.rotationDegrees((spider.tickCount + partial) * 1.8F));
            pose.scale(-width / 0.75F, -height, width / 0.75F);
            var cocoon = getModel().cocoon;
            cocoon.visible = true;
            cocoon.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(SILK)), light, OverlayTexture.NO_OVERLAY);
            cocoon.visible = false;
            pose.popPose();
            return;
        }
        if (length < 0.1F) return;
        thread.addVertex(matrix, 0, 0.25F, 0).setColor(0xBFD5DFDB).setNormal(matrix, 0, -1, 0);
        thread.addVertex(matrix, 0, -length, 0).setColor(0xE4F8E9C8).setNormal(matrix, 0, -1, 0);
        pose.pushPose();
        pose.translate(0, -length, 0);
        pose.scale(-0.95F, -0.95F, 0.95F);
        var lure = getModel().pendant;
        pose.translate(0, -lure.y / 16, -lure.z / 16);
        lure.visible = true;
        lure.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(BODY)), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        lure.visible = false;
        pose.popPose();
    }
}
