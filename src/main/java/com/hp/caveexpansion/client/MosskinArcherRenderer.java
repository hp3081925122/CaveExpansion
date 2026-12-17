package com.hp.caveexpansion.client;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Mob;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class MosskinArcherRenderer<T extends Mob> extends HumanoidMobRenderer<T, MosskinArcherModel.State, MosskinArcherModel> {
    private static final Identifier FREE = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/freed_mosskin_archer.png");
    private static final Identifier SKIN = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_archer.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_archer_glowmask.png");

    private final Identifier skin;

    MosskinArcherRenderer(EntityRendererProvider.Context context, boolean bound) {
        super(context, new MosskinArcherModel(context.bakeLayer(ForestRenderers.ARCHER), bound), 0.36F);
        skin = bound ? SKIN : FREE;
        if (bound) addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override
    public MosskinArcherModel.State createRenderState() {
        return new MosskinArcherModel.State();
    }

    @Override
    public void extractRenderState(T mob, MosskinArcherModel.State state, float partial) {
        super.extractRenderState(mob, state, partial);
        state.entityId = mob.getId();
    }

    @Override
    public Identifier getTextureLocation(MosskinArcherModel.State state) {
        return skin;
    }
}
