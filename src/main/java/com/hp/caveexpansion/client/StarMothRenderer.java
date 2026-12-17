package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.StarMoth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class StarMothRenderer extends MobRenderer<StarMoth, StarMothModel.State, StarMothModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/star_moth.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/star_moth_glowmask.png");

    StarMothRenderer(EntityRendererProvider.Context context) {
        super(context, new StarMothModel(context.bakeLayer(ForestRenderers.STAR_MOTH)), 0.12F);
        addLayer(new LanternLayer(this));
    }

    @Override
    public StarMothModel.State createRenderState() {
        return new StarMothModel.State();
    }

    @Override
    public void extractRenderState(StarMoth moth, StarMothModel.State state, float partialTick) {
        super.extractRenderState(moth, state, partialTick);
        state.entityId = moth.getId();
        state.folded = moth.folded(partialTick);
        state.scattering = moth.scattering();
    }

    @Override
    public Identifier getTextureLocation(StarMothModel.State state) {
        return BODY;
    }

    @Override
    protected int getBlockLightLevel(StarMoth moth, BlockPos pos) {
        return Math.max(8, super.getBlockLightLevel(moth, pos));
    }

    @Override
    protected void scale(StarMothModel.State state, PoseStack stack) {
        stack.scale(0.5F, 0.5F, 0.5F);
    }

    private static final class LanternLayer extends RenderLayer<StarMothModel.State, StarMothModel> {
        private LanternLayer(StarMothRenderer renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, StarMothModel.State state,
                           float yaw, float pitch) {
            if (state.isInvisible) return;
            float phase = (state.ageInTicks + state.entityId * 0.73F) * 0.1122F;
            int opacity = state.scattering ? 255 : 181 - (int) (70 * Mth.cos(phase));
            collector.order(1).submitModel(
                    getParentModel(),
                    state,
                    pose,
                    RenderTypes.entityTranslucent(GLOW),
                    LightCoordsUtil.FULL_BRIGHT,
                    LivingEntityRenderer.getOverlayCoords(state, 0.0F),
                    ARGB.color(opacity, 255, 255, 255),
                    null,
                    state.outlineColor,
                    null
            );
        }
    }
}
