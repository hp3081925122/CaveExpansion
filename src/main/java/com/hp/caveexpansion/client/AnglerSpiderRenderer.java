package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.AnglerSpider;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class AnglerSpiderRenderer extends MobRenderer<AnglerSpider, AnglerSpiderModel> {
    private static final Set<AnglerSpider> LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final ResourceLocation BODY = new ResourceLocation(MOD_ID, "textures/entity/angler_spider.png");
    private static final ResourceLocation EYES = new ResourceLocation(MOD_ID, "textures/entity/angler_spider_glowmask.png");
    private static final ResourceLocation SILK = new ResourceLocation(MOD_ID, "textures/entity/silk_cocoon.png");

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
        renderSilk(spider, partial, pose, buffers, light);
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof AnglerSpider spider) LOADED.add(spider);
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof AnglerSpider spider) LOADED.remove(spider);
    }

    // 平视地面时树冠所在的区段可能还未构建，此时原版跳过整个实体，只补画视野内的悬丝。
    @SubscribeEvent
    public static void renderUncompiledSilk(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || LOADED.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var dispatcher = mc.getEntityRenderDispatcher();
        var eye = event.getCamera().getPosition();
        var pose = event.getPoseStack();
        float partial = event.getPartialTick();
        for (var spider : LOADED) {
            if (spider.level() != mc.level || spider.isRemoved() || spider.anchor() == null) continue;
            var block = spider.blockPosition();
            if (spider.level().isOutsideBuildHeight(block) || event.getLevelRenderer().isChunkCompiled(block)) continue;
            if (!dispatcher.shouldRender(spider, event.getFrustum(), eye.x, eye.y, eye.z)
                    || !(dispatcher.getRenderer(spider) instanceof AnglerSpiderRenderer renderer)) continue;
            var pos = spider.getPosition(partial).subtract(eye);
            pose.pushPose();
            pose.translate(pos.x, pos.y, pos.z);
            renderer.renderSilk(spider, partial, pose, mc.renderBuffers().bufferSource(),
                    dispatcher.getPackedLightCoords(spider, partial));
            pose.popPose();
        }
    }

    private void renderSilk(AnglerSpider spider, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        var anchor = spider.anchor();
        if (anchor == null || spider.isInvisible() || !spider.isAlive()) return;
        var pos = spider.getPosition(partial);
        float dx = (float)(anchor.getX() + 0.5 - pos.x);
        float dz = (float)(anchor.getZ() + 0.5 - pos.z);
        float top = (float)(anchor.getY() - pos.y);
        float length = spider.lineLength(partial);
        var thread = buffers.getBuffer(RenderType.lines());
        var matrix = pose.last();
        thread.vertex(matrix.pose(), 0, 0.35F, 0).color(0xB7C5CABF).normal(matrix.normal(), dx, top - 0.35F, dz).endVertex();
        thread.vertex(matrix.pose(), dx, top, dz).color(0xB7C5CABF).normal(matrix.normal(), dx, top - 0.35F, dz).endVertex();
        var caught = spider.captive();
        if (caught != null) {
            var at = caught.getPosition(partial).subtract(pos);
            float width = caught.getBbWidth() + 0.17F;
            float height = Math.max(caught.getBbHeight() + 0.22F, width * 1.05F);
            float y = (float)at.y + caught.getBbHeight() * 0.5F;
            thread.vertex(matrix.pose(), 0, 0.24F, 0).color(0xFFE9E5CC).normal(matrix.normal(), 0, -1, 0).endVertex();
            thread.vertex(matrix.pose(), (float)at.x, y, (float)at.z).color(0xFFF4F0DF).normal(matrix.normal(), 0, -1, 0).endVertex();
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
        thread.vertex(matrix.pose(), 0, 0.25F, 0).color(0xBFD5DFDB).normal(matrix.normal(), 0, -1, 0).endVertex();
        thread.vertex(matrix.pose(), 0, -length, 0).color(0xE4F8E9C8).normal(matrix.normal(), 0, -1, 0).endVertex();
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
