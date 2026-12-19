package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Broodling;
import com.hp.caveexpansion.entity.ForestBroodmother;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.SpiderRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class ForestBroodmotherRenderer extends MobRenderer<ForestBroodmother, ForestBroodmotherModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/forest_broodmother.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/forest_broodmother_glowmask.png");

    ForestBroodmotherRenderer(EntityRendererProvider.Context context) {
        super(context, new ForestBroodmotherModel(context.bakeLayer(ForestRenderers.BROODMOTHER)), 1.36F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(ForestBroodmother boss) {
        return BODY;
    }

    static final class Young extends SpiderRenderer<Broodling> {
        private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/broodling.png");

        Young(EntityRendererProvider.Context context) {
            super(context);
            shadowRadius = 0.4F;
        }

        @Override
        public ResourceLocation getTextureLocation(Broodling child) {
            return SKIN;
        }

        @Override
        protected void scale(Broodling child, PoseStack pose, float partial) {
            pose.scale(0.55F, 0.55F, 0.55F);
        }
    }
}
