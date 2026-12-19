package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.HarborGuard;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class HarborGuardModel extends HierarchicalModel<HarborGuard> {
    private final ModelPart root, head, spear, buckler;
    private final ModelPart[] arms = new ModelPart[2], legs = new ModelPart[2];

    HarborGuardModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        for (int i = 0; i < 2; i++) {
            arms[i] = root.getChild("arm" + i);
            legs[i] = root.getChild("leg" + i);
        }
        spear = arms[1].getChild("spear");
        buckler = arms[0].getChild("buckler");
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("armour", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-6, -1, -4, 12, 13, 8)
                .texOffs(0, 43).addBox(-6.5F, 8, -4.5F, 13, 3, 9), PartPose.offset(0, 4, 0));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -9, -6, 10, 10, 9)
                .texOffs(38, 0).addBox(-4, -3.8F, -9, 8, 4, 4)
                .texOffs(38, 8).addBox(-3.6F, -0.5F, -8.8F, 2, 5, 2)
                .texOffs(38, 8).addBox(1.6F, -0.5F, -8.8F, 2, 5, 2)
                .texOffs(64, 0).addBox(-5.5F, -10, -6.5F, 11, 4, 10)
                .texOffs(46, 8).addBox(-1, -12.5F, -4, 2, 3, 6), PartPose.offset(0, 3, 0));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            var arm = root.addOrReplaceChild("arm" + i, CubeListBuilder.create()
                    .texOffs(40, 22).mirror(i != 0).addBox(-2.5F, -1, -3, 5, 13, 6)
                    .texOffs(62, 22).addBox(-3, -2, -3.5F, 6, 5, 7), PartPose.offset(side * 8.5F, 5.5F, 0));
            if (i == 0) {
                arm.addOrReplaceChild("buckler", CubeListBuilder.create()
                        .texOffs(46, 42).addBox(-5.5F, -6, -2, 11, 12, 2)
                        .texOffs(72, 42).addBox(-2, -2, -3, 4, 4, 1), PartPose.offset(0, 9, -2.8F));
            } else {
                arm.addOrReplaceChild("spear", CubeListBuilder.create()
                        .texOffs(112, 0).addBox(-1, -20, -1, 2, 29, 2)
                        .texOffs(108, 32).addBox(-3.5F, -30, 0, 7, 12, 0, EnumSet.of(Direction.NORTH))
                        .texOffs(101, 32).addBox(0, -30, -3.5F, 0, 12, 7, EnumSet.of(Direction.WEST)),
                        PartPose.offset(0, 10, -3.4F));
            }
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(88, 14).mirror(i != 0)
                    .addBox(-2.5F, -1, -4, 5, 10, 7), PartPose.offset(side * 3, 15, 0));
        }
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(HarborGuard mob, float stride, float amount, float age, float yaw, float pitch) {
        float swing = mob.getAttackAnim(age - mob.tickCount);
        float brace = mob.isAggressive() ? 1 : 0;
        float aim = Mth.sin(swing * Mth.PI);
        float thrust = Mth.sin(Mth.clamp((swing - 0.23F) * 1.48F, 0, 1) * Mth.PI);
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.65F, 0.65F);
        head.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.28F, 0.3F);
        float walk = Mth.sin(stride * 0.67F) * amount;
        legs[0].xRot = walk * 0.85F;
        legs[1].xRot = -legs[0].xRot;
        arms[0].xRot = -0.47F - walk * 0.3F - brace * 0.25F - thrust * 0.17F;
        buckler.xRot = -arms[0].xRot;
        arms[1].xRot = -0.4F + walk * 0.23F + 0.2F * aim - 1.24F * thrust;
        arms[1].z = -3.1F * thrust;
        spear.xRot = -arms[1].xRot + Mth.lerp(aim, 0.22F + 0.64F * brace, Mth.HALF_PI);
        spear.yRot = -0.18F * thrust;
    }
}
