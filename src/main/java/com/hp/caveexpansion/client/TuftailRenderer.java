package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Tuftail;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class TuftailRenderer extends MobRenderer<Tuftail, TuftailModel> {
    private static final ResourceLocation COAT = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/tuftail.png");

    TuftailRenderer(EntityRendererProvider.Context context) {
        super(context, new TuftailModel(context.bakeLayer(ForestRenderers.TUFTAIL)), 0.32F);
        addLayer(new ForagedItemLayer<>(this, context, getModel().root().getChild("chest"), "head", "snack"));
    }

    @Override
    protected void scale(Tuftail beast, PoseStack pose, float partial) {
        pose.scale(0.79F, 0.79F, 0.79F);
    }

    @Override
    public ResourceLocation getTextureLocation(Tuftail beast) {
        return COAT;
    }
}
