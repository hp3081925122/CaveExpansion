package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LanternMimic;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class LanternMimicRenderer extends MobRenderer<LanternMimic, LanternMimicModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_mimic.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_mimic_glowmask.png");

    LanternMimicRenderer(EntityRendererProvider.Context context) {
        super(context, new LanternMimicModel(context.bakeLayer(ForestRenderers.LANTERN_MIMIC)), 0.18F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(LanternMimic insect) {
        return BODY;
    }

    @Override
    protected void scale(LanternMimic insect, PoseStack pose, float partial) {
        pose.scale(0.8F, 0.8F, 0.8F);
    }
}
