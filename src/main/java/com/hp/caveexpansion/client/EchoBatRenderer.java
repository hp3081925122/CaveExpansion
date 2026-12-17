package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.EchoBat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class EchoBatRenderer extends MobRenderer<EchoBat, EchoBatModel> {
    private static final ResourceLocation BODY = new ResourceLocation(MOD_ID, "textures/entity/echo_bat.png");
    private static final ResourceLocation GLOW = new ResourceLocation(MOD_ID, "textures/entity/echo_bat_glowmask.png");

    EchoBatRenderer(EntityRendererProvider.Context context) {
        super(context, new EchoBatModel(context.bakeLayer(ForestRenderers.ECHO_BAT)), 0.32F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public ResourceLocation getTextureLocation(EchoBat bat) {
        return BODY;
    }

    @Override
    protected void scale(EchoBat bat, PoseStack pose, float partial) {
        // 1.20.1 无 Attributes.SCALE，按 0.8 * 1.1 = 0.88 保持与 1.21.1 一致的实体大小。
        pose.scale(0.88F, 0.88F, 0.88F);
    }
}
