package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.BoughMonkey;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class BoughMonkeyRenderer extends MobRenderer<BoughMonkey, BoughMonkeyModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/bough_monkey.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/bough_monkey_glowmask.png");

    private static final float SIZE_MULTIPLIER = 1.125F;
    private static final float MODEL_SCALE = 0.8F * SIZE_MULTIPLIER;

    BoughMonkeyRenderer(EntityRendererProvider.Context context) {
        super(context, new BoughMonkeyModel(context.bakeLayer(ForestRenderers.BOUGH_MONKEY)), 0.28F * SIZE_MULTIPLIER);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
        addLayer(new ForagedItemLayer<>(this, context, getModel().root().getChild("body"), "snack"));
    }

    @Override
    public ResourceLocation getTextureLocation(BoughMonkey monkey) {
        return BODY;
    }

    @Override
    protected void scale(BoughMonkey monkey, PoseStack pose, float partial) {
        // 倒挂时以碰撞箱上沿为支点，随翻身进度下移模型，保持脚底贴住枝叶。
        pose.translate(0, 0.94F * (SIZE_MULTIPLIER - 1.0F) * monkey.hanging(partial), 0);
        pose.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
    }
}
