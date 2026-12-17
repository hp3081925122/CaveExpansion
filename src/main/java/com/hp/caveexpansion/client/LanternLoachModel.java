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

final class LanternLoachModel extends EntityModel<LanternLoachModel.State> {
    static final class State extends LivingEntityRenderState {
        int entityId;
        float grazing;
        boolean inWater;
    }

    private final ModelPart trunk, head, leftLure, rightLure, chin, leftFin, rightFin, tail, peduncle, fork;

    LanternLoachModel(ModelPart root) {
        super(root);
        trunk = root.getChild("trunk");
        head = trunk.getChild("head");
        leftLure = head.getChild("lure_left");
        rightLure = head.getChild("lure_right");
        chin = head.getChild("chin");
        leftFin = trunk.getChild("fin_left");
        rightFin = trunk.getChild("fin_right");
        tail = trunk.getChild("tail");
        peduncle = tail.getChild("peduncle");
        fork = peduncle.getChild("fork");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        // 薄鳍和触须仅保留一个有效面，使用模型默认的双面镂空渲染。
        var trunk = mesh.getRoot().addOrReplaceChild("trunk", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3, -3, -4, 6, 6, 8)
                .texOffs(10, 22).addBox(0, -6.5F, -2, 0, 4, 8, EnumSet.of(Direction.WEST)),
                PartPose.offset(0, 19.5F, -3));
        var head = trunk.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(30, 0).addBox(-4, -2.5F, -5.75F, 8, 5, 6)
                .texOffs(0, 16).addBox(-3, -0.65F, -7.25F, 6, 3, 2),
                PartPose.offset(0, 0, -3.75F));
        head.addOrReplaceChild("lure_left", CubeListBuilder.create().texOffs(36, 30)
                .addBox(0, -1, 0, 8, 5, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(2, 0.5F, -7.11F, 0, 27 * Mth.DEG_TO_RAD, 0));
        head.addOrReplaceChild("lure_right", CubeListBuilder.create().texOffs(46, 30)
                .addBox(-8, -1, 0, 8, 5, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(-2, 0.5F, -7.11F, 0, -27 * Mth.DEG_TO_RAD, 0));
        head.addOrReplaceChild("chin", CubeListBuilder.create().texOffs(36, 37)
                .addBox(-3, -0.9F, 0, 6, 3, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0, 2, -7.1F, -26 * Mth.DEG_TO_RAD, 0, 0));
        trunk.addOrReplaceChild("fin_left", CubeListBuilder.create().texOffs(12, 30)
                .addBox(0, 0, -0.5F, 6, 0, 8, EnumSet.of(Direction.DOWN)),
                PartPose.offsetAndRotation(2.5F, 1, -3.5F, 0, 0, 13 * Mth.DEG_TO_RAD));
        trunk.addOrReplaceChild("fin_right", CubeListBuilder.create().texOffs(20, 30)
                .addBox(-6, 0, -0.5F, 6, 0, 8, EnumSet.of(Direction.DOWN)),
                PartPose.offsetAndRotation(-2.5F, 1, -3.5F, 0, 0, -13 * Mth.DEG_TO_RAD));
        var tail = trunk.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(18, 16).addBox(-2, -2.5F, -0.25F, 4, 5, 6)
                .texOffs(10, 31).addBox(0, 2, 1.25F, 0, 2, 5, EnumSet.of(Direction.WEST)),
                PartPose.offset(0, 0, 3.75F));
        var peduncle = tail.addOrReplaceChild("peduncle", CubeListBuilder.create().texOffs(40, 16)
                .addBox(-1, -1.5F, -0.25F, 2, 3, 4), PartPose.offset(0, 0, 5.5F));
        peduncle.addOrReplaceChild("fork", CubeListBuilder.create().texOffs(0, 22)
                .addBox(0, -4, -0.25F, 0, 8, 8, EnumSet.of(Direction.WEST)), PartPose.offset(0, 0, 3.5F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float amount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        float graze = state.grazing;
        float phase = age * (state.inWater ? Mth.PI / 8 : 0.85F) + state.entityId * 0.73F;
        float beat = Mth.sin(phase);
        float sweep = state.inWater ? 0.64F + Mth.clamp(amount * 2.5F, 0, 0.64F) : 1.35F;
        float nibble = (1 - Mth.cos(age * Mth.PI / 6)) * 0.5F;
        float lean = graze * Mth.DEG_TO_RAD;
        float wave = sweep * (1 - 0.66F * graze) * Mth.DEG_TO_RAD;
        // 鱼的碰撞箱可以贴住湖床。低头时稍微抬起躯干，让须尖留在泥面上方。
        trunk.y = 18.85F - graze * (1.42F + 0.53F * nibble);
        trunk.xRot = (5 + 3 * nibble) * lean;
        trunk.yRot = 4 * wave * beat;
        trunk.zRot = 1.5F * wave * beat;
        head.xRot = (5 + 6 * nibble) * lean;
        head.yRot = -3 * wave * beat;
        // 波峰沿脊柱向后传，尾柄和尾鳍依次滞后。
        tail.xRot = -(5 + nibble) * lean;
        tail.yRot = 12 * wave * Mth.sin(phase - Mth.PI / 3);
        peduncle.yRot = 18 * wave * Mth.sin(phase - 2 * Mth.PI / 3);
        fork.yRot = -24 * wave * beat;
        leftFin.zRot = (13 + 9 * Mth.cos(phase)) * Mth.DEG_TO_RAD;
        rightFin.zRot = -leftFin.zRot;
        leftLure.yRot = (27 - 4 * Mth.cos(phase)) * Mth.DEG_TO_RAD - (12 + 10 * nibble) * lean;
        rightLure.yRot = -leftLure.yRot;
        leftLure.zRot = -10 * nibble * lean;
        rightLure.zRot = -leftLure.zRot;
        chin.xRot = -26 * Mth.DEG_TO_RAD + 35 * nibble * lean;
    }
}
