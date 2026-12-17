package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Mosskin;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class MosskinRenderer extends MobRenderer<Mosskin, MosskinModel.State, MosskinModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin.png");
    private static final Identifier WEAVER = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_weaver.png");
    private static final Identifier LAPIDARY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_lapidary.png");
    private static final Identifier MINER = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_miner.png");
    private static final Identifier FISHER = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_fisher.png");
    private static final Identifier HERDER = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_herder.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_glowmask.png");

    MosskinRenderer(EntityRendererProvider.Context context) {
        super(context, new MosskinModel(context.bakeLayer(ForestRenderers.MOSSKIN)), 0.36F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
        addLayer(new ForagedItemLayer<>(this, getModel().root().getChild("body"), 0.46F, -0.1F, 0.86F, "right_arm"));
    }

    @Override
    public MosskinModel.State createRenderState() {
        return new MosskinModel.State();
    }

    @Override
    public void extractRenderState(Mosskin mob, MosskinModel.State state, float partial) {
        super.extractRenderState(mob, state, partial);
        state.entityId = mob.getId();
        state.greetingRemaining = Math.max(0, mob.greetingTicks() - partial);
        state.workRemaining = Math.max(0, mob.workTicks() - partial);
        state.craft = mob.craft();
        var item = mob.workItem();
        state.hasWorkItem = !item.isEmpty();
        itemModelResolver.updateForLiving(state.foragedItem, item, ItemDisplayContext.GROUND, mob);
    }

    @Override
    public Identifier getTextureLocation(MosskinModel.State state) {
        return switch (state.craft) {
            case FORAGER -> BODY;
            case WEAVER -> WEAVER;
            case LAPIDARY -> LAPIDARY;
            case MINER -> MINER;
            case HERDER -> HERDER;
            case FISHER -> FISHER;
        };
    }
}
