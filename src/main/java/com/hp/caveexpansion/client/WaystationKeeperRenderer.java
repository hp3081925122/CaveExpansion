package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.WaystationKeeper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.world.entity.HumanoidArm;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class WaystationKeeperRenderer extends HumanoidMobRenderer<WaystationKeeper, HumanoidRenderState, WaystationKeeperModel> {
    private static final Identifier SKIN = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/waystation_keeper.png");
    private static final Identifier LIGHTS = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/waystation_keeper_glowmask.png");

    WaystationKeeperRenderer(EntityRendererProvider.Context context) {
        super(context, new WaystationKeeperModel(context.bakeLayer(ForestRenderers.WAYSTATION_KEEPER)), 0.42F);
        addLayer(new Lights(this));
    }

    @Override
    public HumanoidRenderState createRenderState() {
        return new HumanoidRenderState();
    }

    @Override
    protected HumanoidModel.ArmPose getArmPose(WaystationKeeper mob, HumanoidArm arm) {
        return arm == mob.getMainArm() ? HumanoidModel.ArmPose.ITEM : HumanoidModel.ArmPose.EMPTY;
    }

    @Override
    public Identifier getTextureLocation(HumanoidRenderState state) {
        return SKIN;
    }

    private static final class Lights extends RenderLayer<HumanoidRenderState, WaystationKeeperModel> {
        Lights(WaystationKeeperRenderer renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack pose, SubmitNodeCollector collector, int light, HumanoidRenderState state,
                           float yaw, float pitch) {
            if (state.isInvisible) return;
            collector.order(1).submitModel(
                    getParentModel(),
                    state,
                    pose,
                    RenderTypes.entityTranslucent(LIGHTS),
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
