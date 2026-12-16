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

    @Override
    public void prepareMobModel(WaystationKeeper keeper, float stride, float amount, float partialTick) {
        ArmPose arm = keeper.isUsingItem() ? ArmPose.BOW_AND_ARROW : ArmPose.ITEM;
        boolean right = keeper.getMainArm() == HumanoidArm.RIGHT;
        rightArmPose = right ? arm : ArmPose.EMPTY;
        leftArmPose = right ? ArmPose.EMPTY : arm;
        super.prepareMobModel(keeper, stride, amount, partialTick);
    }

    @Override
    public void setupAnim(WaystationKeeper keeper, float stride, float amount, float age, float yaw, float pitch) {
        super.setupAnim(keeper, stride, amount, age, yaw, pitch);
        float breath = Mth.sin(age * 0.085F);
        float lift = keeper.isUsingItem() ? 0.2F : 0;
        feelers.xRot = 0.21F + breath * 0.07F - lift;
        leftWing.zRot = -0.04F - lift - 0.035F * breath;
        rightWing.zRot = -leftWing.zRot;
        leftWing.xRot = rightWing.xRot = 0.14F + amount * 0.3F + 0.02F * breath;
        lamp.zRot = Mth.sin(stride * 0.67F) * amount * 0.18F + 0.045F * breath;
        coat.xRot = -0.12F - Math.abs(rightLeg.xRot) * 0.95F;
    }
}
