package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GloamClimber;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class GloamClimberRenderer extends MobRenderer<GloamClimber, GloamClimberModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/gloam_climber.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/gloam_climber_glowmask.png");

    GloamClimberRenderer(EntityRendererProvider.Context context) {
        super(context, new GloamClimberModel(context.bakeLayer(ForestRenderers.GLOAM_CLIMBER)), 0.33F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(GloamClimber lizard) {
        return BODY;
    }

    @Override
    protected void scale(GloamClimber lizard, PoseStack pose, float partial) {
        pose.scale(0.72F, 0.72F, 0.72F);
    }

    @Override
    protected void setupRotations(GloamClimber lizard, PoseStack pose, float age, float yaw, float partial, float scale) {
        Direction toward = lizard.wall();
        boolean clinging = toward != Direction.DOWN && lizard.isAlive();
        super.setupRotations(lizard, pose, age, clinging ? toward.toYRot() : yaw, partial, scale);
        if (clinging) {
            pose.translate(0, 0.29F, -0.41F);
            pose.mulPose(Axis.XP.rotationDegrees(90));
        }
    }
}
