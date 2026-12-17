package com.hp.caveexpansion.client;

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

final class GloamClimberModel extends EntityModel<GloamClimberModel.State> {
    static final class State extends LivingEntityRenderState {
        float display;
        float leaping;
        float attackTime;
        float tiltSign = 1.0F;
        Direction wall = Direction.DOWN;
        boolean alive = true;
    }

    private static final float RAD = Mth.DEG_TO_RAD;
    private static final float ARM_REST_YAW = -10, LEG_REST_YAW = 12;
    private static final float HIND_PAD_YAW = 130;
    private final ModelPart saddle, skull, dewlap, rump, coil, tip;
    private final ModelPart[] fans = new ModelPart[2], arms = new ModelPart[2], legs = new ModelPart[2];
    private final ModelPart[] wrists = new ModelPart[2], ankles = new ModelPart[2];
    private final ModelPart[] heels = new ModelPart[2], hindPads = new ModelPart[2];

    GloamClimberModel(ModelPart root) {
        super(root);
        saddle = root.getChild("saddle");
        skull = saddle.getChild("skull");
        dewlap = skull.getChild("dewlap");
        rump = saddle.getChild("rump");
        coil = rump.getChild("coil");
        tip = coil.getChild("tip");
        for (int i = 0; i < 2; i++) {
            String suffix = i == 0 ? "_l" : "_r";
            fans[i] = skull.getChild("fan" + suffix);
            arms[i] = saddle.getChild("elbow" + suffix);
            wrists[i] = arms[i].getChild("hand" + suffix);
            legs[i] = saddle.getChild("thigh" + suffix);
            ankles[i] = legs[i].getChild("foot" + suffix);
            heels[i] = ankles[i].getChild("heel" + suffix);
            hindPads[i] = heels[i].getChild("foot" + suffix + "_pad");
        }
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var ridge = EnumSet.of(Direction.WEST);
        var pads = EnumSet.of(Direction.DOWN);
        var back = mesh.getRoot().addOrReplaceChild("saddle", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -3, -5, 8, 6, 11)
                .texOffs(0, 39).addBox(0, -6.5F, -5, 0, 4, 13, ridge), PartPose.offset(0, 19, 0));
        var skull = back.addOrReplaceChild("skull", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-4.5F, -2.5F, -5.5F, 9, 5, 6)
                .texOffs(40, 8).addBox(-3.5F, -1, -9, 7, 3, 4)
                .texOffs(40, 50).addBox(3.25F, -3.3F, -5.3F, 2, 3, 3)
                .texOffs(40, 50).addBox(-5.25F, -3.3F, -5.3F, 2, 3, 3), PartPose.offset(0, -0.5F, -4.5F));
        skull.addOrReplaceChild("dewlap", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-2.5F, 0, -2, 5, 3, 4), PartPose.offset(0, 1.2F, -3));
        var rump = back.addOrReplaceChild("rump", CubeListBuilder.create()
                .texOffs(32, 16).addBox(-2.5F, -2.5F, -0.25F, 5, 5, 8)
                .texOffs(16, 45).addBox(0, -4, 0.45F, 0, 2, 7, ridge),
                PartPose.offsetAndRotation(0, 0, 5.75F, -5 * RAD, 0, 0));
        var coil = rump.addOrReplaceChild("coil", CubeListBuilder.create().texOffs(0, 30)
                .addBox(-1.5F, -1.5F, -0.5F, 3, 3, 7),
                PartPose.offsetAndRotation(0, 0, 7.25F, -3 * RAD, 12 * RAD, 0));
        coil.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(22, 30)
                .addBox(-1, -1, -0.5F, 2, 2, 6),
                PartPose.offsetAndRotation(0, 0, 6, 14 * RAD, 21 * RAD, 0));
        for (int side : new int[]{1, -1}) {
            String suffix = side > 0 ? "_l" : "_r";
            skull.addOrReplaceChild("fan" + suffix, CubeListBuilder.create().texOffs(side > 0 ? 42 : 50, 40)
                    .addBox(side > 0 ? 0 : -6, -3.5F, 0, 6, 7, 0, EnumSet.of(Direction.NORTH)),
                    PartPose.offsetAndRotation(side * 4, -0.5F, -0.8F, 0, -56 * side * RAD, -17 * side * RAD));
            var arm = back.addOrReplaceChild("elbow" + suffix, CubeListBuilder.create()
                    .texOffs(40, 30).addBox(side > 0 ? 0 : -5, -1, -1.5F, 5, 2, 3),
                    PartPose.offsetAndRotation(side * 3, 1, -3, 0, ARM_REST_YAW * side * RAD, 12 * side * RAD));
            var wrist = arm.addOrReplaceChild("hand" + suffix, CubeListBuilder.create()
                    .texOffs(56, 30).addBox(-1, 0.35F, -1, 2, 3, 2),
                    PartPose.offsetAndRotation(side * 4.6F, 0, 0, -32 * RAD, 0, -23 * side * RAD));
            wrist.addOrReplaceChild("hand" + suffix + "_pad", CubeListBuilder.create()
                    .texOffs(26, side > 0 ? 40 : 47).addBox(-3, 0, -5, 6, 0, 6, pads),
                    PartPose.offsetAndRotation(0, 3.48F, 0, 32 * RAD, 0, 11 * side * RAD));
            var leg = back.addOrReplaceChild("thigh" + suffix, CubeListBuilder.create()
                    .texOffs(0, 41).addBox(side > 0 ? 0 : -6, -1.5F, -1.5F, 6, 3, 3),
                    PartPose.offsetAndRotation(side * 3, 0.5F, 4.5F, 0, LEG_REST_YAW * side * RAD, 12 * side * RAD));
            var ankle = leg.addOrReplaceChild("foot" + suffix, CubeListBuilder.create()
                    .texOffs(20, 41).addBox(-1, 0, -1.5F, 2, 4, 3),
                    PartPose.offsetAndRotation(side * 5.5F, 0, 0, 31 * RAD, 0, -24 * side * RAD));
            // 先把脚掌放平，再绕脚跟转向前外侧，保留趾尖贴图与脚踝的接点。
            var heel = ankle.addOrReplaceChild("heel" + suffix, CubeListBuilder.create(),
                    PartPose.offsetAndRotation(0, 3.9F, 0, -31 * RAD, 0, 12 * side * RAD));
            heel.addOrReplaceChild("foot" + suffix + "_pad", CubeListBuilder.create()
                    .texOffs(46, side > 0 ? 50 : 57).addBox(-3, 0, -1, 6, 0, 6, pads),
                    PartPose.rotation(0, HIND_PAD_YAW * side * RAD, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static float ease(float t) {
        float u = Mth.clamp(t, 0, 1);
        return u * u * (3 - 2 * u);
    }

    private static float quadOut(float t) {
        float r = 1 - Mth.clamp(t, 0, 1);
        return 1 - r * r;
    }

    private static float snapOut(float t) {
        float r = 1 - Mth.clamp(t, 0, 1);
        return 1 - r * r * r;
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos;
        float amount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        float attackTime = state.attackTime;
        float flare = state.display;
        float leap = state.leaping;
        float walk = amount * (1 - leap) * (1 - flare);
        float beat = stride * 1.18F;
        float bend = Mth.sin(beat) * walk;
        float breath = Mth.sin(age * 0.18F);

        // 近战与扑击触敌共用非线性撕咬抓挠包络：短促侧头收身 -> 爆发前窜撕咬与双爪内扒 -> 平顺回位。
        float biteCoil = 0, biteSnap = 0;
        if (attackTime > 0) {
            if (attackTime < 0.25F) {
                biteCoil = quadOut(attackTime / 0.25F);
            } else if (attackTime < 0.52F) {
                biteSnap = snapOut((attackTime - 0.25F) / 0.27F);
                biteCoil = 1 - biteSnap;
            } else {
                biteSnap = 1 - ease((attackTime - 0.52F) / 0.48F);
            }
        }
        float tiltSign = state.tiltSign;
        float fanOpen = Math.max(flare, 0.78F * biteCoil + 0.96F * biteSnap);
        float threatFlutter = Mth.sin(age * 1.45F) * (5.5F * flare + 4.0F * biteSnap);

        saddle.y = 19 + 0.95F * flare - 0.5F * leap - 0.48F * Math.abs(bend) - 0.35F * biteCoil + 0.3F * biteSnap;
        saddle.z = 1.85F * flare - 1.65F * leap + 1.15F * biteCoil - 2.55F * biteSnap;
        saddle.xRot = -0.14F * flare - 0.22F * leap - 0.14F * biteCoil + 0.19F * biteSnap;
        saddle.yRot = bend * 0.105F + tiltSign * (-0.09F * biteCoil + 0.13F * biteSnap);
        saddle.zRot = tiltSign * (-0.06F * biteCoil + 0.08F * biteSnap);

        skull.z = -4.5F + 0.55F * biteCoil - 1.25F * biteSnap;
        skull.yRot = Mth.clamp(yaw, -38, 38) * RAD - saddle.yRot + tiltSign * (9 * biteCoil - 13 * biteSnap) * RAD;
        skull.xRot = (state.wall == Direction.DOWN ? Mth.clamp(pitch, -22, 17) * RAD - 0.34F * flare
                : -0.32F - 0.38F * flare) - 0.25F * biteCoil + 0.36F * biteSnap;
        skull.zRot = tiltSign * (-13 * biteCoil + 20 * biteSnap) * RAD;

        dewlap.yScale = 0.84F + 0.075F * breath + 0.62F * fanOpen + 0.015F * threatFlutter;
        dewlap.xScale = 1 + 0.35F * fanOpen;

        rump.yRot = -0.32F * bend + 0.05F * breath + tiltSign * (0.18F * biteCoil - 0.28F * biteSnap);
        coil.yRot = 0.21F * (1 - leap) + 0.32F * walk * Mth.sin(beat - 1.6F) + 0.14F * Mth.sin(age * 0.12F)
                + 0.26F * flare + tiltSign * (0.22F * biteCoil - 0.34F * biteSnap);
        tip.yRot = 0.37F * (1 - leap) + 0.25F * Mth.sin(age * 0.12F - 0.8F) + 0.3F * walk * Mth.sin(beat - 2.6F)
                + 0.32F * flare + tiltSign * (0.24F * biteCoil - 0.38F * biteSnap);
        tip.xRot = 0.24F - 0.55F * flare - 0.24F * leap + 0.22F * biteSnap;

        float armYaw = Mth.lerp(leap, ARM_REST_YAW - 12 * flare, 42) + 40 * biteCoil + 16 * biteSnap;
        float legYaw = Mth.lerp(leap, LEG_REST_YAW + 18 * flare, -44) + 14 * biteCoil - 24 * biteSnap;
        // 蹲伏时向外让开前爪，扑跃与撕咬前蹬时补偿大腿后摆。
        float padYaw = Mth.lerp(leap, HIND_PAD_YAW - 48 * flare, HIND_PAD_YAW + 38) + 20 * biteSnap;
        for (int i = 0; i < 2; i++) {
            int sign = i == 0 ? 1 : -1;
            float lift = Mth.cos(beat) * walk * sign;
            fans[i].yRot = sign * (-71 + 65 * fanOpen + threatFlutter) * RAD;
            fans[i].zRot = sign * (-17 + 11 * fanOpen) * RAD;
            // 满步幅时向外伸展 32 度、向内只收 8 度，给同侧的肘和膝留出间隙。
            float swing = 20 * bend + 12 * walk * sign;
            arms[i].yRot = (sign * armYaw + swing) * RAD;
            legs[i].yRot = (sign * legYaw - swing) * RAD;
            arms[i].zRot = sign * (0.21F - Math.max(0, lift) * 0.29F - 0.15F * flare - 0.34F * leap
                    - 0.42F * biteCoil + 0.24F * biteSnap);
            legs[i].zRot = sign * (0.21F + Math.min(0, lift) * 0.26F - 0.14F * flare - 0.12F * biteSnap);
            wrists[i].xRot = -0.56F - 0.65F * leap + 0.22F * biteCoil - 0.54F * biteSnap;
            ankles[i].xRot = 0.54F + 0.56F * leap - 0.52F * flare + 0.38F * biteSnap;
            heels[i].xRot = -ankles[i].xRot;
            hindPads[i].yRot = sign * padYaw * RAD;
        }
    }
}
