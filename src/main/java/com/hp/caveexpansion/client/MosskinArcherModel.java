package com.hp.caveexpansion.client;

import com.mojang.blaze3d.vertex.PoseStack;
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
import net.minecraft.world.entity.Mob;

import static net.minecraft.util.Mth.DEG_TO_RAD;

final class MosskinArcherModel<T extends Mob> extends HumanoidModel<T> {
    private final boolean bound;
    private final ModelPart leftEar, rightEar, leftSilk, rightSilk, tail;

    MosskinArcherModel(ModelPart root, boolean bound) {
        super(root);
        this.bound = bound;
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        leftSilk = body.getChild("left_silk");
        rightSilk = body.getChild("right_silk");
        tail = body.getChild("tail");
        leftSilk.visible = rightSilk.visible = body.getChild("back_web").visible = bound;
        leftArm.getChild("threads").visible = rightArm.getChild("threads").visible = bound;
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var front = EnumSet.of(Direction.NORTH);
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -7.5F, -4.5F, 10, 8, 8)
                .texOffs(16, 35).addBox(-2, -2.38F, -5.8F, 4, 2, 2)
                .texOffs(0, 16).addBox(-5.5F, -8.8F, -5, 11, 3, 9)
                .texOffs(30, 28).addBox(-1.5F, -8.08F, -6.55F, 3, 3, 2), PartPose.offset(0, 7, -0.4F));
        root.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                .texOffs(54, 16).addBox(0, -5.5F, 0, 6, 8, 0, front),
                PartPose.offsetAndRotation(4.8F, -3.5F, -1.45F, 0, -0.28F, 0.12F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(54, 24).addBox(-6, -5.5F, 0, 6, 8, 0, front),
                PartPose.offsetAndRotation(-4.8F, -3.5F, -1.45F, 0, 0.28F, -0.52F));
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-4, 0, -3, 8, 10, 6)
                .texOffs(0, 39).addBox(-4.5F, 0.64F, -3.7F, 9, 2, 7)
                .texOffs(18, 48).addBox(-3.2F, 6.3F, -3.25F, 7, 8, 0, front), PartPose.offset(0, 7, 0));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(16, 28).addBox(-1.5F, 0, 0, 3, 3, 4), PartPose.offset(0, 9.4F, 2.6F));
        body.addOrReplaceChild("quiver", CubeListBuilder.create()
                .texOffs(32, 35).addBox(-2, -1, 0, 4, 10, 3)
                .texOffs(32, 49).addBox(-2.5F, -9.6F, 1.3F, 5, 9, 0, front),
                PartPose.offsetAndRotation(3.4F, -0.3F, 3.05F, 0, 0, 0.63F));
        body.addOrReplaceChild("back_web", CubeListBuilder.create()
                .texOffs(51, 35).addBox(-6.5F, -1.5F, 0, 13, 12, 0, front),
                PartPose.offsetAndRotation(0, 0, 6.14F, 0.025F, 0, 0));
        for (int sign : new int[]{-1, 1}) {
            String side = sign == 1 ? "left" : "right";
            body.addOrReplaceChild(side + "_silk", CubeListBuilder.create()
                    .texOffs(sign == 1 ? 38 : 51, 48).addBox(sign == 1 ? 0 : -12, 0, 0, 12, 15, 0, front),
                    PartPose.offsetAndRotation(2 * sign, -2.4F, 2.36F, 0.16F, -sign * 0.31F, 0));
            var arm = root.addOrReplaceChild(side + "_arm", CubeListBuilder.create()
                    .texOffs(40, 16).addBox(-1.5F, -1.2F, -2, 3, 9, 4), PartPose.offset(5.55F * sign, 9, 0));
            arm.addOrReplaceChild("threads", CubeListBuilder.create()
                    .texOffs(26, 49).addBox(-2.5F, 0, 0, 5, 8, 0, front),
                    PartPose.offsetAndRotation(0, 3.7F, 2.08F, 0.24F, 0, -sign * 0.24F));
            root.addOrReplaceChild(side + "_leg", CubeListBuilder.create()
                    .texOffs(0, 28).addBox(-2, 0, -2.4F, 4, 7, 4), PartPose.offset(2.04F * sign, 17, 0.1F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void translateToHand(HumanoidArm arm, PoseStack pose) {
        super.translateToHand(arm, pose);
        // 苔耳人的前臂比原版人形短，握点移回手掌中心。
        pose.translate((arm == HumanoidArm.RIGHT ? 1 : -1) / 16F, -2.7F / 16F, 0);
    }

    @Override
    public void setupAnim(T mob, float stride, float amount, float age, float yaw, float pitch) {
        float breath = Mth.sin(age * 0.105F + mob.getId());
        float walk = Mth.cos(stride * 0.85F) * amount;
        float use = mob.isUsingItem() ? mob.getTicksUsingItem() + age - mob.tickCount : 0;
        float lift = Mth.clamp(use / 5, 0, 1);
        float draw = Mth.clamp(use / 20, 0, 1);
        float tug = Mth.sin(age * 0.34F) * 0.026F + draw * 0.2F;
        head.yRot = Mth.clamp(yaw, -58, 58) * DEG_TO_RAD;
        head.xRot = Mth.clamp(pitch, -38, 40) * DEG_TO_RAD + (1 - lift) * (0.09F + 0.03F * breath);
        head.zRot = bound ? (1 - lift) * (0.11F + tug) : 0;
        leftEar.zRot = 0.09F + 0.06F * breath - tug;
        rightEar.zRot = bound ? -0.52F + tug : -leftEar.zRot;
        leftSilk.zRot = -0.04F + 0.035F * breath - tug * 0.46F;
        rightSilk.zRot = 0.06F - 0.04F * breath + tug * 0.57F;
        leftSilk.xRot = rightSilk.xRot = 0.15F + amount * 0.24F - 0.11F * draw;
        tail.xRot = -0.23F + breath * 0.04F;
        leftLeg.xRot = -walk * 1.08F - 0.1F * draw;
        rightLeg.xRot = -leftLeg.xRot;
        var hold = mob.getMainArm() == HumanoidArm.RIGHT ? rightArm : leftArm;
        var pull = hold == rightArm ? leftArm : rightArm;
        float side = hold == rightArm ? 1 : -1;
        float reach = head.xRot - Mth.HALF_PI;
        hold.xRot = Mth.lerp(lift, -0.57F - side * walk * 0.58F, reach - 0.09F);
        hold.yRot = Mth.lerp(lift, side * 0.78F, head.yRot - side * 0.18F);
        hold.zRot = side * (0.12F - 0.1F * lift);
        pull.xRot = Mth.lerp(lift, -0.08F + side * walk * 0.6F, reach - 0.12F * draw);
        pull.yRot = lift * (head.yRot + side * (0.96F - 0.4F * draw));
        pull.zRot = -side * (0.15F + 0.08F * draw);
    }
}
