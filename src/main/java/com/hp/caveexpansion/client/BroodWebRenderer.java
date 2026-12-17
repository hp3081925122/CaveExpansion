package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.BroodWeb;
import com.hp.caveexpansion.entity.ForestBroodmother;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class BroodWebRenderer extends EntityRenderer<BroodWeb, BroodWebRenderer.State> {
    private static final Identifier SILK = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/brood_web.png");

    static final class State extends EntityRenderState {
        float age;
        boolean hasStrand;
        Vec3 strandFrom = Vec3.ZERO;
    }

    BroodWebRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(BroodWeb web, State state, float partial) {
        super.extractRenderState(web, state, partial);
        state.age = web.age(partial);
        state.hasStrand = false;
        if (state.age < 0) {
            ForestBroodmother boss = BroodEffects.nearestMother(web);
            if (boss != null) {
                state.hasStrand = true;
                state.strandFrom = boss.getPosition(partial).add(0, 1.35, 0).subtract(web.getPosition(partial));
            }
        }
    }

    @Override
    public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
        float age = state.age;
        float tension = Mth.clamp(1 + age / ForestBroodmother.SPIN, 0, 1);
        float fade = Mth.clamp((BroodWeb.LIFETIME - age) / 10, 0, 1);
        float radius = age < 0 ? 0.55F + 1.29F * tension : 1.84F;
        int color = age < 0 ? 0xFFFFB266 : 0xFFFFFFFF;
        // 预警期丝网随抛射迅速铺开，张成后中心脉动拱起并立起交叉锚丝。
        float peak = age < 0 ? 0.08F + 0.14F * tension : (0.34F + 0.08F * Mth.sin(age * 0.34F)) * fade;
        float spire = age < 0 ? 0.25F * tension : (0.58F + 0.1F * Mth.sin(age * 0.34F)) * fade;
        boolean hasStrand = state.hasStrand;
        Vec3 strandFrom = state.strandFrom;
        collector.submitCustomGeometry(pose, RenderTypes.entityCutout(SILK), (matrix, silk) -> {
            for (int i = 0; i < 16; i++) {
                float a = Mth.TWO_PI * i / 16;
                float b = Mth.TWO_PI * (i + 1) / 16;
                point(silk, matrix, 0, peak, 0, radius, color);
                point(silk, matrix, Mth.cos(a), 0, Mth.sin(a), radius, color);
                point(silk, matrix, Mth.cos(b), 0, Mth.sin(b), radius, color);
                point(silk, matrix, 0, peak, 0, radius, color);
            }
            // 中心立体十字黏丝核，消除纯贴地薄片的单薄感。
            if (spire > 0.04F) {
                float w = 0.28F * (age < 0 ? tension : fade);
                crossQuad(silk, matrix, -w, 0.03F, -w, w, 0.03F + spire, w, color);
                crossQuad(silk, matrix, -w, 0.03F, w, w, 0.03F + spire, -w, color);
            }
            // 抛射预警期间绘制从巢母喷向落点的绷紧蛛丝束。
            if (hasStrand) {
                Vec3 end = strandFrom.lerp(new Vec3(0, 0.12, 0), Mth.clamp(tension * 1.35F, 0, 1));
                strand(silk, matrix, strandFrom, end, 0.09F, 0xFFFFD89A);
            }
        });
        super.submit(state, pose, collector, camera);
    }

    private static void point(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float radius, int tint) {
        out.addVertex(pose, x * radius, 0.035F + y, z * radius).setColor(tint)
                .setUv(0.5F + x * 0.5F, 0.5F + z * 0.5F).setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    private static void crossQuad(VertexConsumer out, PoseStack.Pose pose,
                                  float x0, float y0, float z0, float x1, float y1, float z1, int tint) {
        out.addVertex(pose, x0, y1, z0).setColor(tint).setUv(0.35F, 0.35F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        out.addVertex(pose, x1, y1, z1).setColor(tint).setUv(0.65F, 0.35F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        out.addVertex(pose, x1, y0, z1).setColor(tint).setUv(0.65F, 0.65F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        out.addVertex(pose, x0, y0, z0).setColor(tint).setUv(0.35F, 0.65F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    private static void strand(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, float halfWidth, int tint) {
        Vec3 axis = b.subtract(a);
        if (axis.lengthSqr() < 0.01) return;
        Vec3 side = new Vec3(-axis.z, 0, axis.x);
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(halfWidth, 0, 0) : side.normalize().scale(halfWidth);
        Vec3 up = new Vec3(0, halfWidth, 0);
        for (Vec3 span : new Vec3[]{side, up}) {
            Vec3 a0 = a.subtract(span), a1 = a.add(span), b0 = b.subtract(span), b1 = b.add(span);
            out.addVertex(pose, (float) a0.x, (float) a0.y, (float) a0.z).setColor(tint).setUv(0.46F, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
            out.addVertex(pose, (float) a1.x, (float) a1.y, (float) a1.z).setColor(tint).setUv(0.54F, 0).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
            out.addVertex(pose, (float) b1.x, (float) b1.y, (float) b1.z).setColor(tint).setUv(0.54F, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
            out.addVertex(pose, (float) b0.x, (float) b0.y, (float) b0.z).setColor(tint).setUv(0.46F, 1).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightCoordsUtil.FULL_BRIGHT).setNormal(pose, 0, 1, 0);
        }
    }
}
