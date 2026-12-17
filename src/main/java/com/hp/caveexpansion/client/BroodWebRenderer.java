package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.BroodWeb;
import com.hp.caveexpansion.entity.ForestBroodmother;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class BroodWebRenderer extends EntityRenderer<BroodWeb> {
    private static final ResourceLocation SILK = new ResourceLocation(MOD_ID, "textures/entity/brood_web.png");

    BroodWebRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(BroodWeb web) {
        return SILK;
    }

    @Override
    public void render(BroodWeb web, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float age = web.age(partial);
        float tension = Mth.clamp(1 + age / ForestBroodmother.SPIN, 0, 1);
        float fade = Mth.clamp((BroodWeb.LIFETIME - age) / 10, 0, 1);
        float radius = age < 0 ? 0.55F + 1.29F * tension : 1.84F;
        int color = age < 0 ? 0xFFFFB266 : 0xFFFFFFFF;
        // 预警期丝网随抛射迅速铺开，张成后中心脉动拱起并立起交叉锚丝。
        float peak = age < 0 ? 0.08F + 0.14F * tension : (0.34F + 0.08F * Mth.sin(age * 0.34F)) * fade;
        var silk = buffers.getBuffer(RenderType.entityCutoutNoCull(SILK));
        for (int i = 0; i < 16; i++) {
            float a = Mth.TWO_PI * i / 16;
            float b = Mth.TWO_PI * (i + 1) / 16;
            point(silk, pose.last(), 0, peak, 0, radius, color);
            point(silk, pose.last(), Mth.cos(a), 0, Mth.sin(a), radius, color);
            point(silk, pose.last(), Mth.cos(b), 0, Mth.sin(b), radius, color);
            point(silk, pose.last(), 0, peak, 0, radius, color);
        }
        // 中心立体十字黏丝核，消除纯贴地薄片的单薄感。
        float spire = age < 0 ? 0.25F * tension : (0.58F + 0.1F * Mth.sin(age * 0.34F)) * fade;
        if (spire > 0.04F) {
            float w = 0.28F * (age < 0 ? tension : fade);
            crossQuad(silk, pose.last(), -w, 0.03F, -w, w, 0.03F + spire, w, color);
            crossQuad(silk, pose.last(), -w, 0.03F, w, w, 0.03F + spire, -w, color);
        }
        // 抛射预警期间绘制从巢母喷向落点的绷紧蛛丝束。
        if (age < 0) {
            ForestBroodmother boss = BroodEffects.nearestMother(web);
            if (boss != null) {
                Vec3 from = boss.getPosition(partial).add(0, 1.35, 0).subtract(web.getPosition(partial));
                Vec3 end = from.lerp(new Vec3(0, 0.12, 0), Mth.clamp(tension * 1.35F, 0, 1));
                strand(silk, pose.last(), from, end, 0.09F, 0xFFFFD89A);
            }
        }
        super.render(web, yaw, partial, pose, buffers, light);
    }

    private static void point(VertexConsumer out, PoseStack.Pose pose, float x, float y, float z, float radius, int tint) {
        out.vertex(pose.pose(), x * radius, 0.035F + y, z * radius).color(tint)
                .uv(0.5F + x * 0.5F, 0.5F + z * 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY)
                .uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
    }

    private static void crossQuad(VertexConsumer out, PoseStack.Pose pose,
                                  float x0, float y0, float z0, float x1, float y1, float z1, int tint) {
        out.vertex(pose.pose(), x0, y1, z0).color(tint).uv(0.35F, 0.35F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
        out.vertex(pose.pose(), x1, y1, z1).color(tint).uv(0.65F, 0.35F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
        out.vertex(pose.pose(), x1, y0, z1).color(tint).uv(0.65F, 0.65F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
        out.vertex(pose.pose(), x0, y0, z0).color(tint).uv(0.35F, 0.65F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
    }

    private static void strand(VertexConsumer out, PoseStack.Pose pose, Vec3 a, Vec3 b, float halfWidth, int tint) {
        Vec3 axis = b.subtract(a);
        if (axis.lengthSqr() < 0.01) return;
        Vec3 side = new Vec3(-axis.z, 0, axis.x);
        side = side.lengthSqr() < 1.0E-4 ? new Vec3(halfWidth, 0, 0) : side.normalize().scale(halfWidth);
        Vec3 up = new Vec3(0, halfWidth, 0);
        for (Vec3 span : new Vec3[]{side, up}) {
            Vec3 a0 = a.subtract(span), a1 = a.add(span), b0 = b.subtract(span), b1 = b.add(span);
            out.vertex(pose.pose(), (float) a0.x, (float) a0.y, (float) a0.z).color(tint).uv(0.46F, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
            out.vertex(pose.pose(), (float) a1.x, (float) a1.y, (float) a1.z).color(tint).uv(0.54F, 0).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
            out.vertex(pose.pose(), (float) b1.x, (float) b1.y, (float) b1.z).color(tint).uv(0.54F, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
            out.vertex(pose.pose(), (float) b0.x, (float) b0.y, (float) b0.z).color(tint).uv(0.46F, 1).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(LightTexture.FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
        }
    }
}
