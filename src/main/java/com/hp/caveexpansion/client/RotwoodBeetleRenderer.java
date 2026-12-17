package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.RotwoodBeetle;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class RotwoodBeetleRenderer extends MobRenderer<RotwoodBeetle, RotwoodBeetleModel.State, RotwoodBeetleModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/rotwood_beetle.png");
    private static final Identifier EYES = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/rotwood_beetle_glowmask.png");

    RotwoodBeetleRenderer(EntityRendererProvider.Context context) {
        super(context, new RotwoodBeetleModel(context.bakeLayer(ForestRenderers.ROTWOOD_BEETLE)), 0.92F);
        addLayer(new CanopyGlowLayer<>(this, EYES));
    }

    @Override
    public RotwoodBeetleModel.State createRenderState() {
        return new RotwoodBeetleModel.State();
    }

    @Override
    public void extractRenderState(RotwoodBeetle beetle, RotwoodBeetleModel.State state, float partial) {
        super.extractRenderState(beetle, state, partial);
        state.action = beetle.action();
        state.animationTime = beetle.animationTime(partial);
        state.biteTime = beetle.biteTime(partial);
    }

    @Override
    public Identifier getTextureLocation(RotwoodBeetleModel.State state) {
        return BODY;
    }
}
