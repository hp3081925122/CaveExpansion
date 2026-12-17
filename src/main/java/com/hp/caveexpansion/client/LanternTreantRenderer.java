package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LanternTreant;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class LanternTreantRenderer extends MobRenderer<LanternTreant, LanternTreantModel.State, LanternTreantModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_treant.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_treant_glowmask.png");

    LanternTreantRenderer(EntityRendererProvider.Context context) {
        super(context, new LanternTreantModel(context.bakeLayer(ForestRenderers.LANTERN_TREANT)), 0.98F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public LanternTreantModel.State createRenderState() {
        return new LanternTreantModel.State();
    }

    @Override
    public void extractRenderState(LanternTreant treant, LanternTreantModel.State state, float partial) {
        super.extractRenderState(treant, state, partial);
        state.action = treant.action();
        state.elapsed = treant.elapsed(partial);
        state.vineLength = treant.vineLength(state.elapsed);
        state.vital = treant.vital();
        state.aim = treant.aim();
    }

    @Override
    public Identifier getTextureLocation(LanternTreantModel.State state) {
        return BODY;
    }

    @Override
    protected void scale(LanternTreantModel.State state, PoseStack pose) {
        if (state.vital) pose.scale(1.12F, 1.12F, 1.12F);
    }

    @Override
    protected void setupRotations(LanternTreantModel.State state, PoseStack pose, float bodyRot, float scale) {
        super.setupRotations(state, pose, state.action == LanternTreant.IDLE ? bodyRot : state.aim, scale);
    }
}
