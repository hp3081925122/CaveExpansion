package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GloamOwl;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class GloamOwlRenderer extends MobRenderer<GloamOwl, GloamOwlModel.State, GloamOwlModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/gloam_owl.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/gloam_owl_glowmask.png");

    GloamOwlRenderer(EntityRendererProvider.Context context) {
        super(context, new GloamOwlModel(context.bakeLayer(ForestRenderers.GLOAM_OWL)), 0.38F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override public GloamOwlModel.State createRenderState() { return new GloamOwlModel.State(); }

    @Override
    public void extractRenderState(GloamOwl owl, GloamOwlModel.State state, float partial) {
        super.extractRenderState(owl, state, partial);
        state.entityId = owl.getId();
        state.spread = owl.spread(partial);
        state.dive = owl.dive(partial);
        state.brake = owl.brake(partial);
        state.grounded = owl.grounded(partial);
        state.glide = owl.glide(partial);
        state.bank = owl.bank(partial);
        state.flapPhase = owl.flapPhase(partial);
        state.actionAge = owl.actionAge(partial);
        state.preenSide = owl.preenSide();
        state.action = owl.action();
    }

    @Override public Identifier getTextureLocation(GloamOwlModel.State state) { return BODY; }
}
