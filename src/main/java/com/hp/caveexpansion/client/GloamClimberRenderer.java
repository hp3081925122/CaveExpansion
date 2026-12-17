package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GloamClimber;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class GloamClimberRenderer extends MobRenderer<GloamClimber, GloamClimberModel.State, GloamClimberModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/gloam_climber.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/gloam_climber_glowmask.png");

    GloamClimberRenderer(EntityRendererProvider.Context context) {
        super(context, new GloamClimberModel(context.bakeLayer(ForestRenderers.GLOAM_CLIMBER)), 0.33F);
        addLayer(new CanopyGlowLayer<>(this, GLOW));
    }

    @Override
    public GloamClimberModel.State createRenderState() {
        return new GloamClimberModel.State();
    }

    @Override
    public void extractRenderState(GloamClimber lizard, GloamClimberModel.State state, float partial) {
        super.extractRenderState(lizard, state, partial);
        state.display = lizard.display(partial);
        state.leaping = lizard.leaping(partial);
        state.attackTime = lizard.getAttackAnim(partial);
        state.tiltSign = ((lizard.getId() + (lizard.tickCount - lizard.swingTime)) & 1) == 0 ? 1 : -1;
        state.wall = lizard.wall();
        state.alive = lizard.isAlive();
    }

    @Override
    public Identifier getTextureLocation(GloamClimberModel.State state) {
        return BODY;
    }

    @Override
    protected void scale(GloamClimberModel.State state, PoseStack pose) {
        pose.scale(0.72F, 0.72F, 0.72F);
    }

    @Override
    protected void setupRotations(GloamClimberModel.State state, PoseStack pose, float bodyRot, float scale) {
        boolean clinging = state.wall != Direction.DOWN && state.alive;
        super.setupRotations(state, pose, clinging ? state.wall.toYRot() : bodyRot, scale);
        if (clinging) {
            pose.translate(0, 0.29F, -0.41F);
            pose.mulPose(Axis.XP.rotationDegrees(90));
        }
    }
}
