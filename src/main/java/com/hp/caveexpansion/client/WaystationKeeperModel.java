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

        body.yRot = -side * 0.36F * stance + side * 0.08F * releaseKick;
        body.xRot = 0.05F * stance - 0.07F * releaseKick;
        float cosBody = Mth.cos(body.yRot);
        float sinBody = Mth.sin(body.yRot);
        rightArm.x = -5.0F * cosBody;
        rightArm.z = 5.0F * sinBody;
        leftArm.x = 5.0F * cosBody;
        leftArm.z = -5.0F * sinBody;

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

        head.xRot -= 0.05F * releaseKick;
        feelers.xRot = 0.21F + breath * 0.07F - 0.26F * stance + 0.22F * releaseKick;
        leftWing.zRot = -0.04F - 0.26F * stance - 0.22F * releaseKick - 0.035F * breath;
        rightWing.zRot = -leftWing.zRot;
        leftWing.xRot = rightWing.xRot = 0.14F + amount * 0.3F + 0.02F * breath + 0.08F * stance + 0.18F * releaseKick;
        lamp.zRot = Mth.sin(stride * 0.67F) * amount * 0.18F + 0.045F * breath + side * 0.10F * releaseKick;
        lamp.xRot = -0.15F * releaseKick;
        coat.xRot = -0.12F - Math.abs(rightLeg.xRot) * 0.95F - 0.08F * stance - 0.10F * releaseKick;
    }
}
