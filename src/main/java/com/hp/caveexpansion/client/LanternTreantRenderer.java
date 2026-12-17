package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LanternTreant;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class LanternTreantRenderer extends MobRenderer<LanternTreant, LanternTreantModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_treant.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_treant_glowmask.png");

    LanternTreantRenderer(EntityRendererProvider.Context context) {
        super(context, new LanternTreantModel(context.bakeLayer(ForestRenderers.LANTERN_TREANT)), 0.98F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(LanternTreant treant) {
        return BODY;
    }

    @Override
    protected void scale(LanternTreant treant, PoseStack pose, float partial) {
        if (treant.vital()) pose.scale(1.12F, 1.12F, 1.12F);
    }

    @Override
    protected void setupRotations(LanternTreant treant, PoseStack pose, float age, float yaw, float partial, float scale) {
        super.setupRotations(treant, pose, age, treant.action() == LanternTreant.IDLE ? yaw : treant.aim(), partial, scale);
    }
}
