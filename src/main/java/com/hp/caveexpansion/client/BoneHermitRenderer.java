package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.BoneHermit;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class BoneHermitRenderer extends MobRenderer<BoneHermit, BoneHermitModel> {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/bone_hermit.png");

    BoneHermitRenderer(EntityRendererProvider.Context context) {
        super(context, new BoneHermitModel(context.bakeLayer(ForestRenderers.BONE_HERMIT)), 0.38F);
    }

    @Override public ResourceLocation getTextureLocation(BoneHermit crab) { return SKIN; }
}
