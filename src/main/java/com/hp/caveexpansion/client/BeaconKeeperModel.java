package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.TideMerchant;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class BeaconKeeperModel extends HierarchicalModel<TideMerchant> {
    private final ModelPart root, head, lamp, tail;
    private final ModelPart[] wings = new ModelPart[2], feet = new ModelPart[2];

    BeaconKeeperModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        tail = root.getChild("tail");
        for (int i = 0; i < 2; i++) {
            wings[i] = root.getChild("wing" + i);
            feet[i] = root.getChild("foot" + i);
        }
        lamp = wings[0].getChild("lantern");
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("coat", CubeListBuilder.create().texOffs(0, 18)
                .addBox(-5, 0, -4, 10, 12, 8)
                .texOffs(0, 38).addBox(-5.5F, 0.1F, -4.5F, 11, 3, 9), PartPose.offset(0, 5, 0));
        root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -8, -5, 10, 9, 9)
                .texOffs(38, 0).addBox(-2, -4, -10, 4, 5, 5)
                .texOffs(38, 10).addBox(-1.5F, -2, -11, 3, 3, 1)
                .texOffs(0, 50).addBox(-5.5F, -9, -5.5F, 11, 3, 10)
                .texOffs(46, 10).addBox(-2, -9.8F, -6.6F, 4, 4, 2), PartPose.offset(0, 5, -0.5F));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            var wing = root.addOrReplaceChild("wing" + i, CubeListBuilder.create().texOffs(36, 18).mirror(i != 0)
                    .addBox(-1.5F, -1, -3, 3, 12, 6), PartPose.offset(side * 6.5F, 7, 0));
            if (i == 0) {
                wing.addOrReplaceChild("lantern", CubeListBuilder.create()
                        .texOffs(42, 52).addBox(-2.5F, 2, -2.5F, 5, 6, 5)
                        .texOffs(54, 26).addBox(-0.5F, -1, -0.5F, 1, 3, 1), PartPose.offset(0, 10, 0));
            }
            root.addOrReplaceChild("foot" + i, CubeListBuilder.create().texOffs(40, 36).mirror(i != 0)
                    .addBox(-2, -1, -2, 4, 7, 4).texOffs(40, 47)
                    .addBox(-2, 5, -4, 4, 2, 2), PartPose.offset(2.5F * side, 17, 0));
        }
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(54, 18)
                .addBox(-3.5F, 0, -1, 7, 7, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(0, 14, 4.3F));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(TideMerchant mob, float stride, float amount, float age, float yaw, float pitch) {
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.67F, 0.67F);
        head.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.4F, 0.4F);
        feet[0].xRot = Mth.sin(stride * 0.8F) * amount * 0.63F;
        feet[1].xRot = -feet[0].xRot;
        float sway = Mth.sin((age + mob.getId()) * Mth.TWO_PI / 58);
        wings[0].xRot = -0.95F + sway * 0.08F;
        wings[0].zRot = -0.18F;
        wings[1].xRot = sway * 0.08F + feet[0].xRot * 0.65F;
        wings[1].zRot = 0.09F;
        lamp.xRot = -wings[0].xRot + feet[0].xRot * 0.25F;
        lamp.zRot = 0.11F;
        lamp.yRot = sway * 0.06F;
        tail.xRot = 0.64F + amount * 0.25F;
        float wave = Mth.clamp((mob.waving() - age + mob.tickCount) / 20F, 0, 1);
        float lift = Mth.sin(wave * Mth.PI);
        wings[1].xRot -= lift * 1.2F;
        wings[1].zRot += lift * (1.15F + 0.3F * Mth.sin(wave * Mth.PI * 4));
    }
}
