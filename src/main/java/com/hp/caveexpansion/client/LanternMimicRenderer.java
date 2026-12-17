package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LanternMimic;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class LanternMimicRenderer extends MobRenderer<LanternMimic, LanternMimicModel.State, LanternMimicModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_mimic.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_mimic_glowmask.png");

    LanternMimicRenderer(EntityRendererProvider.Context context) {
        super(context, new LanternMimicModel(context.bakeLayer(ForestRenderers.LANTERN_MIMIC)), 0.18F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public LanternMimicModel.State createRenderState() {
        return new LanternMimicModel.State();
    }

    @Override
    public void extractRenderState(LanternMimic insect, LanternMimicModel.State state, float partial) {
        super.extractRenderState(insect, state, partial);
        state.entityId = insect.getId();
        state.opened = insect.opened(partial);
        state.wingBeat = insect.wingBeat(partial);
        state.diving = insect.diving(partial);
        state.attackTime = insect.getAttackAnim(partial);
    }

    @Override
    public Identifier getTextureLocation(LanternMimicModel.State state) {
        return BODY;
    }

    @Override
    protected void scale(LanternMimicModel.State state, PoseStack pose) {
        pose.scale(0.8F, 0.8F, 0.8F);
    }
}
