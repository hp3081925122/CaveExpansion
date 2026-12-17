package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LanternLoach;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class LanternLoachRenderer extends MobRenderer<LanternLoach, LanternLoachModel.State, LanternLoachModel> {
    private static final Identifier SKIN = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_loach.png");
    private static final Identifier LURES = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_loach_glowmask.png");

    LanternLoachRenderer(EntityRendererProvider.Context context) {
        super(context, new LanternLoachModel(context.bakeLayer(ForestRenderers.LANTERN_LOACH)), 0.2F);
        addLayer(new LureLayer(this));
    }

    @Override
    public LanternLoachModel.State createRenderState() {
        return new LanternLoachModel.State();
    }

    @Override
    public void extractRenderState(LanternLoach fish, LanternLoachModel.State state, float partialTick) {
        super.extractRenderState(fish, state, partialTick);
        state.entityId = fish.getId();
        state.grazing = fish.grazing(partialTick);
        state.inWater = fish.isInWater();
    }

    @Override
    public Identifier getTextureLocation(LanternLoachModel.State state) {
        return SKIN;
    }

    @Override
    protected void scale(LanternLoachModel.State state, PoseStack pose) {
        pose.scale(0.56F, 0.56F, 0.56F);
    }

    @Override
    protected void setupRotations(LanternLoachModel.State state, PoseStack pose, float bodyRot, float scale) {
        super.setupRotations(state, pose, bodyRot, scale);
        if (!state.inWater) {
            pose.translate(0.16F, 0.15F, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(90));
        }
    }

    private static final class LureLayer extends RenderLayer<LanternLoachModel.State, LanternLoachModel> {
        private LureLayer(LanternLoachRenderer renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, LanternLoachModel.State state,
                           float yaw, float pitch) {
            if (state.isInvisible) return;
            collector.order(1).submitModel(
                    getParentModel(),
                    state,
                    pose,
                    RenderTypes.entityTranslucent(LURES),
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
