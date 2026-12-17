package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.AnglerSpider;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.util.context.ContextKey;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ExtractLevelRenderStateEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class AnglerSpiderRenderer extends MobRenderer<AnglerSpider, AnglerSpiderModel.State, AnglerSpiderModel> {
    record SilkState(
            float dx, float top, float dz, float length,
            boolean hasCaptive, float captiveX, float captiveY, float captiveZ,
            float captiveWidth, float captiveHeight, float ageInTicks, float lineWidth
    ) {}

    private record UncompiledSilk(AnglerSpiderRenderer renderer, double x, double y, double z, SilkState silk, int light) {}

    private static final ContextKey<List<UncompiledSilk>> UNCOMPILED_SILK =
            new ContextKey<>(Identifier.fromNamespaceAndPath(MOD_ID, "angler_uncompiled_silk"));
    private static final Set<AnglerSpider> LOADED = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/angler_spider.png");
    private static final Identifier EYES = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/angler_spider_glowmask.png");
    private static final Identifier SILK = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/silk_cocoon.png");

    // 独立烘焙茧体与垂饵部件，避免提交延迟渲染时受主体模型 setupAnim 的可见性改写影响。
    private final ModelPart cocoonPart;
    private final ModelPart lurePart;

    AnglerSpiderRenderer(EntityRendererProvider.Context context) {
        super(context, new AnglerSpiderModel(context.bakeLayer(ForestRenderers.ANGLER_SPIDER)), 0.42F);
        addLayer(new CanopyGlowLayer<>(this, EYES));
        ModelPart extra = context.bakeLayer(ForestRenderers.ANGLER_SPIDER);
        cocoonPart = extra.getChild("cocoon");
        cocoonPart.visible = true;
        lurePart = extra.getChild("mantle").getChild("mask").getChild("pendant");
        lurePart.x = lurePart.y = lurePart.z = lurePart.xRot = lurePart.yRot = lurePart.zRot = 0;
        lurePart.visible = true;
    }

    @Override
    public AnglerSpiderModel.State createRenderState() {
        return new AnglerSpiderModel.State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(AnglerSpider spider) {
        return spider.getBoundingBoxForCulling();
    }

    @Override
    public void extractRenderState(AnglerSpider spider, AnglerSpiderModel.State state, float partial) {
        super.extractRenderState(spider, state, partial);
        state.coiled = spider.coiled(partial);
        state.hanging = spider.hanging(partial);
        state.anchored = spider.anchor() != null;
        state.pendantVisible = spider.captive() == null && spider.lineLength(partial) < 0.1F;
        state.attackTime = spider.getAttackAnim(partial);
        state.silk = extractSilk(spider, partial);
    }

    @Override
    public Identifier getTextureLocation(AnglerSpiderModel.State state) {
        return BODY;
    }

    @Override
    protected void scale(AnglerSpiderModel.State state, PoseStack pose) {
        pose.scale(0.76F, 0.76F, 0.76F);
    }

    @Override
    public void submit(AnglerSpiderModel.State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, pose, collector, camera);
        if (state.silk != null) {
            submitSilk(state.silk, pose, collector, state.lightCoords, state.outlineColor);
        }
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof AnglerSpider spider) LOADED.add(spider);
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide() && event.getEntity() instanceof AnglerSpider spider) LOADED.remove(spider);
    }

    // 平视地面时树冠所在的区段可能还未构建，此时原版跳过整个实体，只补画视野内的悬丝。
    @SubscribeEvent
    public static void extractUncompiledSilk(ExtractLevelRenderStateEvent event) {
        if (LOADED.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var dispatcher = mc.getEntityRenderDispatcher();
        var eye = event.getCamera().position();
        float partial = event.getDeltaTracker().getGameTimeDeltaPartialTick(false);
        List<UncompiledSilk> pending = null;
        for (var spider : LOADED) {
            if (spider.level() != event.getLevel() || spider.isRemoved() || spider.anchor() == null) continue;
            var block = spider.blockPosition();
            if (spider.level().isOutsideBuildHeight(block) || event.getLevelRenderer().isSectionCompiledAndVisible(block)) continue;
            if (!dispatcher.shouldRender(spider, event.getFrustum(), eye.x, eye.y, eye.z)
                    || !(dispatcher.getRenderer(spider) instanceof AnglerSpiderRenderer renderer)) continue;
            SilkState silk = extractSilk(spider, partial);
            if (silk == null) continue;
            var pos = spider.getPosition(partial).subtract(eye);
            if (pending == null) pending = new ArrayList<>();
            pending.add(new UncompiledSilk(renderer, pos.x, pos.y, pos.z, silk, dispatcher.getPackedLightCoords(spider, partial)));
        }
        if (pending != null) {
            event.getRenderState().setRenderData(UNCOMPILED_SILK, pending);
        }
    }

    @SubscribeEvent
    public static void submitUncompiledSilk(SubmitCustomGeometryEvent event) {
        List<UncompiledSilk> pending = event.getLevelRenderState().getRenderData(UNCOMPILED_SILK);
        if (pending == null || pending.isEmpty()) return;
        PoseStack pose = event.getPoseStack();
        SubmitNodeCollector collector = event.getSubmitNodeCollector();
        for (var item : pending) {
            pose.pushPose();
            pose.translate(item.x, item.y, item.z);
            item.renderer.submitSilk(item.silk, pose, collector, item.light, 0);
            pose.popPose();
        }
    }

    private static @Nullable SilkState extractSilk(AnglerSpider spider, float partial) {
        var anchor = spider.anchor();
        if (anchor == null || spider.isInvisible() || !spider.isAlive()) return null;
        var pos = spider.getPosition(partial);
        float dx = (float) (anchor.getX() + 0.5 - pos.x);
        float dz = (float) (anchor.getZ() + 0.5 - pos.z);
        float top = (float) (anchor.getY() - pos.y);
        float length = spider.lineLength(partial);
        float lineWidth = Minecraft.getInstance().gameRenderer.getGameRenderState().windowRenderState.appropriateLineWidth;
        var caught = spider.captive();
        if (caught != null) {
            var at = caught.getPosition(partial).subtract(pos);
            float width = caught.getBbWidth() + 0.17F;
            float height = Math.max(caught.getBbHeight() + 0.22F, width * 1.05F);
            float y = (float) at.y + caught.getBbHeight() * 0.5F;
            return new SilkState(dx, top, dz, length, true, (float) at.x, y, (float) at.z,
                    width, height, spider.tickCount + partial, lineWidth);
        }
        return new SilkState(dx, top, dz, length, false, 0, 0, 0, 0, 0, spider.tickCount + partial, lineWidth);
    }

    private void submitSilk(SilkState silk, PoseStack pose, SubmitNodeCollector collector, int light, int outlineColor) {
        float dyAnchor = silk.top - 0.35F;
        float anchorLen = Mth.sqrt(silk.dx * silk.dx + dyAnchor * dyAnchor + silk.dz * silk.dz);
        float anx = anchorLen > 1.0E-4F ? silk.dx / anchorLen : 0;
        float any = anchorLen > 1.0E-4F ? dyAnchor / anchorLen : 1;
        float anz = anchorLen > 1.0E-4F ? silk.dz / anchorLen : 0;
        float lineWidth = silk.lineWidth;

        collector.submitCustomGeometry(pose, RenderTypes.lines(), (matrix, thread) -> {
            thread.addVertex(matrix, 0, 0.35F, 0).setColor(0xB7C5CABF)
                    .setNormal(matrix, anx, any, anz).setLineWidth(lineWidth);
            thread.addVertex(matrix, silk.dx, silk.top, silk.dz).setColor(0xB7C5CABF)
                    .setNormal(matrix, anx, any, anz).setLineWidth(lineWidth);
            if (silk.hasCaptive) {
                thread.addVertex(matrix, 0, 0.24F, 0).setColor(0xFFE9E5CC)
                        .setNormal(matrix, 0, -1, 0).setLineWidth(lineWidth);
                thread.addVertex(matrix, silk.captiveX, silk.captiveY, silk.captiveZ).setColor(0xFFF4F0DF)
                        .setNormal(matrix, 0, -1, 0).setLineWidth(lineWidth);
            } else if (silk.length >= 0.1F) {
                thread.addVertex(matrix, 0, 0.25F, 0).setColor(0xBFD5DFDB)
                        .setNormal(matrix, 0, -1, 0).setLineWidth(lineWidth);
                thread.addVertex(matrix, 0, -silk.length, 0).setColor(0xE4F8E9C8)
                        .setNormal(matrix, 0, -1, 0).setLineWidth(lineWidth);
            }
        });

        if (silk.hasCaptive) {
            pose.pushPose();
            pose.translate(silk.captiveX, silk.captiveY, silk.captiveZ);
            pose.mulPose(Axis.YP.rotationDegrees(silk.ageInTicks * 1.8F));
            pose.scale(-silk.captiveWidth / 0.75F, -silk.captiveHeight, silk.captiveWidth / 0.75F);
            collector.submitModelPart(cocoonPart, pose, RenderTypes.entityCutout(SILK), light,
                    OverlayTexture.NO_OVERLAY, null, false, false, -1, null, outlineColor);
            pose.popPose();
            return;
        }
        if (silk.length < 0.1F) return;
        pose.pushPose();
        pose.translate(0, -silk.length, 0);
        pose.scale(-0.95F, -0.95F, 0.95F);
        collector.submitModelPart(lurePart, pose, RenderTypes.entityCutout(BODY), LightCoordsUtil.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, null, false, false, -1, null, outlineColor);
        pose.popPose();
    }
}
