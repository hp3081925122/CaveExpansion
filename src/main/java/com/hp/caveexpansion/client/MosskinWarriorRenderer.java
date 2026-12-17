package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.MosskinWarrior;
import com.hp.caveexpansion.entity.WarriorSpear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class MosskinWarriorRenderer extends MobRenderer<MosskinWarrior, MosskinWarriorModel.State, MosskinWarriorModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_warrior.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_warrior_glowmask.png");

    MosskinWarriorRenderer(EntityRendererProvider.Context context) {
        super(context, new MosskinWarriorModel(context.bakeLayer(ForestRenderers.WARRIOR)), 0.43F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override
    public MosskinWarriorModel.State createRenderState() {
        return new MosskinWarriorModel.State();
    }

    @Override
    public void extractRenderState(MosskinWarrior mob, MosskinWarriorModel.State state, float partial) {
        super.extractRenderState(mob, state, partial);
        state.entityId = mob.getId();
        state.action = mob.action();
        state.elapsed = mob.elapsed(partial);
        state.defeated = mob.defeated();
    }

    @Override
    public Identifier getTextureLocation(MosskinWarriorModel.State state) {
        return BODY;
    }

    static final class Flying extends EntityRenderer<WarriorSpear, Flying.State> {
        static final class State extends EntityRenderState {
            float yRot;
            float xRot;
        }

        private final ModelPart spear;

        Flying(EntityRendererProvider.Context context) {
            super(context);
            spear = context.bakeLayer(ForestRenderers.WARRIOR).getChild("body").getChild("right_arm").getChild("spear");
            spear.x = spear.y = spear.z = spear.xRot = spear.yRot = spear.zRot = 0;
        }

        @Override
        public State createRenderState() {
            return new State();
        }

        @Override
        public void extractRenderState(WarriorSpear entity, State state, float partial) {
            super.extractRenderState(entity, state, partial);
            state.yRot = Mth.rotLerp(partial, entity.yRotO, entity.getYRot());
            state.xRot = Mth.lerp(partial, entity.xRotO, entity.getXRot());
        }

        @Override
        public void submit(State state, PoseStack pose, SubmitNodeCollector collector, CameraRenderState camera) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(state.yRot));
            pose.mulPose(Axis.XP.rotationDegrees(-90 - state.xRot));
            pose.translate(0, 1.38, 0);
            collector.submitModelPart(spear, pose, RenderTypes.entityCutout(BODY), state.lightCoords,
                    OverlayTexture.NO_OVERLAY, null, false, false, -1, null, state.outlineColor);
            pose.popPose();
            super.submit(state, pose, collector, camera);
        }
    }
}
