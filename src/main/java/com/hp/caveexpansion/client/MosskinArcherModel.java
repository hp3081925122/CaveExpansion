package com.hp.caveexpansion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.EnumSet;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;

import static net.minecraft.util.Mth.DEG_TO_RAD;

final class MosskinArcherModel extends HumanoidModel<MosskinArcherModel.State> {
    static final class State extends HumanoidRenderState {
        int entityId;
    }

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
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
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
    public void translateToHand(HumanoidRenderState state, HumanoidArm arm, PoseStack pose) {
        super.translateToHand(state, arm, pose);
        // 苔耳人的前臂比原版人形短，握点移回手掌中心。
        pose.translate((arm == HumanoidArm.RIGHT ? 1 : -1) / 16F, -2.7F / 16F, 0);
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
        this.resetPose();
        float stride = state.walkAnimationPos;
        float amount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        float attackTime = state.attackTime;
        float breath = Mth.sin(age * 0.105F + state.entityId);
        float phase = stride * 0.85F;
        float walk = Mth.cos(phase) * amount;
        float use = state.isUsingItem ? state.ticksUsingItem : 0;
        float lift = quadOut(Mth.clamp(use / 5.0F, 0, 1));
        float draw = ease(Mth.clamp((use - 2.0F) / 18.0F, 0, 1));

        // 撒放瞬间利用挥手周期驱动拉弦手向耳后弹开、持弓臂微扬回震，随后平顺落臂，消除单帧瞬移。
        float postHold = 0, releaseKick = 0;
        if (use <= 0 && attackTime > 0) {
            postHold = 1.0F - ease(Mth.clamp((attackTime - 0.20F) / 0.80F, 0, 1));
            releaseKick = attackTime < 0.26F
                    ? snapOut(attackTime / 0.26F)
                    : 1.0F - ease((attackTime - 0.26F) / 0.74F);
        }
        float activeLift = Math.max(lift, postHold);
        float stance = Math.max(draw, postHold);
        float aimTremor = draw > 0.85F ? Mth.sin(age * 1.65F) * 0.014F * draw : 0;
        float tug = Mth.sin(age * 0.34F) * 0.026F + stance * 0.2F + releaseKick * 0.16F;

        var hold = state.mainArm == HumanoidArm.RIGHT ? rightArm : leftArm;
        var pull = hold == rightArm ? leftArm : rightArm;
        float side = hold == rightArm ? 1 : -1;

        // 侧身站姿瞄准与行进步态融合：根节点各直属部件同步沉胯、倾摆与肩位补偿，保证颈肩腰胯严密衔接。
        float freeWalk = 1.0F - 0.60F * stance;
        float freeTorso = 1.0F - stance;
        float gait = Math.min(1.0F, amount * 1.75F) * freeWalk;
        float walkCos = Mth.cos(phase) * gait;
        float walkSin = Mth.sin(phase) * gait;
        float stepSink = (walkCos * walkCos - 0.30F * gait) * 0.52F;
        float walkPitch = (0.045F * gait + 0.025F * walkCos * walkCos) * freeTorso;
        float walkRoll = 0.034F * walkSin * freeTorso;
        float walkYaw = 0.08F * walk * freeTorso;

        body.yRot = -side * 0.35F * stance + side * 0.08F * releaseKick + walkYaw;
        body.xRot = 0.06F * stance - 0.08F * releaseKick + walkPitch;
        body.zRot = walkRoll;
        body.x = 10.0F * walkRoll;
        body.y = 7.0F + stepSink;
        body.z = -10.0F * walkPitch;

        float cosBody = Mth.cos(body.yRot);
        float sinBody = Mth.sin(body.yRot);
        rightArm.x = body.x - 5.55F * cosBody;
        rightArm.y = 9.0F + stepSink + 5.55F * walkRoll;
        rightArm.z = body.z + 2.0F * walkPitch + 5.55F * sinBody;
        leftArm.x = body.x + 5.55F * cosBody;
        leftArm.y = 9.0F + stepSink - 5.55F * walkRoll;
        leftArm.z = body.z + 2.0F * walkPitch - 5.55F * sinBody;

        head.x = body.x;
        head.y = 7.0F + stepSink;
        head.z = -0.4F + body.z;
        head.yRot = Mth.clamp(yaw, -58, 58) * DEG_TO_RAD - 0.60F * walkYaw;
        head.xRot = Mth.clamp(pitch, -38, 40) * DEG_TO_RAD + (1 - activeLift) * (0.09F + 0.03F * breath) - 0.60F * walkPitch - 0.05F * releaseKick;
        head.zRot = (bound ? (1 - activeLift) * (0.11F + tug) + side * 0.05F * draw : side * 0.04F * draw) - 0.70F * walkRoll;

        float earBounce = Mth.sin(phase * 2.0F - 0.5F) * 0.075F * gait;
        leftEar.zRot = 0.09F + 0.06F * breath + earBounce - tug - 0.14F * releaseKick;
        rightEar.zRot = bound ? -0.52F + tug - earBounce + 0.14F * releaseKick : -leftEar.zRot;
        leftSilk.zRot = -0.04F + 0.035F * breath - tug * 0.46F;
        rightSilk.zRot = 0.06F - 0.04F * breath + tug * 0.57F;
        leftSilk.xRot = rightSilk.xRot = 0.15F + amount * 0.24F + 0.08F * Math.abs(walkSin) - 0.11F * stance + 0.14F * releaseKick;
        tail.xRot = -0.23F + breath * 0.04F + 0.14F * Mth.sin(phase * 2.0F - 0.6F) * gait - 0.10F * stance + 0.14F * releaseKick;
        tail.yRot = -0.24F * walkSin * freeTorso;

        float leftAir = Math.max(0.0F, -walkSin);
        float rightAir = Math.max(0.0F, walkSin);
        leftLeg.y = 17.0F + stepSink - 0.82F * leftAir * leftAir * (3.0F - 2.0F * leftAir);
        rightLeg.y = 17.0F + stepSink - 0.82F * rightAir * rightAir * (3.0F - 2.0F * rightAir);
        leftLeg.xRot = -walk * 1.10F * (1 - 0.55F * stance) - 0.08F * stance;
        rightLeg.xRot = walk * 1.10F * (1 - 0.55F * stance) + 0.08F * stance;
        leftLeg.yRot = -0.10F * stance;
        rightLeg.yRot = 0.10F * stance;
        leftLeg.zRot = -0.06F * stance;
        rightLeg.zRot = 0.06F * stance;
        leftLeg.z = 0.1F - side * 0.85F * stance;
        rightLeg.z = 0.1F + side * 0.85F * stance;

        float reach = head.xRot - Mth.HALF_PI;
        hold.xRot = Mth.lerp(activeLift, -0.57F - side * walk * 0.62F,
                reach - 0.08F - 0.05F * draw - 0.22F * releaseKick + aimTremor);
        hold.yRot = Mth.lerp(activeLift, side * 0.78F,
                head.yRot - side * (0.15F - 0.05F * draw + 0.10F * releaseKick));
        hold.zRot = side * (0.12F - 0.10F * activeLift + 0.08F * releaseKick);

        pull.xRot = Mth.lerp(activeLift, -0.08F + side * walk * 0.66F,
                reach - 0.14F * draw - 0.18F * releaseKick - aimTremor);
        pull.yRot = activeLift * (head.yRot + side * (0.96F - 0.50F * draw - 0.36F * releaseKick));
        pull.zRot = -side * (0.15F + 0.10F * draw + 0.18F * releaseKick);
    }
}
