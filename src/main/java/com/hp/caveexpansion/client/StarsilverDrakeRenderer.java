package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.DrakeSkill;
import com.hp.caveexpansion.entity.StarsilverDrake;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class StarsilverDrakeRenderer extends MobRenderer<StarsilverDrake, StarsilverDrakeModel.State, StarsilverDrakeModel> {
    private static final Identifier BODY = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/starsilver_drake.png");
    private static final Identifier GLOW = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/starsilver_drake_glowmask.png");

    StarsilverDrakeRenderer(EntityRendererProvider.Context context) {
        super(context, new StarsilverDrakeModel(context.bakeLayer(ForestRenderers.STARSILVER_DRAKE)), 1.4F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override
    public StarsilverDrakeModel.State createRenderState() {
        return new StarsilverDrakeModel.State();
    }

    @Override
    protected AABB getBoundingBoxForCulling(StarsilverDrake drake) {
        return drake.getBoundingBoxForCulling();
    }

    @Override
    public void extractRenderState(StarsilverDrake drake, StarsilverDrakeModel.State state, float partial) {
        super.extractRenderState(drake, state, partial);
        DrakeSkill move = drake.isAlive() && !drake.isNoAi() ? drake.skill() : DrakeSkill.IDLE;
        state.skill = move;
        state.elapsed = drake.elapsed(partial);
        state.dormant = drake.dormant();
        state.waking = drake.waking();
        state.aimOffset = move != DrakeSkill.IDLE
                ? Mth.wrapDegrees(drake.aim() - Mth.rotLerp(partial, drake.yBodyRotO, drake.yBodyRot)) * Mth.DEG_TO_RAD
                : 0.0F;
    }

    @Override
    public Identifier getTextureLocation(StarsilverDrakeModel.State state) {
        return BODY;
    }
}
