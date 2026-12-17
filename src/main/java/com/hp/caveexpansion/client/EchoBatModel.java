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

final class EchoBatModel extends EntityModel<EchoBatModel.State> {
    static final class State extends LivingEntityRenderState {
        int entityId;
        float call;
        float dive;
        float coast;
        float bank;
    }

    private static final float DEG = Mth.PI / 180;
    private final ModelPart body, head, muzzle, earL, earR, left, right, tipL, tipR, paws, tail;

    EchoBatModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        head = body.getChild("head");
        muzzle = head.getChild("muzzle");
        earL = head.getChild("ear_l");
        earR = head.getChild("ear_r");
        left = body.getChild("wing_l");
        right = body.getChild("wing_r");
        tipL = left.getChild("tip_l");
        tipR = right.getChild("tip_r");
        paws = body.getChild("paws");
        tail = body.getChild("tail");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var front = EnumSet.of(Direction.NORTH);
        var membrane = EnumSet.of(Direction.DOWN);
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 15)
                .addBox(-4, -3.5F, -4.3F, 8, 7, 11), PartPose.offset(0, 17.4F, 0));
        body.addOrReplaceChild("ruff", CubeListBuilder.create().texOffs(33, 0)
                .addBox(-4.5F, -4, -1.5F, 9, 8, 3), PartPose.offset(0, 0, -3.1F));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5, -4, -5, 10, 8, 6), PartPose.offset(0, -0.6F, -4.8F));
        var muzzle = head.addOrReplaceChild("muzzle", CubeListBuilder.create().texOffs(38, 12)
                .addBox(-2, -1.5F, -2, 4, 3, 2), PartPose.offset(0, 1.6F, -4.7F));
        muzzle.addOrReplaceChild("fangs", CubeListBuilder.create().texOffs(57, 2)
                .addBox(-3, 0, 0, 6, 3, 0, front), PartPose.offset(0, 1.25F, -1.42F));
        body.addOrReplaceChild("paws", CubeListBuilder.create().texOffs(54, 12)
                .addBox(-4, 0, 0, 8, 4, 0, front), PartPose.offsetAndRotation(0, 2.25F, 5.25F, 34 * DEG, 0, 0));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(34, 18)
                .addBox(-4, 0, 0, 8, 0, 6, membrane), PartPose.offset(0, 0.9F, 6));
        head.addOrReplaceChild("ear_l", CubeListBuilder.create().texOffs(49, 17)
                .addBox(-1, -8, 0, 7, 9, 0, front), PartPose.offsetAndRotation(3.25F, -3, -2.45F, -8 * DEG, -20 * DEG, 11 * DEG));
        var wingL = body.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(0, 34)
                .addBox(0, 0, -7, 8, 0, 17, membrane), PartPose.offset(3.65F, -1.05F, -0.6F));
        wingL.addOrReplaceChild("arm_l", CubeListBuilder.create().texOffs(40, 27)
                .addBox(0, -1, -1, 8, 2, 2), PartPose.offsetAndRotation(0, 0, -0.65F, 0, 30 * DEG, 0));
        wingL.addOrReplaceChild("tip_l", CubeListBuilder.create().texOffs(8, 34)
                .addBox(0, 0, -7, 12, 0, 17, membrane), PartPose.offset(8, 0, 0));
        head.addOrReplaceChild("ear_r", CubeListBuilder.create().texOffs(56, 17)
                .addBox(-6, -8, 0, 7, 9, 0, front), PartPose.offsetAndRotation(-3.25F, -3, -2.45F, -8 * DEG, 20 * DEG, -11 * DEG));
        var wingR = body.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(32, 34)
                .addBox(-8, 0, -7, 8, 0, 17, membrane), PartPose.offset(-3.65F, -1.05F, -0.6F));
        wingR.addOrReplaceChild("arm_r", CubeListBuilder.create().texOffs(40, 27)
                .addBox(-8, -1, -1, 8, 2, 2), PartPose.offsetAndRotation(0, 0, -0.65F, 0, -30 * DEG, 0));
        wingR.addOrReplaceChild("tip_r", CubeListBuilder.create().texOffs(20, 34)
                .addBox(-12, 0, -7, 12, 0, 17, membrane), PartPose.offset(-8, 0, 0));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float age = state.ageInTicks;
        float call = state.call, dive = state.dive, coast = state.coast;
        float bank = state.bank;
        float phase = (age + state.entityId * 2.7F) * (Mth.PI / 4);
        float beat = Mth.sin(phase), lag = Mth.cos(phase);
        float sail = Mth.clamp((Mth.sin(phase / 7) - 0.42F) * 2.5F, 0, 1);
        float power = (1 - sail * (1 - call)) * (1 - dive) * (1 - coast);
        body.y = 17.4F + 0.46F * lag * power - 0.42F * call;
        body.xRot = (-20 + 3 * beat * power - 16 * call + 58 * dive + 10 * coast) * DEG;
        body.zRot = (-15 * bank + 2 * Mth.sin(phase / 3)) * DEG;
        head.xRot = (21 + 22 * call - 38 * dive - 10 * coast) * DEG;
        head.zRot = -0.58F * body.zRot;
        head.yRot = 0.12F * bank;
        muzzle.y = 1.6F - 0.35F * call;
        earL.zRot = (13 - 12 * call + 9 * dive + 3 * lag) * DEG;
        earR.zRot = -earL.zRot;
        earL.xRot = earR.xRot = (-13 + 15 * call - 30 * dive + 3 * beat) * DEG;
        // 肘部和翼尖沿同一条前后轴转动，翼尖滞后四分之一拍。
        left.zRot = -(10 + 35 * beat * power + 21 * call + 18 * dive) * DEG;
        right.zRot = -left.zRot;
        left.yRot = -(4 + 45 * dive + 5 * coast) * DEG;
        right.yRot = -left.yRot;
        tipL.zRot = (10 + 27 * lag * power + 26 * dive - 6 * coast) * DEG;
        tipR.zRot = -tipL.zRot;
        paws.xRot = (34 + 9 * beat * power + 38 * dive - 22 * call) * DEG;
        tail.xRot = (9 + 8 * lag * power - 24 * call + 4 * dive) * DEG;
    }
}
