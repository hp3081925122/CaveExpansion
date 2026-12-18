package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.SkyRay;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class SkyRayRenderer extends MobRenderer<SkyRay, SkyRayModel> {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/sky_ray.png");

    SkyRayRenderer(EntityRendererProvider.Context context) {
        super(context, new SkyRayModel(context.bakeLayer(ForestRenderers.SKY_RAY)), 0);
    }

    @Override public ResourceLocation getTextureLocation(SkyRay ray) { return SKIN; }

    @Override protected int getBlockLightLevel(SkyRay ray, BlockPos pos) {
        return Math.max(13, super.getBlockLightLevel(ray, pos));
    }

    @Override protected void scale(SkyRay ray, PoseStack pose, float partialTick) {
        pose.scale(1.32F, 1.32F, 1.32F);
    }
}
