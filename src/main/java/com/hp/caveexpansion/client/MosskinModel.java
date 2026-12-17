package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Mosskin;
import java.util.EnumSet;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import static net.minecraft.util.Mth.DEG_TO_RAD;

final class MosskinModel extends EntityModel<MosskinModel.State> {
    static final class State extends LivingEntityRenderState implements ForagedItemLayer.Holder {
        int entityId;
        float greetingRemaining;
        float workRemaining;
        Mosskin.Craft craft = Mosskin.Craft.FORAGER;
        boolean hasWorkItem;
        final ItemStackRenderState foragedItem = new ItemStackRenderState();

        @Override
        public ItemStackRenderState foragedItem() {
            return foragedItem;
        }
    }

    private final ModelPart body, head, leftEar, rightEar, tail, kerchief;
    private final ModelPart leftArm, rightArm, leftLeg, rightLeg, pick;
    private final ModelPart visor, badge, brim, feather, belt;

    MosskinModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        visor = head.getChild("visor");
        badge = head.getChild("badge");
        brim = head.getChild("brim");
        feather = head.getChild("feather");
        belt = body.getChild("belt");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        leftArm = body.getChild("left_arm");
        rightArm = body.getChild("right_arm");
        pick = rightArm.getChild("pick");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
        tail = body.getChild("tail");
        kerchief = body.getChild("kerchief");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var front = EnumSet.of(Direction.NORTH);
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(36, 0).addBox(-4, 0, -3, 8, 10, 6)
                .texOffs(0, 39).addBox(-4.5F, 0.65F, -3.7F, 9, 2, 7)
                .texOffs(0, 28).addBox(-4, 2.4F, 2.95F, 8, 7, 4)
                .texOffs(40, 35).addBox(-4, -0.6F, 3.78F, 8, 3, 3), PartPose.offset(0, 7, 0));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(40, 28).addBox(-1.5F, -0.35F, 0, 3, 3, 4),
                PartPose.offsetAndRotation(0, 9.8F, 2.5F, -12 * DEG_TO_RAD, 0, 0));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -7.5F, -4.5F, 10, 8, 8)
                .texOffs(42, 41).addBox(-2, -2.38F, -5.8F, 4, 2, 2)
                .texOffs(0, 16).addBox(-5.5F, -8.8F, -5, 11, 3, 9)
                .texOffs(32, 41).addBox(-1.5F, -8.12F, -6.7F, 3, 3, 2), PartPose.ZERO);
        head.addOrReplaceChild("visor", CubeListBuilder.create()
                .texOffs(0, 48).addBox(-6, -6.1F, -6.46F, 12, 1, 5), PartPose.ZERO);
        head.addOrReplaceChild("brim", CubeListBuilder.create()
                .texOffs(0, 54).addBox(-6, -6.1F, -4.5F, 12, 1, 9), PartPose.offset(0, 0, -0.7F));
        head.addOrReplaceChild("feather", CubeListBuilder.create()
                .texOffs(43, 48).addBox(-2.5F, -7.5F, 0, 5, 8, 0, front),
                PartPose.offsetAndRotation(-3.65F, -6.25F, -5.23F, 0, 7 * DEG_TO_RAD, -10 * DEG_TO_RAD));
        body.addOrReplaceChild("belt", CubeListBuilder.create()
                .texOffs(49, 48).addBox(0.8F, 6.6F, -5, 3, 3, 2)
                .texOffs(49, 55).addBox(-4.3F, 4.8F, -3.28F, 5, 6, 0, front), PartPose.ZERO);
        head.addOrReplaceChild("badge", CubeListBuilder.create()
                .texOffs(54, 41).addBox(-2.5F, -3.7F, 0, 5, 4, 0, front),
                PartPose.offsetAndRotation(-3.7F, -6.2F, -5.23F, 0, 7 * DEG_TO_RAD, -10 * DEG_TO_RAD));
        body.addOrReplaceChild("kerchief", CubeListBuilder.create()
                .texOffs(60, 16).addBox(-1.5F, 0, 0, 3, 5, 0, front),
                PartPose.offsetAndRotation(2.9F, 2.42F, -3.76F, -8 * DEG_TO_RAD, 0, -9 * DEG_TO_RAD));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                .texOffs(54, 16).addBox(0, -5.5F, 0, 6, 8, 0, front),
                PartPose.offsetAndRotation(4.8F, -3.5F, -1.45F, 0, -15 * DEG_TO_RAD, 6 * DEG_TO_RAD));
        body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-1.5F, -1.1F, -2, 3, 8, 4),
                PartPose.offsetAndRotation(5.55F, 2, 0, 0, 0, -3 * DEG_TO_RAD));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(24, 28).addBox(-2, 0, -2.4F, 4, 7, 4), PartPose.offset(2.04F, 17, 0.1F));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(54, 24).addBox(-6, -5.5F, 0, 6, 8, 0, front),
                PartPose.offsetAndRotation(-4.8F, -3.5F, -1.45F, 0, 15 * DEG_TO_RAD, -6 * DEG_TO_RAD));
        var rightArm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(40, 16).addBox(-1.5F, -1.1F, -2, 3, 8, 4),
                PartPose.offsetAndRotation(-5.55F, 2, 0, 0, 0, 3 * DEG_TO_RAD));
        rightArm.addOrReplaceChild("pick", CubeListBuilder.create()
                .texOffs(43, 48).addBox(-8, -10, 0, 16, 16, 0, front),
                PartPose.offsetAndRotation(0, 5.8F, -1.8F, 0, 68 * DEG_TO_RAD, -12 * DEG_TO_RAD));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(24, 28).addBox(-2, 0, -2.4F, 4, 7, 4), PartPose.offset(-2.04F, 17, 0.1F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos;
        float amount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        float breath = Mth.sin(age * 0.095F + state.entityId);
        float phase = stride * 0.88F;
        float walk = Mth.cos(phase) * amount;
        float gait = Math.min(1.0F, amount * 1.75F);
        float walkCos = Mth.cos(phase) * gait;
        float walkSin = Mth.sin(phase) * gait;
        float stepSink = (walkCos * walkCos - 0.30F * gait) * 0.55F;
        float walkPitch = 0.05F * gait + 0.03F * walkCos * walkCos;
        float walkRoll = 0.038F * walkSin;
        float bodyYaw = 0.085F * walk;

        float remaining = state.greetingRemaining;
        float greet = Mth.sin(remaining * (float) Math.PI / 16);
        body.x = 10.0F * walkRoll;
        body.y = 7 - 0.1F * breath + stepSink;
        body.z = -10.0F * walkPitch;
        body.yRot = bodyYaw;
        body.zRot = walkRoll;

        head.yRot = Mth.clamp(yaw, -50, 50) * DEG_TO_RAD - 0.65F * bodyYaw;
        head.xRot = Mth.clamp(pitch, -24, 20) * DEG_TO_RAD + 0.15F * greet - 0.60F * walkPitch;
        head.zRot = -0.70F * walkRoll;

        float earBounce = Mth.sin(phase * 2.0F - 0.5F) * 0.085F * gait;
        leftEar.zRot = 0.105F + breath * 0.035F + earBounce - greet * 0.22F;
        rightEar.zRot = -0.105F - Mth.sin(age * 0.095F + state.entityId + 0.7F) * 0.035F - earBounce + greet * 0.22F;

        float leftAir = Math.max(0.0F, -walkSin);
        float rightAir = Math.max(0.0F, walkSin);
        leftLeg.y = 17.0F + stepSink - 0.85F * leftAir * leftAir * (3.0F - 2.0F * leftAir);
        rightLeg.y = 17.0F + stepSink - 0.85F * rightAir * rightAir * (3.0F - 2.0F * rightAir);
        leftLeg.xRot = -walk * 1.1F;
        rightLeg.xRot = -leftLeg.xRot;
        leftArm.xRot = 0.80F * walk - 0.08F;
        rightArm.xRot = -0.80F * walk - 0.08F - 1.42F * greet;
        pick.visible = state.craft == Mosskin.Craft.MINER;
        boolean herder = state.craft == Mosskin.Craft.HERDER;
        visor.visible = badge.visible = !herder;
        belt.visible = feather.visible = brim.visible = herder;
        brim.xScale = 1.25F;
        brim.zScale = 1.29F;
        kerchief.yScale = herder ? 0.72F : 1;
        boolean worker = herder || state.craft == Mosskin.Craft.FISHER;
        float work = worker ? Mth.sin(state.workRemaining * Mth.PI / 20) : 0;
        body.xRot = -0.16F * work + walkPitch;
        head.xRot += 0.31F * work;
        if (worker && state.hasWorkItem) {
            rightArm.xRot = -0.92F - 0.53F * work + 0.13F * Mth.sin(work * 9) - 0.12F * walk;
            leftArm.xRot -= 0.45F * work;
        }
        if (pick.visible) rightArm.xRot = -0.55F - 0.32F * walk - 0.31F * greet;
        rightArm.zRot = 0.052F + greet * (0.6F + 0.2F * Mth.sin(remaining * 0.86F));
        tail.xRot = -0.21F + 0.1F * breath + 0.18F * Mth.sin(phase * 2.0F - 0.6F) * gait;
        tail.yRot = -0.26F * walkSin;
        kerchief.xRot = -0.14F - 0.14F * gait - 0.18F * Math.abs(walkSin);
    }
}
