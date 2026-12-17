package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.WaystationKeeper;
import java.util.EnumSet;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

final class WaystationKeeperModel extends HumanoidModel<WaystationKeeper> {
    private final ModelPart feelers, leftWing, rightWing, coat, lamp;

    WaystationKeeperModel(ModelPart root) {
        super(root);
        feelers = head.getChild("feelers");
        leftWing = body.getChild("left_wing");
        rightWing = body.getChild("right_wing");
        coat = body.getChild("coat");
        lamp = body.getChild("lamp");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -8, -4, 10, 8, 8)
                .texOffs(52, 0).addBox(-2, -8.75F, -5, 4, 3, 1)
                .texOffs(36, 7).addBox(-8, -6, -1, 16, 7, 0, EnumSet.of(Direction.NORTH)), PartPose.ZERO);
        head.addOrReplaceChild("feelers", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-8, -7, 0, 16, 7, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0, -7, -1.5F, 0.21F, 0, 0));
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 26).addBox(-4, 0, -2, 8, 12, 4)
                .texOffs(0, 16).addBox(-5, -0.25F, -3.5F, 10, 3, 7)
                .texOffs(36, 14).addBox(-5, 1, -3.55F, 10, 10, 0, EnumSet.of(Direction.NORTH))
                .texOffs(32, 42).addBox(1.6F, 8, -4, 3, 3, 2), PartPose.ZERO);
        body.addOrReplaceChild("lamp", CubeListBuilder.create()
                .texOffs(52, 5).addBox(-1.5F, 0, -1, 3, 4, 2), PartPose.offset(-3, 8.5F, -3.2F));
        body.addOrReplaceChild("coat", CubeListBuilder.create()
                .texOffs(46, 14).addBox(-4, 0, 0, 8, 10, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0, 10.5F, -2.1F, -0.12F, 0, 0));
        // 翅披用两张裁切过的单面薄片，转身也能看见背部的灯纹。
        body.addOrReplaceChild("left_wing", CubeListBuilder.create()
                .texOffs(42, 42).addBox(0, 0, 0, 10, 21, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0, 1, 3, 0.14F, -0.18F, -0.04F));
        body.addOrReplaceChild("right_wing", CubeListBuilder.create()
                .texOffs(53, 42).addBox(-10, 0, 0, 10, 21, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0, 1, 3, 0.14F, 0.18F, 0.04F));
        root.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(24, 26).addBox(-3, -2, -2, 4, 12, 4), PartPose.offset(-5, 2, 0));
        root.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(40, 26).addBox(-1, -2, -2, 4, 12, 4), PartPose.offset(5, 2, 0));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(0, 42).addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(-2, 12, 0));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(16, 42).addBox(-2, 0, -2, 4, 12, 4), PartPose.offset(2, 12, 0));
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
    public void prepareMobModel(WaystationKeeper keeper, float stride, float amount, float partialTick) {
        boolean right = keeper.getMainArm() == HumanoidArm.RIGHT;
        rightArmPose = right ? ArmPose.ITEM : ArmPose.EMPTY;
        leftArmPose = right ? ArmPose.EMPTY : ArmPose.ITEM;
        super.prepareMobModel(keeper, stride, amount, partialTick);
    }

    @Override
    public void setupAnim(WaystationKeeper keeper, float stride, float amount, float age, float yaw, float pitch) {
        // 屏蔽原版人形近战挥拳对拉弓撒放动作的干扰，保留纯净行走待机基底后再叠加老练射手侧身引弓与撒放回弹。
        float shot = this.attackTime;
        this.attackTime = 0;
        super.setupAnim(keeper, stride, amount, age, yaw, pitch);
        this.attackTime = shot;

        float partial = age - keeper.tickCount;
        float breath = Mth.sin(age * 0.085F);
        float use = keeper.isUsingItem() ? keeper.getTicksUsingItem() + partial : 0;
        float lift = quadOut(Mth.clamp(use / 5.0F, 0, 1));
        float draw = ease(Mth.clamp((use - 2.0F) / 18.0F, 0, 1));
        float postHold = 0, releaseKick = 0;
        if (use <= 0 && shot > 0) {
            postHold = 1.0F - ease(Mth.clamp((shot - 0.20F) / 0.80F, 0, 1));
            releaseKick = shot < 0.26F
                    ? snapOut(shot / 0.26F)
                    : 1.0F - ease((shot - 0.26F) / 0.74F);
        }
        float activeLift = Math.max(lift, postHold);
        float stance = Math.max(draw, postHold);

        boolean right = keeper.getMainArm() == HumanoidArm.RIGHT;
        var hold = right ? rightArm : leftArm;
        var pull = right ? leftArm : rightArm;
        float side = right ? 1 : -1;

        float phase = stride * 0.6662F;
        float freeWalk = 1.0F - 0.60F * stance;
        float freeTorso = 1.0F - stance;
        float gait = Math.min(1.0F, amount * 1.75F) * freeWalk;
        float walkCos = Mth.cos(phase) * gait;
        float walkSin = Mth.sin(phase) * gait;
        float walkRaw = Mth.cos(phase) * amount;
        float stepSink = (walkCos * walkCos - 0.30F * gait) * 0.65F;
        float walkPitch = (0.04F * gait + 0.025F * walkCos * walkCos) * freeTorso;
        float walkRoll = 0.028F * walkSin * freeTorso;
        float walkYaw = 0.075F * walkRaw * freeTorso;
        float stepNod = Mth.sin(phase * 2.0F - 0.5F) * gait;

        body.yRot = -side * 0.36F * stance + side * 0.08F * releaseKick + walkYaw;
        body.xRot = 0.05F * stance - 0.07F * releaseKick + walkPitch;
        body.zRot = walkRoll;
        body.x = 12.0F * walkRoll;
        body.y = stepSink;
        body.z = -12.0F * walkPitch;

        head.x = body.x;
        head.y = stepSink;
        head.z = body.z;
        head.yRot -= 0.60F * walkYaw;
        head.zRot = -0.70F * walkRoll;

        float cosBody = Mth.cos(body.yRot);
        float sinBody = Mth.sin(body.yRot);
        rightArm.x = body.x - 5.0F * cosBody;
        rightArm.y = 2.0F + stepSink + 5.0F * walkRoll;
        rightArm.z = body.z + 2.0F * walkPitch + 5.0F * sinBody;
        leftArm.x = body.x + 5.0F * cosBody;
        leftArm.y = 2.0F + stepSink - 5.0F * walkRoll;
        leftArm.z = body.z + 2.0F * walkPitch - 5.0F * sinBody;

        float leftAir = Math.max(0.0F, -walkSin);
        float rightAir = Math.max(0.0F, walkSin);
        leftLeg.y = 12.0F + stepSink - 0.95F * leftAir * leftAir * (3.0F - 2.0F * leftAir);
        rightLeg.y = 12.0F + stepSink - 0.95F * rightAir * rightAir * (3.0F - 2.0F * rightAir);

        if (activeLift > 0) {
            float reach = head.xRot - Mth.HALF_PI;
            hold.xRot = Mth.lerp(activeLift, hold.xRot, reach - 0.06F - 0.05F * draw - 0.22F * releaseKick);
            hold.yRot = Mth.lerp(activeLift, hold.yRot, head.yRot - side * (0.14F - 0.05F * draw + 0.10F * releaseKick));
            hold.zRot = Mth.lerp(activeLift, hold.zRot, side * (0.04F + 0.08F * releaseKick));

            pull.xRot = Mth.lerp(activeLift, pull.xRot, reach - 0.13F * draw - 0.18F * releaseKick);
            pull.yRot = Mth.lerp(activeLift, pull.yRot, head.yRot + side * (0.88F - 0.48F * draw - 0.36F * releaseKick));
            pull.zRot = Mth.lerp(activeLift, pull.zRot, -side * (0.14F + 0.10F * draw + 0.18F * releaseKick));

            leftLeg.z = -side * 0.85F * stance;
            rightLeg.z = side * 0.85F * stance;
            leftLeg.zRot = -0.05F * stance;
            rightLeg.zRot = 0.05F * stance;
        } else {
            leftLeg.z = 0;
            rightLeg.z = 0;
            leftLeg.zRot = 0;
            rightLeg.zRot = 0;
        }

        head.xRot -= 0.60F * walkPitch + 0.05F * releaseKick;
        feelers.xRot = 0.21F + breath * 0.07F + 0.09F * stepNod - 0.26F * stance + 0.22F * releaseKick;
        leftWing.zRot = -0.04F - 0.06F * Math.abs(walkSin) - 0.26F * stance - 0.22F * releaseKick - 0.035F * breath;
        rightWing.zRot = -leftWing.zRot;
        leftWing.xRot = rightWing.xRot = 0.14F + amount * 0.3F + 0.08F * stepNod + 0.02F * breath + 0.08F * stance + 0.18F * releaseKick;
        lamp.zRot = -0.22F * walkSin + 0.045F * breath + side * 0.10F * releaseKick;
        lamp.xRot = -0.14F * gait - 0.16F * stepNod - 0.15F * releaseKick;
        coat.xRot = -0.12F - Math.abs(rightLeg.xRot) * 0.95F - 0.08F * stance - 0.10F * releaseKick;
    }
}
