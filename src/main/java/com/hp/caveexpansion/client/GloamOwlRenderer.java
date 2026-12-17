package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GloamOwl;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class GloamOwlRenderer extends MobRenderer<GloamOwl, GloamOwlModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/gloam_owl.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/gloam_owl_glowmask.png");

    GloamOwlRenderer(EntityRendererProvider.Context context) {
        super(context, new GloamOwlModel(context.bakeLayer(ForestRenderers.GLOAM_OWL)), 0.38F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override public ResourceLocation getTextureLocation(GloamOwl owl) { return BODY; }
}
