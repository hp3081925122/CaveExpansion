package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.MossAntlerDeer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class MossAntlerDeerRenderer extends MobRenderer<MossAntlerDeer, MossAntlerDeerModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/moss_antler_deer.png");

    MossAntlerDeerRenderer(EntityRendererProvider.Context context) {
        super(context, new MossAntlerDeerModel(context.bakeLayer(ForestRenderers.MOSS_ANTLER_DEER)), 0.54F);
    }

    @Override
    public ResourceLocation getTextureLocation(MossAntlerDeer deer) {
        return BODY;
    }

    @Override
    protected void scale(MossAntlerDeer deer, PoseStack pose, float partial) {
        float scale = 0.87F * deer.getAgeScale();
        pose.scale(scale, scale, scale);
    }
}
