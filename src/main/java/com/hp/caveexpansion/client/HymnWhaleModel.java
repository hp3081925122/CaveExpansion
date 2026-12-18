package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.HymnWhale;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class HymnWhaleModel extends HierarchicalModel<HymnWhale> {
    private final ModelPart root, body, jaw, tail, tip, flukes;
    private final ModelPart[] fins = new ModelPart[2], tips = new ModelPart[2];

    HymnWhaleModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        jaw = body.getChild("jaw");
        tail = body.getChild("tail");
        tip = tail.getChild("tip");
        flukes = tip.getChild("flukes");
        for (int i = 0; i < 2; ++i) {
            fins[i] = body.getChild("fin" + i);
            tips[i] = fins[i].getChild("tip");
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var fin = EnumSet.of(Direction.DOWN);
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-10, -8, -17, 20, 13, 32)
                .texOffs(76, 58).addBox(0, -17, -1, 0, 10, 16, EnumSet.of(Direction.WEST))
                .texOffs(80, 89).addBox(-8, 4, -16.85F, 16, 4, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offset(0, 16, -2));
        body.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(58, 46).addBox(-9, -0.08F, -13.35F, 18, 3, 15), PartPose.offset(0, 4, -5));
        var tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-7, -5, -1.4F, 14, 10, 14), PartPose.offset(0, -1, 14.75F));
        var tip = tail.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(0, 71).addBox(-4, -3, -1.2F, 8, 6, 11), PartPose.offset(0, 0, 12));
        tip.addOrReplaceChild("flukes", CubeListBuilder.create().texOffs(25, 72)
                .addBox(-16, 0, -5, 32, 0, 16, fin), PartPose.offset(0, 0, 9));
        for (int i = 0; i < 2; ++i) {
            int side = i == 0 ? -1 : 1;
            var wing = body.addOrReplaceChild("fin" + i, CubeListBuilder.create().texOffs(0, 90).mirror(i == 0)
                    .addBox(i == 0 ? -12 : 0, 0, -5, 12, 0, 18, fin), PartPose.offset(side * 9, 2, -5));
            wing.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(12, 90).mirror(i == 0)
                    .addBox(i == 0 ? -12 : 0, 0, -5, 12, 0, 18, fin), PartPose.offset(side * 12, 0, 0));
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(HymnWhale mob, float stride, float amount, float age, float yaw, float pitch) {
        float phase = (age + mob.getId()) * Mth.TWO_PI / 100;
        float song = mob.chant(age - mob.tickCount);
        float sweep = 1 - 0.6F * song;
        body.xRot = Mth.sin(phase) * 0.055F - song * 0.19F;
        body.zRot = Mth.cos(phase) * 0.035F;
        jaw.xRot = song * 0.2F;
        tail.xRot = Mth.sin(phase - 0.7F) * 0.16F * sweep;
        tip.xRot = Mth.sin(phase - 1.4F) * 0.21F * sweep;
        flukes.xRot = Mth.sin(phase - 2.1F) * 0.23F * sweep;
        for (int i = 0; i < fins.length; i++) {
            float side = i == 0 ? -1 : 1;
            fins[i].zRot = side * (0.24F + Mth.sin(phase) * 0.16F - song * 0.09F);
            tips[i].zRot = side * Mth.sin(phase - 0.8F) * 0.12F;
        }
    }
}
