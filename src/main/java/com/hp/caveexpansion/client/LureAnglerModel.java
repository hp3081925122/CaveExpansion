package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LureAngler;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class LureAnglerModel extends HierarchicalModel<LureAngler> {
    private final ModelPart root, body, pole, glow, teeth, tail;
    private final ModelPart[] fins = new ModelPart[2];

    LureAnglerModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        teeth = body.getChild("lower");
        tail = body.getChild("tail");
        pole = body.getChild("pole");
        glow = pole.getChild("lure");
        for (int i = 0; i < 2; i++) fins[i] = body.getChild("fin" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var trunk = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7, -6, -6, 14, 11, 12)
                .texOffs(0, 23).addBox(-5.5F, -3, 5.5F, 11, 7, 5)
                .texOffs(33, 26).addBox(-6, -0.4F, -6.5F, 12, 5, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offset(0, 16, 0));
        trunk.addOrReplaceChild("lower", CubeListBuilder.create()
                .texOffs(0, 35).addBox(-6, 0, -8, 12, 3, 8)
                .texOffs(33, 31).addBox(-5.5F, -4, -8, 11, 4, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offset(0, 2.5F, 0));
        trunk.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 38)
                .addBox(0, -6, -2, 0, 12, 10, EnumSet.of(Direction.WEST)), PartPose.offset(0, 0, 10));
        var rod = trunk.addOrReplaceChild("pole", CubeListBuilder.create()
                .texOffs(52, 0).addBox(0, -9, -10, 0, 10, 11, EnumSet.of(Direction.WEST)), PartPose.offset(0, -5.5F, 0));
        rod.addOrReplaceChild("lure", CubeListBuilder.create().texOffs(42, 36)
                .addBox(-2.5F, 0, -2.5F, 5, 5, 5), PartPose.offset(0, -6.5F, -9));
        for (int i = 0; i < 2; i++) {
            trunk.addOrReplaceChild("fin" + i, CubeListBuilder.create().texOffs(12, 48).mirror(i != 0)
                    .addBox(i == 0 ? 0 : -7, 0, -2, 7, 0, 10, EnumSet.of(Direction.DOWN)),
                    PartPose.offset(i == 0 ? 6.8F : -6.8F, 1, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(LureAngler mob, float stride, float amount, float age, float yaw, float pitch) {
        float t = mob.elapsed() + age - mob.tickCount;
        float beck = mob.action() == LureAngler.BECKON ? Mth.clamp(t / 27, 0, 1) : 0;
        float dim = mob.action() == LureAngler.DIM ? Mth.clamp((28 - t) / 6, 0, 1) : 0;
        float idle = Mth.sin(age * Mth.TWO_PI / 56);
        body.y = 16 + idle * 0.45F;
        body.zRot = 0.43F * dim;
        tail.yRot = Mth.sin(age * Mth.TWO_PI / 31) * 0.42F;
        fins[0].zRot = 0.1F + Mth.sin(age * 0.16F) * 0.23F;
        fins[1].zRot = -fins[0].zRot;
        pole.xRot = -0.06F + idle * 0.08F - 0.35F * beck + 0.14F * dim;
        float bulb = 1 + 0.48F * beck + 0.18F * Mth.sin(t * 1.18F) * beck;
        glow.xScale = glow.yScale = glow.zScale = bulb * (1 - 0.68F * dim);
        float bite = Mth.sin(mob.getAttackAnim(age - mob.tickCount) * Mth.PI);
        teeth.xRot = 0.12F + 0.32F * beck + 0.56F * bite;
    }
}
