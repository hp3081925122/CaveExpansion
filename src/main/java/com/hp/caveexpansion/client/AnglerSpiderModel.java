package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.AnglerSpider;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class AnglerSpiderModel extends HierarchicalModel<AnglerSpider> {
    private static final String[] PAIRS = {"hook", "fore", "hind", "brace"};
    private static final float[] SPREAD = {50, 19, -19, -50};
    private final ModelPart root, mantle, mask, jaws, spool;
    private final ModelPart[] thighs = new ModelPart[8], knees = new ModelPart[8];
    final ModelPart pendant, cocoon;

    AnglerSpiderModel(ModelPart root) {
        this.root = root;
        cocoon = root.getChild("cocoon");
        mantle = root.getChild("mantle");
        mask = mantle.getChild("mask");
        jaws = mask.getChild("fangs");
        pendant = mask.getChild("pendant");
        spool = mantle.getChild("spool");
        for (int i = 0; i < 8; i++) {
            String name = PAIRS[i / 2] + (i % 2 == 0 ? "_l" : "_r");
            thighs[i] = mantle.getChild(name);
            knees[i] = thighs[i].getChild(name + "_tibia");
        }
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var flat = EnumSet.of(Direction.NORTH);
        mesh.getRoot().addOrReplaceChild("cocoon", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6, -5, -6, 12, 10, 12)
                .texOffs(0, 24).addBox(-4.5F, -8, -4.5F, 9, 3, 9)
                .texOffs(0, 37).addBox(-4.5F, 5, -4.5F, 9, 3, 9), PartPose.offset(0, 0, 0));
        var mantle = mesh.getRoot().addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -3, -4, 8, 6, 8), PartPose.offset(0, 17, 0));
        var face = mantle.addOrReplaceChild("mask", CubeListBuilder.create().texOffs(34, 0)
                .addBox(-4.5F, -2.5F, -4.75F, 9, 5, 5), PartPose.offset(0, 0, -3.75F));
        face.addOrReplaceChild("fangs", CubeListBuilder.create().texOffs(42, 12)
                .addBox(-5, -0.5F, 0, 10, 5, 0, flat),
                PartPose.offsetAndRotation(0, 1.25F, -4.65F, 13 * Mth.DEG_TO_RAD, 0, 0));
        face.addOrReplaceChild("pendant", CubeListBuilder.create().texOffs(52, 27)
                .addBox(-1.5F, 0, -1.5F, 3, 3, 3), PartPose.offset(0, 2.3F, -3.25F));
        var spool = mantle.addOrReplaceChild("spool", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-5, -5, 0, 10, 9, 11)
                .texOffs(45, 18).addBox(-3, -2.5F, 10.5F, 6, 4, 3),
                PartPose.offsetAndRotation(0, 0, 3, 10 * Mth.DEG_TO_RAD, 0, 0));
        spool.addOrReplaceChild("combs", CubeListBuilder.create().texOffs(54, 12)
                .addBox(-4, -3, 0, 8, 5, 0, flat),
                PartPose.offsetAndRotation(0, -1, 12.75F, 19 * Mth.DEG_TO_RAD, 0, 0));
        for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            int row = i / 2;
            boolean outer = row == 0 || row == 3;
            int length = outer ? 9 : 10;
            String name = PAIRS[row] + (side > 0 ? "_l" : "_r");
            var thigh = mantle.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 36)
                    .addBox(side > 0 ? 0 : -9, -1, -1, 9, 2, 2),
                    PartPose.offsetAndRotation(side * 3.25F, 0.1F, 2 * row - 3, 0,
                            SPREAD[row] * side * Mth.DEG_TO_RAD, -33 * side * Mth.DEG_TO_RAD));
            thigh.addOrReplaceChild(name + "_tibia", CubeListBuilder.create()
                    .texOffs(24, outer ? 37 : 50).addBox(-1, -0.5F, -1, 2, length, 2)
                    .texOffs(side > 0 ? 35 : 39, 40).addBox(-1.5F, length - 1.25F, 0, 3, 4, 0, flat),
                    PartPose.offsetAndRotation(side * 9, 0, 0, 0, 0, (outer ? 4 : 8) * side * Mth.DEG_TO_RAD));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(AnglerSpider spider, float stride, float amount, float age, float yaw, float pitch) {
        float partial = age - spider.tickCount;
        float fold = spider.coiled(partial);
        float hang = spider.hanging(partial);
        float walk = spider.anchor() == null ? amount : 0;
        float bite = Mth.sin(attackTime * Mth.PI);
        mantle.zRot = hang * Mth.PI;
        mantle.y = 17 - walk * Math.abs(Mth.sin(stride * 1.4F)) * 0.7F;
        mask.yRot = Mth.clamp(yaw, -32, 32) * Mth.DEG_TO_RAD * (1 - 2 * hang);
        mask.xRot = Mth.lerp(hang, Mth.clamp(pitch, -15, 32) * Mth.DEG_TO_RAD, -0.32F - 0.18F * fold);
        jaws.xRot = 0.225F - fold * 0.54F + 0.08F * Mth.sin(age * 0.18F) - bite * 0.64F;
        mask.z = -3.75F - bite * 1.5F;
        spool.xRot = 0.1745F + 0.04F * Mth.sin(age * 0.12F) + fold * 0.23F;
        cocoon.visible = false;
        pendant.visible = spider.captive() == null && spider.lineLength(partial) < 0.1F;
        for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? 1 : -1, row = i / 2;
            float beat = stride * 1.45F + ((row + i) % 2) * Mth.PI;
            thighs[i].yRot = side * SPREAD[row] * Mth.DEG_TO_RAD + Mth.cos(beat) * 0.34F * walk;
            thighs[i].zRot = side * (-0.576F - 0.33F * fold - Math.max(0, Mth.sin(beat)) * walk * 0.3F);
            knees[i].zRot = side * ((row == 0 || row == 3 ? 0.07F : 0.14F) + fold * 1.06F
                    + hang * Mth.sin(age * 0.13F + row) * 0.07F);
        }
    }
}
