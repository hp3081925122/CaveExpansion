package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GiantStarMoth;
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

final class GiantStarMothRenderer extends MobRenderer<GiantStarMoth, GiantStarMothModel.State, GiantStarMothModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/giant_star_moth.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/giant_star_moth_glowmask.png");

    GiantStarMothRenderer(EntityRendererProvider.Context context) {
        super(context, new GiantStarMothModel(context.bakeLayer(ForestRenderers.GIANT_STAR_MOTH)), 0.7F);
        addLayer(new LanternLayer(this));
    }

    @Override
    public GiantStarMothModel.State createRenderState() {
        return new GiantStarMothModel.State();
    }

    @Override
    public void extractRenderState(GiantStarMoth moth, GiantStarMothModel.State state, float partialTick) {
        super.extractRenderState(moth, state, partialTick);
        state.entityId = moth.getId();
        state.flight = moth.flight(partialTick);
        state.glide = moth.glide(partialTick);
        state.climb = moth.climb(partialTick);
        state.bank = moth.bank(partialTick);
        state.speed = moth.moveSpeed(partialTick);
        state.flapPhase = moth.flapPhase(partialTick);
        state.feedAnim = moth.feedAnim();
        state.feedAnimAge = moth.feedAnimAge(partialTick);
        state.glowBoost = moth.glowBoost(partialTick);
        state.ridden = moth.isVehicle();
        state.stamina = moth.staminaFraction();
    }

    @Override
    public Identifier getTextureLocation(GiantStarMothModel.State state) {
        return BODY;
    }

    @Override
    protected int getBlockLightLevel(GiantStarMoth moth, BlockPos pos) {
        return Math.max(8, super.getBlockLightLevel(moth, pos));
    }

    private static final class LanternLayer extends RenderLayer<GiantStarMothModel.State, GiantStarMothModel> {
        private LanternLayer(GiantStarMothRenderer renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, GiantStarMothModel.State state,
                           float yaw, float pitch) {
            if (state.isInvisible) return;
            float phase = (state.ageInTicks + state.entityId * 0.73F) * Mth.PI / 30;
            int baseOpacity = 75 + (int) (state.stamina * (140 + 36 * Mth.sin(phase)));
            int opacity = Mth.clamp(Math.round(Mth.lerp(state.glowBoost, baseOpacity, 252.0F)), 0, 255);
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
