package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.RiptideShark;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class RiptideSharkModel extends HierarchicalModel<RiptideShark> {
    private final ModelPart root, trunk, jaw, tail, fluke;
    private final ModelPart[] fins = new ModelPart[2];

    RiptideSharkModel(ModelPart root) {
        this.root = root;
        trunk = root.getChild("trunk");
        jaw = trunk.getChild("jaw");
        tail = trunk.getChild("tail");
        fluke = tail.getChild("fluke");
        for (int i = 0; i < 2; i++) fins[i] = trunk.getChild("fin" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("trunk", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -4.5F, -8, 10, 9, 17)
                .texOffs(0, 26).addBox(-5.5F, -4, -15, 11, 5, 8)
                .texOffs(38, 26).addBox(-4, -2.8F, -18, 8, 3, 3)
                .texOffs(54, 0).addBox(0, -14, -3, 0, 10, 12, EnumSet.of(Direction.WEST)),
                PartPose.offset(0, 16, 0));
        body.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-4.5F, 0, -8, 9, 3, 8)
                .texOffs(43, 35).addBox(-4.5F, -2, -8, 9, 2, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(0, 1, -8));
        for (int i = 0; i < 2; i++) {
            body.addOrReplaceChild("fin" + i, CubeListBuilder.create().texOffs(35, 40).mirror(i != 0)
                    .addBox(i == 0 ? 0 : -11, 0, -3, 11, 0, 13, EnumSet.of(Direction.DOWN)),
                    PartPose.offset(i == 0 ? 4.8F : -4.8F, 1, -4));
        }
        var tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(60, 23).addBox(-3, -3, -1, 6, 6, 10), PartPose.offset(0, 0, 9));
        tail.addOrReplaceChild("fluke", CubeListBuilder.create()
                .texOffs(64, 31).addBox(0, -13, -2, 0, 22, 11, EnumSet.of(Direction.WEST)), PartPose.offset(0, 0, 8));
        return LayerDefinition.create(mesh, 96, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(RiptideShark mob, float stride, float amount, float age, float yaw, float pitch) {
        float t = mob.elapsed() + age - mob.tickCount;
        int mode = mob.action();
        float track = mode == RiptideShark.TRACK ? Mth.clamp(t / 23, 0, 1) : 0;
        float veer = mode == RiptideShark.VEER ? Mth.sin(Mth.clamp(t / 22, 0, 1) * Mth.PI) : 0;
        float cycle = age * Mth.TWO_PI / 24;
        float bend = 1 - 0.69F * track;
        tail.yRot = Mth.sin(cycle) * 0.42F * bend;
        fluke.yRot = Mth.sin(cycle - 0.8F) * 0.38F * bend;
        fins[0].zRot = 0.12F + Mth.sin(cycle * 0.5F) * 0.16F + track * 0.25F;
        fins[1].zRot = -fins[0].zRot;
        trunk.xRot = Mth.clamp((float)-mob.getDeltaMovement().y * 0.88F, -0.48F, 0.48F) - 0.16F * veer;
        trunk.zRot = veer * 0.56F;
        jaw.xRot = 0.035F + 0.49F * track + (mode == RiptideShark.RUSH ? Math.max(0, 0.5F - t * 0.05F) : 0);
    }
}
