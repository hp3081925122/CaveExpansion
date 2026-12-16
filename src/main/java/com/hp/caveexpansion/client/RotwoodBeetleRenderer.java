package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.RotwoodBeetle;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class RotwoodBeetleRenderer extends MobRenderer<RotwoodBeetle, RotwoodBeetleModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/rotwood_beetle.png");
    private static final ResourceLocation EYES = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/rotwood_beetle_glowmask.png");

    RotwoodBeetleRenderer(EntityRendererProvider.Context context) {
        super(context, new RotwoodBeetleModel(context.bakeLayer(ForestRenderers.ROTWOOD_BEETLE)), 0.92F);
        addLayer(new CanopyGlowLayer<>(this, EYES));
    }

    @Override
    public ResourceLocation getTextureLocation(RotwoodBeetle beetle) {
        return BODY;
    }
}
