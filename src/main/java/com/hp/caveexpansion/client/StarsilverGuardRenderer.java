package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.StarsilverGuard;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class StarsilverGuardRenderer extends MobRenderer<StarsilverGuard, StarsilverGuardModel.State, StarsilverGuardModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/starsilver_guard.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/starsilver_guard_glowmask.png");

    StarsilverGuardRenderer(EntityRendererProvider.Context context) {
        super(context, new StarsilverGuardModel(context.bakeLayer(ForestRenderers.STARSILVER_GUARD)), 0.59F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override
    public StarsilverGuardModel.State createRenderState() {
        return new StarsilverGuardModel.State();
    }

    @Override
    public void extractRenderState(StarsilverGuard mob, StarsilverGuardModel.State state, float partial) {
        super.extractRenderState(mob, state, partial);
        state.aggressive = mob.isAggressive();
        state.strikeTime = mob.strikeTime(partial);
        state.leftStrike = mob.leftStrike();
    }

    @Override
    public Identifier getTextureLocation(StarsilverGuardModel.State state) {
        return BODY;
    }
}
