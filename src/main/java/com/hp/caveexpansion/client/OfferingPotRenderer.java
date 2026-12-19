package com.hp.caveexpansion.client;

import com.hp.caveexpansion.OfferingPot.Contents;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.DecoratedPotRenderer;
import net.minecraft.util.Mth;

final class OfferingPotRenderer implements BlockEntityRenderer<Contents> {
    private final DecoratedPotRenderer pot;

    OfferingPotRenderer(BlockEntityRendererProvider.Context context) {
        pot = new DecoratedPotRenderer(context);
    }

    @Override public void render(Contents tile, float partial, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        if (tile.wobbleStart >= 0 && tile.getLevel() != null) {
            float t = (tile.getLevel().getGameTime() - tile.wobbleStart + partial) / (tile.accepted ? 7 : 10);
            if (t >= 0 && t <= 1) {
                pose.translate(0.5, 0, 0.5);
                float yaw = 180 - tile.getDirection().toYRot();
                pose.mulPose(Axis.YP.rotationDegrees(yaw));
                if (tile.accepted) {
                    float a = t * Mth.TWO_PI;
                    pose.mulPose(Axis.XP.rotation(-1.5F * (Mth.cos(a) + 0.5F) * Mth.sin(a / 2) / 64));
                    pose.mulPose(Axis.ZP.rotation(Mth.sin(a) / 64));
                } else {
                    pose.mulPose(Axis.YP.rotation(Mth.sin(-3 * Mth.PI * t) * (1 - t) / 8));
                }
                pose.mulPose(Axis.YP.rotationDegrees(-yaw));
                pose.translate(-0.5, 0, -0.5);
            }
        }
        pot.render(tile, partial, pose, buffers, light, overlay);
        pose.popPose();
    }
}
