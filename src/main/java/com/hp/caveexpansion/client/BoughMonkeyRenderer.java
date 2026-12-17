package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.BoughMonkey;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class BoughMonkeyRenderer extends MobRenderer<BoughMonkey, BoughMonkeyModel.State, BoughMonkeyModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/bough_monkey.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/bough_monkey_glowmask.png");

    private static final float SIZE_MULTIPLIER = 1.125F;
    private static final float MODEL_SCALE = 0.8F * SIZE_MULTIPLIER;

    BoughMonkeyRenderer(EntityRendererProvider.Context context) {
        super(context, new BoughMonkeyModel(context.bakeLayer(ForestRenderers.BOUGH_MONKEY)), 0.28F * SIZE_MULTIPLIER);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
        addLayer(new ForagedItemLayer<>(this, getModel().root().getChild("body"), 0.0F, 0.0F, 0.58F, "snack"));
    }

    @Override
    public BoughMonkeyModel.State createRenderState() {
        return new BoughMonkeyModel.State();
    }

    @Override
    public void extractRenderState(BoughMonkey monkey, BoughMonkeyModel.State state, float partial) {
        super.extractRenderState(monkey, state, partial);
        float p = Mth.clamp(partial, 0, 1);
        state.hanging = monkey.hanging(p);
        state.leaping = monkey.leaping(p);
        state.nibbling = monkey.nibbling(p);
        var held = monkey.getMainHandItem();
        state.mainHandEmpty = held.isEmpty();
        itemModelResolver.updateForLiving(state.foragedItem, held, ItemDisplayContext.GROUND, monkey);
    }

    @Override
    public Identifier getTextureLocation(BoughMonkeyModel.State state) {
        return BODY;
    }

    @Override
    protected void scale(BoughMonkeyModel.State state, PoseStack pose) {
        // 倒挂时以碰撞箱上沿为支点，随翻身进度下移模型，保持脚底贴住枝叶。
        pose.translate(0, 0.94F * (SIZE_MULTIPLIER - 1.0F) * state.hanging, 0);
        pose.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
    }
}
