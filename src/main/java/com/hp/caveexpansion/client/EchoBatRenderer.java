package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.EchoBat;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class EchoBatRenderer extends MobRenderer<EchoBat, EchoBatModel.State, EchoBatModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/echo_bat.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/echo_bat_glowmask.png");

    EchoBatRenderer(EntityRendererProvider.Context context) {
        super(context, new EchoBatModel(context.bakeLayer(ForestRenderers.ECHO_BAT)), 0.32F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public EchoBatModel.State createRenderState() {
        return new EchoBatModel.State();
    }

    @Override
    public void extractRenderState(EchoBat bat, EchoBatModel.State state, float partial) {
        super.extractRenderState(bat, state, partial);
        state.entityId = bat.getId();
        state.call = bat.call(partial);
        state.dive = bat.dive(partial);
        state.coast = bat.coast(partial);
        state.bank = bat.bank(partial);
    }

    @Override
    public Identifier getTextureLocation(EchoBatModel.State state) {
        return BODY;
    }

    @Override
    protected void scale(EchoBatModel.State state, PoseStack pose) {
        pose.scale(0.8F, 0.8F, 0.8F);
    }
}
