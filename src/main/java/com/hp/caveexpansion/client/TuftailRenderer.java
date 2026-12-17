package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Tuftail;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class TuftailRenderer extends MobRenderer<Tuftail, TuftailModel.State, TuftailModel> {
    private static final Identifier COAT = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/tuftail.png");

    TuftailRenderer(EntityRendererProvider.Context context) {
        super(context, new TuftailModel(context.bakeLayer(ForestRenderers.TUFTAIL)), 0.32F);
        addLayer(new ForagedItemLayer<>(this, getModel().root().getChild("chest"), 0.08F, -0.06F, 0.58F, "head", "snack"));
    }

    @Override
    public TuftailModel.State createRenderState() {
        return new TuftailModel.State();
    }

    @Override
    public void extractRenderState(Tuftail beast, TuftailModel.State state, float partial) {
        super.extractRenderState(beast, state, partial);
        state.entityId = beast.getId();
        state.hide = beast.isInSittingPose() ? 0.82F : beast.curled(partial);
        state.sifting = beast.sifting(partial);
        state.fleeing = beast.fleeing();
        state.chewing = beast.chewing();
        state.carrying = beast.carrying();
        if (beast.hasParcel()) {
            itemModelResolver.updateForLiving(state.foragedItem, beast.getMainHandItem(), ItemDisplayContext.GROUND, beast);
        } else {
            state.foragedItem.clear();
        }
    }

    @Override
    protected void scale(TuftailModel.State state, PoseStack pose) {
        pose.scale(0.79F, 0.79F, 0.79F);
    }

    @Override
    public Identifier getTextureLocation(TuftailModel.State state) {
        return COAT;
    }
}
