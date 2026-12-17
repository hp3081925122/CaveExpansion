package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.StarsilverGuard;
import java.util.EnumSet;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import static net.minecraft.util.Mth.DEG_TO_RAD;

final class StarsilverGuardModel extends EntityModel<StarsilverGuardModel.State> {
    static final class State extends LivingEntityRenderState {
        boolean aggressive;
        float strikeTime;
        boolean leftStrike;
    }

    private final ModelPart body, head, leftEar, rightEar, mantle;
    private final ModelPart leftArm, rightArm, leftLeg, rightLeg;

    StarsilverGuardModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        leftArm = body.getChild("left_arm");
        rightArm = body.getChild("right_arm");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        mantle = body.getChild("mantle");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var front = EnumSet.of(Direction.NORTH);
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6, 3.9F, -4, 12, 10, 8)
                .texOffs(0, 18).addBox(-7, -0.48F, -5, 14, 7, 10)
                .texOffs(103, 33).addBox(-3, 0.72F, -6.1F, 6, 6, 2)
                .texOffs(28, 47).addBox(-6.5F, 9.9F, -4.5F, 13, 3, 9), PartPose.offset(0, -1, 0));
        body.addOrReplaceChild("mantle", CubeListBuilder.create()
                .texOffs(48, 18).addBox(-5.5F, 0, 0, 11, 16, 0, front),
                PartPose.offsetAndRotation(0, 1, 5.08F, 10 * DEG_TO_RAD, 0, 0));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(40, 0).addBox(-5, -8.3F, -4.5F, 10, 9, 9)
                .texOffs(40, 35).addBox(-2, -2.7F, -5.8F, 4, 2, 2)
                .texOffs(59, 33).addBox(-6, -9.95F, -5, 12, 4, 10)
                .texOffs(28, 35).addBox(-2, -9.52F, -6.45F, 4, 4, 2), PartPose.offset(0, -0.8F, -0.65F));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                .texOffs(118, 0).addBox(0, -5.6F, 0, 7, 8, 0, front),
                PartPose.offsetAndRotation(4.9F, -4.25F, -1.2F, 0, -18 * DEG_TO_RAD, 9 * DEG_TO_RAD));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(78, 0).addBox(-2, 0, -2.5F, 4, 13, 5)
                .texOffs(59, 18).addBox(-3.5F, -2.6F, -4, 7, 6, 8)
                .texOffs(96, 17).addBox(-3, 6.2F, -3.8F, 6, 9, 7),
                PartPose.offsetAndRotation(9.6F, 1.8F, 0, 0, 0, -3 * DEG_TO_RAD));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(96, 0).addBox(-2.5F, 0, -3, 5, 11, 6)
                .texOffs(0, 35).addBox(-3, 5, -4.13F, 6, 6, 8), PartPose.offset(3.08F, 13, 0));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(118, 8).addBox(-7, -5.6F, 0, 7, 8, 0, front),
                PartPose.offsetAndRotation(-4.9F, -4.25F, -1.2F, 0, 18 * DEG_TO_RAD, -9 * DEG_TO_RAD));
        body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(78, 0).addBox(-2, 0, -2.5F, 4, 13, 5)
                .texOffs(59, 18).addBox(-3.5F, -2.6F, -4, 7, 6, 8)
                .texOffs(96, 17).addBox(-3, 6.2F, -3.8F, 6, 9, 7),
                PartPose.offsetAndRotation(-9.6F, 1.8F, 0, 0, 0, 3 * DEG_TO_RAD));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(96, 0).addBox(-2.5F, 0, -3, 5, 11, 6)
                .texOffs(0, 35).addBox(-3, 5, -4.13F, 6, 6, 8), PartPose.offset(-3.08F, 13, 0));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos;
        float amount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        float phase = stride * 0.62F;
        float walk = Mth.cos(phase) * amount;
        float idle = Mth.sin(age * 0.07F);
        float idleCos = Mth.cos(age * 0.07F);
        float ready = state.aggressive ? 0.35F : 0;

        float strike = state.strikeTime;
        float wind = 0, smash = 0, capeLag = 0;
        if (strike > 0 && strike < StarsilverGuard.STRIKE_TICKS) {
            if (strike < 5.0F) {
                float rev = 1 - strike / 5.0F;
                wind = 1 - rev * rev;
            } else if (strike < 7.0F) {
                float rev = 1 - (strike - 5.0F) / 2.0F;
                float impact = 1 - rev * rev;
                smash = impact * impact * (3 - 2 * impact);
                wind = 1 - smash;
            } else if (strike < 9.0F) {
                smash = 1.0F - 0.05F * ((strike - 7.0F) / 2.0F);
            } else {
                float u = (strike - 9.0F) / 5.0F;
                smash = 0.95F * (1 - u * u * (3 - 2 * u));
                capeLag = Mth.sin(u * Mth.PI) * 0.35F;
            }
        }
        float strikeBlend = Math.min(1, wind + smash);
        float free = 1.0F - strikeBlend;
        float gait = Math.min(1.0F, amount * 1.65F) * free;
        float walkSin = Mth.sin(phase) * gait;
        float walkCos = Mth.cos(phase) * gait;
        float patrolSink = (walkCos * walkCos - 0.30F * gait) * 0.95F;
        float patrolPitchDeg = 2.2F * gait + 1.4F * walkCos * walkCos;
        float patrolRollDeg = 1.6F * walkSin;
        float patrolYaw = 0.085F * walk * free;

        int hand = state.leftStrike ? -1 : 1;
        // 巡逻时沉腰压肩并围绕髋线补偿横向与前后位移，出拳时收回蓄力肩并向前压肩。
        float turn = hand * (17.0F * wind - 21.0F * smash) * DEG_TO_RAD;

        body.x += 0.34F * walkSin;
        body.y += -0.22F * idle * (1.0F - gait) * free + patrolSink + 1.0F * wind + 2.1F * smash;
        body.z += -0.55F * gait + 1.1F * wind - 2.4F * smash;
        body.xRot += (1.2F * idle * (1.0F - gait) * free + patrolPitchDeg - 11.0F * wind + 24.0F * smash) * DEG_TO_RAD;
        body.yRot += patrolYaw + turn;
        body.zRot += (patrolRollDeg + hand * (4.0F * wind - 5.0F * smash)) * DEG_TO_RAD;

        head.yRot += Mth.clamp(yaw, -45, 45) * DEG_TO_RAD - 0.76F * patrolYaw - 0.78F * turn;
        head.xRot += Mth.clamp(pitch, -22, 19) * DEG_TO_RAD
                + (-0.9F * idle * (1.0F - gait) * free - 0.65F * patrolPitchDeg + 10.0F * wind - 14.0F * smash) * DEG_TO_RAD;
        head.zRot += -0.75F * patrolRollDeg * DEG_TO_RAD;

        float earSpread = idle * 0.028F + 1.8F * Math.abs(walkSin) * DEG_TO_RAD + ready * 0.45F + (16.0F * wind + 24.0F * smash) * DEG_TO_RAD;
        leftEar.xRot += 2.2F * walkCos * DEG_TO_RAD;
        rightEar.xRot -= 2.2F * walkCos * DEG_TO_RAD;
        leftEar.zRot += earSpread;
        rightEar.zRot -= earSpread;
        leftEar.yRot -= 14.0F * smash * DEG_TO_RAD;
        rightEar.yRot += 14.0F * smash * DEG_TO_RAD;

        // 巡逻与战斗抬臂时均外移肩位，让大拳套绕开宽阔胸甲边缘。
        float armClearance = Math.max(ready > 0 ? 0.45F : 0.35F * gait, 0.45F * strikeBlend);
        leftArm.x += armClearance;
        rightArm.x -= armClearance;
        leftArm.xRot += (0.58F * walk - 0.08F - ready + idle * 0.026F) * free;
        rightArm.xRot += (-0.58F * walk - 0.08F - ready - idle * 0.026F) * free;
        leftArm.zRot += (-1.5F * (1.0F - gait) - 1.2F * idle * (1.0F - gait) - 2.0F * gait - 1.5F * Math.max(0.0F, walkCos)) * free * DEG_TO_RAD;
        rightArm.zRot += (1.5F * (1.0F - gait) + 1.2F * idle * (1.0F - gait) + 2.0F * gait + 1.5F * Math.max(0.0F, -walkCos)) * free * DEG_TO_RAD;

        ModelPart strikeArm = hand > 0 ? rightArm : leftArm;
        ModelPart offArm = hand > 0 ? leftArm : rightArm;
        strikeArm.z += -1.6F * wind - 2.0F * smash;
        strikeArm.xRot += (-127.0F * wind - 88.0F * smash) * DEG_TO_RAD;
        strikeArm.yRot += hand * (4.0F * wind - 11.0F * smash) * DEG_TO_RAD;
        strikeArm.zRot += hand * (-6.0F * wind + 7.0F * smash) * DEG_TO_RAD;

        // 副手随转身收在肋侧，抵消部分前倾，避免直臂从胸前甩到背后。
        offArm.xRot += (-39.0F * wind - 54.0F * smash) * DEG_TO_RAD;
        offArm.yRot += hand * (7.0F * wind + 5.0F * smash) * DEG_TO_RAD;
        offArm.zRot += hand * (-8.0F * wind - 7.0F * smash) * DEG_TO_RAD;

        float leftAir = Math.max(0.0F, -walkSin);
        float rightAir = Math.max(0.0F, walkSin);
        leftLeg.y += patrolSink - 1.25F * leftAir * leftAir * (3.0F - 2.0F * leftAir);
        rightLeg.y += patrolSink - 1.25F * rightAir * rightAir * (3.0F - 2.0F * rightAir);
        leftLeg.z += -0.35F * leftAir;
        rightLeg.z += -0.35F * rightAir;
        leftLeg.xRot += -0.85F * walk * free;
        rightLeg.xRot += 0.85F * walk * free;
        ModelPart leadLeg = hand > 0 ? leftLeg : rightLeg;
        ModelPart trailLeg = hand > 0 ? rightLeg : leftLeg;
        float hipDrop = 0.65F * wind + 1.15F * smash;
        leadLeg.y += hipDrop;
        trailLeg.y += hipDrop;
        leadLeg.z += -0.4F * wind - 2.6F * smash;
        leadLeg.xRot += (-10.0F * wind - 22.0F * smash) * DEG_TO_RAD;
        trailLeg.z += 1.6F * wind + 0.4F * smash;
        trailLeg.xRot += (18.0F * wind + 26.0F * smash) * DEG_TO_RAD;

        mantle.xRot += (3.5F * idle + 1.8F * idleCos) * (1.0F - gait) * free * DEG_TO_RAD
                + (0.28F * amount + 0.12F * Math.abs(walkSin)) * (1 - 0.5F * strikeBlend)
                + (-4.0F * wind + 46.0F * smash + 22.0F * capeLag) * DEG_TO_RAD;
        mantle.yRot += -2.5F * walkCos * DEG_TO_RAD;
        mantle.zRot += -1.8F * walkSin * DEG_TO_RAD;
    }
}
