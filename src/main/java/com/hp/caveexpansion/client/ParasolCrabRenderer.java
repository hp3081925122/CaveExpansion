package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ParasolCrab;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class ParasolCrabRenderer extends MobRenderer<ParasolCrab, ParasolCrabModel.State, ParasolCrabModel> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/parasol_crab.png");
    private static final Identifier GILLS = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/parasol_crab_glowmask.png");

    ParasolCrabRenderer(EntityRendererProvider.Context context) {
        super(context, new ParasolCrabModel(context.bakeLayer(ForestRenderers.PARASOL_CRAB)), 0.44F);
        addLayer(new GillLayer(this));
    }

    @Override
    public ParasolCrabModel.State createRenderState() {
        return new ParasolCrabModel.State();
    }

    @Override
    public void extractRenderState(ParasolCrab crab, ParasolCrabModel.State state, float partial) {
        super.extractRenderState(crab, state, partial);
        state.entityId = crab.getId();
        state.ripe = crab.ripe();
        state.concealment = crab.concealment(partial);
        state.snapTime = crab.snapTime(partial);
    }

    @Override
    public Identifier getTextureLocation(ParasolCrabModel.State state) {
        return TEXTURE;
    }

    @Override
    protected void scale(ParasolCrabModel.State state, PoseStack pose) {
        pose.scale(0.81F, 0.81F, 0.81F);
    }

    private static final class GillLayer extends RenderLayer<ParasolCrabModel.State, ParasolCrabModel> {
        private GillLayer(ParasolCrabRenderer renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, ParasolCrabModel.State state,
                           float yaw, float pitch) {
            if (state.isInvisible) return;
            collector.order(1).submitModel(
                    getParentModel(),
                    state,
                    pose,
                    RenderTypes.entityTranslucent(GILLS),
                    LightCoordsUtil.FULL_BRIGHT,
                    LivingEntityRenderer.getOverlayCoords(state, 0.0F),
                    -1,
                    null,
                    state.outlineColor,
                    null
            );
        }
    }
}
