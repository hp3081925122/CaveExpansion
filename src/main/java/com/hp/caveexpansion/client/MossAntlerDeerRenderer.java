package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.MossAntlerDeer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class MossAntlerDeerRenderer extends MobRenderer<MossAntlerDeer, MossAntlerDeerModel.State, MossAntlerDeerModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/moss_antler_deer.png");

    MossAntlerDeerRenderer(EntityRendererProvider.Context context) {
        super(context, new MossAntlerDeerModel(context.bakeLayer(ForestRenderers.MOSS_ANTLER_DEER)), 0.54F);
    }

    @Override
    public MossAntlerDeerModel.State createRenderState() {
        return new MossAntlerDeerModel.State();
    }

    @Override
    public void extractRenderState(MossAntlerDeer deer, MossAntlerDeerModel.State state, float partial) {
        super.extractRenderState(deer, state, partial);
        state.mossy = deer.mossy();
        state.fleeing = deer.fleeing();
        state.grazing = deer.grazing(Mth.clamp(partial, 0, 1));
        state.alarmed = deer.alarmed();
    }

    @Override
    public Identifier getTextureLocation(MossAntlerDeerModel.State state) {
        return BODY;
    }

    @Override
    protected void scale(MossAntlerDeerModel.State state, PoseStack pose) {
        float scale = 0.87F * state.ageScale;
        pose.scale(scale, scale, scale);
    }
}
