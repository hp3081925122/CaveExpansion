package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.TidalCast;
import com.hp.caveexpansion.entity.TideLife;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class TidalCastRenderer extends EntityRenderer<TidalCast> {
    private static final ResourceLocation WHALE = new ResourceLocation(MOD_ID, "textures/entity/dirge_leviathan.png");
    private static final ResourceLocation ANCHOR = new ResourceLocation(MOD_ID, "textures/entity/rust_mariner.png");
    private final DirgeLeviathanModel spirit;
    private final ModelPart anchor;

    TidalCastRenderer(EntityRendererProvider.Context context) {
        super(context);
        spirit = new DirgeLeviathanModel(context.bakeLayer(new ModelLayerLocation(TideLife.LEVIATHAN.getId(), "main")));
        anchor = context.bakeLayer(new ModelLayerLocation(TideLife.MARINER.getId(), "main")).getChild("anchor");
        anchor.x = anchor.z = 0;
        anchor.y = -4;
    }

    @Override public ResourceLocation getTextureLocation(TidalCast cast) {
        return cast.technique() == TidalCast.Technique.WHALE ? WHALE : ANCHOR;
    }

    @Override public void render(TidalCast cast, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        float t = cast.age(partial);
        if (t >= cast.endTime() + cast.technique().linger) return;
        if (cast.technique() == TidalCast.Technique.BELL) {
            TideCombatEffects.bell(pose.last().pose(), buffers, cast, t);
            return;
        }
        boolean whale = cast.technique() == TidalCast.Technique.WHALE;
        Vec3 axis = cast.direction(), tip = axis.scale(cast.distance(t));
        if (!whale && cast.user() instanceof Player player) {
            Vec3 hand = SilkHookRenderer.handPosition(player, InteractionHand.MAIN_HAND, partial).subtract(cast.position());
            float rewind = Mth.clamp((t - cast.endTime()) / cast.technique().linger, 0, 1);
            tip = tip.add(hand.scale(rewind));
            links(pose.last(), buffers.getBuffer(RenderType.lines()), hand, tip);
        }
        pose.pushPose();
        pose.translate(tip.x, tip.y, tip.z);
        pose.mulPose(Axis.YP.rotationDegrees((float)Mth.atan2(-axis.x, -axis.z) * Mth.RAD_TO_DEG));
        pose.mulPose(Axis.XP.rotationDegrees((float)Mth.atan2(axis.y, axis.horizontalDistance()) * Mth.RAD_TO_DEG));
        if (whale) {
            float grow = Mth.clamp(t / 4, 0, 1);
            float fade = Mth.clamp(1 - (t - cast.endTime()) / cast.technique().linger, 0, 1);
            float scale = 0.72F * grow * (0.5F + 0.5F * fade);
            pose.scale(-scale, -scale, scale);
            spirit.projection(t);
            int color = FastColor.ARGB32.color((int)(166 * grow * fade), 155, 224, 255);
            spirit.root().render(pose, buffers.getBuffer(RenderType.entityTranslucent(WHALE)),
                    LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, 155 / 255F, 224 / 255F, 1, (color >>> 24) / 255F);
        } else {
            pose.mulPose(Axis.ZP.rotationDegrees(t * 34));
            pose.scale(-0.85F, -0.85F, 0.85F);
            anchor.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(ANCHOR)), light, OverlayTexture.NO_OVERLAY);
        }
        pose.popPose();
    }

    // 链环沿绳轴交替转过九十度，收钩时从手端逐节消失。
    private static void links(PoseStack.Pose matrix, VertexConsumer lines, Vec3 hand, Vec3 tip) {
        Vec3 delta = tip.subtract(hand);
        int count = Mth.clamp((int)(delta.length() * 4), 1, 56);
        Vec3 step = delta.scale(1.0 / count), along = step.normalize();
        Vec3 side = along.cross(Math.abs(along.y) > 0.96 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0)).normalize().scale(0.036);
        Vec3 up = along.cross(side);
        for (int i = 0; i < count; i++) {
            Vec3 start = hand.add(step.scale(i)), next = start.add(step);
            Vec3 mid = start.add(step.scale(0.5));
            Vec3 offset = i % 2 == 0 ? side : up;
            edge(matrix, lines, start, mid.add(offset), 0xFF9BB4BD);
            edge(matrix, lines, mid.add(offset), next, 0xFFDEBB83);
            edge(matrix, lines, next, mid.subtract(offset), 0xFF655A58);
            edge(matrix, lines, mid.subtract(offset), start, 0xFF496071);
        }
    }

    private static void edge(PoseStack.Pose matrix, VertexConsumer lines, Vec3 a, Vec3 b, int color) {
        Vec3 n = b.subtract(a).normalize();
        lines.vertex(matrix.pose(), (float)a.x, (float)a.y, (float)a.z).color(color).normal(matrix.normal(), (float)n.x, (float)n.y, (float)n.z).endVertex();
        lines.vertex(matrix.pose(), (float)b.x, (float)b.y, (float)b.z).color(color).normal(matrix.normal(), (float)n.x, (float)n.y, (float)n.z).endVertex();
    }
}
