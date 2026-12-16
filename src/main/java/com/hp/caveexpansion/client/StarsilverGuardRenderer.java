package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.StarsilverGuard;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class StarsilverGuardRenderer extends MobRenderer<StarsilverGuard, StarsilverGuardModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/starsilver_guard.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/starsilver_guard_glowmask.png");

    StarsilverGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new StarsilverGuardModel(context.bakeLayer(ForestRenderers.STARSILVER_GUARD)), 0.59F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(StarsilverGuard mob) {
        return BODY;
    }
}
