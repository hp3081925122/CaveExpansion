package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.SkyHook;
import com.hp.caveexpansion.entity.TideLife;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

final class SkyHookRenderer extends EntityRenderer<SkyHook> {
    static final ModelLayerLocation LAYER = new ModelLayerLocation(TideLife.HOOK.getId(), "main");
    private static final ResourceLocation SKIN = TideLife.HOOK.getId().withPath(path -> "textures/entity/" + path + ".png");
    private final ModelPart floatBody, light, fish, tail, left, right;

    SkyHookRenderer(EntityRendererProvider.Context context) {
        super(context);
        var model = context.bakeLayer(LAYER);
        floatBody = model.getChild("float");
        light = model.getChild("light");
        fish = model.getChild("fish");
        tail = fish.getChild("tail");
        left = fish.getChild("left");
        right = fish.getChild("right");
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("float", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -2.5F, -2.5F, 5, 5, 5)
                .texOffs(0, 10).addBox(-3, -0.5F, -3, 6, 2, 6)
                .texOffs(24, 0).addBox(-1, -4.5F, -1, 2, 7, 2), PartPose.ZERO);
        root.addOrReplaceChild("light", CubeListBuilder.create().texOffs(46, 18)
                .addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3), PartPose.offset(0, -5.25F, 0));
        var fish = root.addOrReplaceChild("fish", CubeListBuilder.create()
                .texOffs(32, 0).addBox(-2, -2.5F, -5, 4, 5, 10)
                .texOffs(22, 18).addBox(0, -7.25F, -3, 0, 5, 8, EnumSet.of(Direction.WEST)), PartPose.ZERO);
        fish.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(36, 16)
                .addBox(0, -4.5F, -0.3F, 0, 9, 7, EnumSet.of(Direction.WEST)), PartPose.offset(0, 0, 5));
        fish.addOrReplaceChild("left", CubeListBuilder.create().texOffs(0, 19)
                .addBox(0, 0, 0, 7, 0, 9, EnumSet.of(Direction.DOWN)), PartPose.offset(2, 0.3F, -2.4F));
        fish.addOrReplaceChild("right", CubeListBuilder.create().texOffs(0, 19).mirror()
                .addBox(-7, 0, 0, 7, 0, 9, EnumSet.of(Direction.DOWN)), PartPose.offset(-2, 0.3F, -2.4F));
        return LayerDefinition.create(mesh, 64, 32);
    }

    @Override public ResourceLocation getTextureLocation(SkyHook hook) { return SKIN; }

    @Override public void render(SkyHook hook, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int packed) {
        var player = hook.getPlayerOwner();
        if (player == null) return;
        float t = hook.age(partial), bite = hook.bite(partial);
        boolean hooked = bite >= 0 && bite < SkyHook.WINDOW;
        float cast = Mth.clamp(t / 8, 0, 1);
        Vec3 grip = SilkHookRenderer.handPosition(player, hook.hand(), partial).subtract(hook.position());
        double bob = hooked ? -0.38 - 0.14 * Mth.sin(bite * 1.28F) : 0.13 * Mth.sin(t * 0.19F);
        Vec3 point = grip.scale(1 - cast).add(0, bob + 0.62 * Mth.sin(cast * Mth.PI), 0);
        pose.pushPose();
        pose.translate(point.x, point.y, point.z);
        drawLine(pose, buffers, grip.subtract(point), hooked);
        pose.scale(-1, -1, 1);
        int tint = hooked ? 0xFFFFB53C : 0xFF72E4F9;
        var opaque = buffers.getBuffer(RenderType.entityCutoutNoCull(SKIN));
        floatBody.yRot = light.yRot = t * 0.09F;
        floatBody.render(pose, opaque, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        light.xScale = light.yScale = light.zScale = hooked ? 2.2F + 0.16F * Mth.sin(bite * 0.77F) : 1.35F;
        light.render(pose, opaque, LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY,
                (tint >> 16 & 255) / 255F, (tint >> 8 & 255) / 255F, (tint & 255) / 255F, 1);
        if (bite >= -32 && bite < 8) {
            // 先在浮漂周围盘旋，再从侧上方俯冲咬饵。
            float progress = Mth.clamp(1 + bite / 32, 0, 1);
            float angle = progress * 4.65F + hook.getId();
            float r = 0.14F + 2.5F * (1 - progress);
            float opacity = Mth.clamp(Math.min((32 + bite) / 7, 1 - bite / 8), 0, 1);
            fish.x = 16 * r * Mth.cos(angle);
            fish.z = 16 * r * Mth.sin(angle);
            fish.y = -12 + progress * 12 + 4 * Mth.sin(angle) + Math.max(0, bite);
            fish.yRot = (float)Mth.atan2(Mth.cos(angle) + 4.65F * (1 - progress) * Mth.sin(angle),
                    Mth.sin(angle) - 4.65F * (1 - progress) * Mth.cos(angle));
            fish.xRot = 0.43F * progress;
            tail.yRot = 0.5F * Mth.sin(t * 0.68F);
            left.zRot = 0.33F + 0.46F * Mth.sin(t * 0.48F);
            right.zRot = -left.zRot;
            int color = FastColor.ARGB32.color((int)(230 * opacity), 255, 255, 255);
            fish.render(pose, buffers.getBuffer(RenderType.entityTranslucent(SKIN)), LightTexture.FULL_BRIGHT,
                    OverlayTexture.NO_OVERLAY, 1, 1, 1, (color >>> 24) / 255F);
        }
        pose.popPose();
    }

    private static void drawLine(PoseStack pose, MultiBufferSource buffers, Vec3 grip, boolean taut) {
        var out = buffers.getBuffer(RenderType.lines());
        var matrix = pose.last();
        int color = taut ? 0xFFFDD07C : 0xFF87CECE;
        Vec3 from = Vec3.ZERO;
        for (int i = 1; i <= 16; i++) {
            float u = i / 16F;
            Vec3 to = grip.scale(u).add(0, taut ? 0 : -u * (1 - u) * 1.68, 0);
            Vec3 n = to.subtract(from).normalize();
            out.vertex(matrix.pose(), (float)from.x, (float)from.y, (float)from.z).color(color)
                    .normal(matrix.normal(), (float)n.x, (float)n.y, (float)n.z).endVertex();
            out.vertex(matrix.pose(), (float)to.x, (float)to.y, (float)to.z).color(color)
                    .normal(matrix.normal(), (float)n.x, (float)n.y, (float)n.z).endVertex();
            from = to;
        }
    }
}
