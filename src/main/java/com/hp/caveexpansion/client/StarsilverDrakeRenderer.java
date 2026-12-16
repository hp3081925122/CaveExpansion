package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.StarsilverDrake;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class StarsilverDrakeRenderer extends MobRenderer<StarsilverDrake, StarsilverDrakeModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/starsilver_drake.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/starsilver_drake_glowmask.png");

    StarsilverDrakeRenderer(EntityRendererProvider.Context context) {
        super(context, new StarsilverDrakeModel(context.bakeLayer(ForestRenderers.STARSILVER_DRAKE)), 1.4F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(StarsilverDrake mob) {
        return BODY;
    }
}
