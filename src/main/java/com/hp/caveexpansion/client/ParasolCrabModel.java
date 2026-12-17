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

import static net.minecraft.util.Mth.DEG_TO_RAD;

final class ParasolCrabModel extends EntityModel<ParasolCrabModel.State> {
    static final class State extends LivingEntityRenderState {
        int entityId;
        boolean ripe;
        float concealment;
        float snapTime;
    }

    private static final String[] PAIRS = {"a", "b", "c", "d"};
    private static final float[] HIP = {-2.45F, -0.8F, 0.95F, 2.7F};
    private static final float[] FAN = {15, 3, -14, -32};
    private final ModelPart umbrella, stem, crab, leftEye, rightEye, leftPincer, rightPincer;
    private final ModelPart[] left = new ModelPart[4], right = new ModelPart[4];

    ParasolCrabModel(ModelPart root) {
        super(root);
        umbrella = root.getChild("umbrella");
        stem = root.getChild("stem");
        crab = root.getChild("scuttle");
        leftEye = crab.getChild("left_eye");
        rightEye = crab.getChild("right_eye");
        leftPincer = crab.getChild("left_pincer");
        rightPincer = crab.getChild("right_pincer");
        for (int i = 0; i < PAIRS.length; i++) {
            left[i] = crab.getChild("left_" + PAIRS[i]);
            right[i] = crab.getChild("right_" + PAIRS[i]);
        }
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var mask = EnumSet.of(Direction.NORTH);
        var root = mesh.getRoot();
        var umbrella = root.addOrReplaceChild("umbrella", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8, -4.5F, -6.65F, 16, 4, 14)
                .texOffs(0, 19).addBox(-6.5F, -0.85F, -4.75F, 13, 2, 11), PartPose.offset(0, 14.5F, 1));
        umbrella.addOrReplaceChild("button", CubeListBuilder.create()
                .texOffs(21, 33).addBox(-1, -2, -1, 2, 2, 2)
                .texOffs(21, 38).addBox(-2, -3.6F, -2, 4, 2, 4),
                PartPose.offsetAndRotation(-3.5F, -3.9F, 2, -10 * DEG_TO_RAD, 0, -14 * DEG_TO_RAD));
        root.addOrReplaceChild("stem", CubeListBuilder.create().texOffs(0, 33)
                .addBox(-2.5F, -3.2F, -2.5F, 5, 9, 5), PartPose.offset(0, 15, 0.75F));
        var crab = root.addOrReplaceChild("scuttle", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-5, -2.5F, -4, 10, 5, 8)
                .texOffs(54, 26).addBox(-3, -0.25F, -4.2F, 6, 3, 0, mask), PartPose.offset(0, 19.3F, -0.7F));
        for (int side : new int[]{1, -1}) {
            String name = side == 1 ? "left_" : "right_";
            crab.addOrReplaceChild(name + "eye", CubeListBuilder.create().texOffs(49, 19)
                    .addBox(-1, -2.85F, -1, 2, 3, 2), PartPose.offsetAndRotation(3 * side, -1.6F,
                    -4.2F, 3 * DEG_TO_RAD, 0, -6 * side * DEG_TO_RAD));
            crab.addOrReplaceChild(name + "pincer", CubeListBuilder.create()
                    .texOffs(38, 33).addBox(side == 1 ? -0.3F : -3.7F, -1.35F, -4, 4, 4, 4)
                    .texOffs(side == 1 ? 38 : 45, 43)
                    .addBox(side == 1 ? -3.95F : -1.05F, -2.1F, -3.48F, 5, 5, 0, mask),
                    PartPose.offset(4.1F * side, 0.3F, -3.3F));
            for (int i = 0; i < PAIRS.length; i++) {
                crab.addOrReplaceChild(name + PAIRS[i], CubeListBuilder.create()
                        .texOffs(38, 50).addBox(side == 1 ? 0 : -5, -1, -0.5F, 5, 2, 1)
                        .texOffs(side == 1 ? 52 : 57, 49)
                        .addBox(side == 1 ? 3.9F : -7.9F, -1, 0, 4, 6, 0, mask),
                        PartPose.offset(4 * side, 0.3F, HIP[i] + 0.7F));
            }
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
        umbrella.getChild("button").visible = state.ripe;
        float folded = state.concealment;
        float active = 1 - folded;
        float time = age + state.entityId * 2.15F;
        float walk = Mth.clamp(amount * 1.85F, 0, 1) * active;
        float scuttle = stride * 1.26F;
        float sway = Mth.sin(time * 0.131F);

        // 4.4 刻宽幅张螯蓄势 -> 1.6 刻全身前冲交叉剪螯 -> 2.2 刻咬合顿帧 -> 4.8 刻平顺回位。
        float attack = state.snapTime;
        float windup = 0, snap = 0;
        if (attack > 0) {
            if (attack < 4.4F) {
                windup = quadOut(attack / 4.4F);
            } else if (attack < 6.0F) {
                snap = snapOut((attack - 4.4F) / 1.6F);
                windup = 1 - snap;
            } else if (attack < 8.2F) {
                snap = 1.0F - 0.06F * ((attack - 6.0F) / 2.2F);
            } else {
                snap = 0.94F * (1 - ease((attack - 8.2F) / 4.8F));
            }
        }

        // 伪装时将蟹身完整收入菌柄，基础层与发光层共用同一可见性；疾行时蟹身、菌柄与伞盖构成带相位滞后的三层弹性叠摇。
        float tuck = Math.min(1, 1.2F * folded);
        float w = walk * (1.0F - Mth.clamp(windup + snap, 0.0F, 1.0F));
        float stepBob = Mth.sin(scuttle * 2.0F) * w;
        float bodyRoll = Mth.cos(scuttle) * w;
        float stemBob = Mth.sin(scuttle * 2.0F - 0.35F) * w;
        float stemRoll = Mth.cos(scuttle - 0.35F) * w;
        float capBob = Mth.sin(scuttle * 2.0F - 0.75F) * w;
        float capRoll = Mth.cos(scuttle - 0.75F) * w;

        float bodyZ = 1.25F * windup - 2.65F * snap;
        crab.visible = tuck < 0.999F;
        crab.xScale = 1 - 0.85F * tuck;
        crab.yScale = 1 - 0.63F * tuck;
        crab.zScale = 1 - 0.82F * tuck;
        crab.y = 19.3F + 0.28F * stepBob - 0.45F * windup + 0.35F * snap;
        crab.z = -0.7F + 1.45F * tuck + bodyZ;
        crab.xRot = (1.5F * stepBob - 8 * windup + 10 * snap) * DEG_TO_RAD;
        crab.yRot = 2.6F * bodyRoll * DEG_TO_RAD;
        crab.zRot = 2.4F * bodyRoll * DEG_TO_RAD;

        stem.y = 15 + 3.2F * Math.min(1, 1.5F * folded) + 0.32F * stemBob - 0.35F * windup + 0.25F * snap;
        stem.z = 0.75F + bodyZ;
        stem.xRot = (2.0F * stemBob - 6 * windup + 8 * snap) * DEG_TO_RAD;
        stem.yRot = 1.5F * stemRoll * DEG_TO_RAD;
        stem.zRot = 3.4F * stemRoll * DEG_TO_RAD;

        umbrella.y = 14.5F + 1.1F * folded * folded - active * (0.08F + sway * 0.08F) + 0.36F * capBob - 0.35F * windup + 0.25F * snap;
        umbrella.z = 1.0F + bodyZ - 0.35F * snap;
        umbrella.zRot = (1 + active * (3 + 1.5F * sway) + 5.2F * capRoll - 6 * windup + 3 * snap) * DEG_TO_RAD;
        umbrella.xRot = (active * sway + 2.8F * capBob - 12 * windup + 15 * snap) * DEG_TO_RAD;
        leftEye.xRot = (4 + 6 * sway - 8 * windup + 10 * snap) * DEG_TO_RAD;
        rightEye.xRot = (4 + 5 * Mth.sin(time * 0.131F - 1.4F) - 8 * windup + 10 * snap) * DEG_TO_RAD;
        leftEye.yRot = rightEye.yRot = Mth.clamp(yaw, -28, 28) * DEG_TO_RAD;

        // 双螯蓄力大张，合击时上下错位交叉剪合，避免零厚度螯面共面闪烁。
        leftPincer.yRot = (-13 + 4.0F * bodyRoll - 36 * windup + 36 * snap + 10 * folded) * DEG_TO_RAD;
        rightPincer.yRot = -(-13 - 4.0F * bodyRoll - 36 * windup + 32 * snap + 10 * folded) * DEG_TO_RAD;
        leftPincer.zRot = (-4 - 16 * windup + 8 * snap) * DEG_TO_RAD;
        rightPincer.zRot = -(-4 - 16 * windup + 5 * snap) * DEG_TO_RAD;
        float lift = -5 - 26 * windup + 4 * snap - 17 * folded;
        float drift = 4 * sway + 8.5F * w * Mth.sin(scuttle);
        leftPincer.xRot = (lift - drift - 3 * snap) * DEG_TO_RAD;
        rightPincer.xRot = (lift + drift + 3 * snap) * DEG_TO_RAD;
        leftPincer.z = rightPincer.z = -3.3F + 0.55F * windup - 2.35F * snap;
        leftPincer.y = 0.3F - 0.45F * windup - 0.32F * snap;
        rightPincer.y = 0.3F - 0.45F * windup + 0.22F * snap;

        // 左右两侧各四足统一按前向行波与径向抬升推进，彻底修复左侧倒退右侧前进的原地打转问题。
        for (int i = 0; i < PAIRS.length; i++) {
            float braceYaw = (i < 2 ? 12 : 6) * windup - (i < 2 ? 16 : 12) * snap;
            float braceLift = (i == 0 ? 18 : i == 1 ? 10 : 3) * windup;
            for (int side : new int[]{1, -1}) {
                float phi = scuttle - i * 1.55F + (side > 0 ? 0.0F : Mth.PI);
                float quick = phi - 0.25F * Mth.cos(phi);
                float fwd = -Mth.cos(quick) * w;
                float air = Math.max(0.0F, Mth.sin(quick));
                float legLift = air * air * (3.0F - 2.0F * air) * w;

                float yawRad = side * (FAN[i] + 10.5F * fwd + braceYaw) * DEG_TO_RAD;
                float elevRad = -side * (5.0F + 15.0F * legLift + braceLift - 4.0F * snap) * DEG_TO_RAD;
                float sy = Mth.sin(yawRad), cy = Mth.cos(yawRad);
                float sz = Mth.sin(elevRad), cz = Mth.cos(elevRad);
                ModelPart leg = side > 0 ? left[i] : right[i];
                leg.xRot = (float) Math.atan2(sy * sz, cy);
                leg.yRot = (float) Math.asin(Mth.clamp(sy * cz, -1.0F, 1.0F));
                leg.zRot = (float) Math.atan2(sz, cy * cz);
            }
        }
    }
}
