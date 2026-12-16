package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.VenomWeaver;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

import static net.minecraft.util.Mth.DEG_TO_RAD;

final class VenomWeaverModel extends HierarchicalModel<VenomWeaver> {
    private static final int[] SPREAD = {53, 20, -16, -49};
    private final ModelPart root, body, sac, head, left, right;
    private final ModelPart[] parts, legs = new ModelPart[8], shins = new ModelPart[8];

    VenomWeaverModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toArray(ModelPart[]::new);
        body = root.getChild("body");
        sac = body.getChild("sac");
        head = body.getChild("head");
        left = head.getChild("jaw_l");
        right = head.getChild("jaw_r");
        for (int i = 0; i < 8; i++) {
            String part = "leg" + (i / 2) + (i % 2 == 0 ? "l" : "r");
            legs[i] = body.getChild(part);
            shins[i] = legs[i].getChild(part + "_shin");
        }
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-5, -4, -5, 10, 8, 10), PartPose.offset(0, 14.4F, 0));
        body.addOrReplaceChild("sac", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7, -6, -1, 14, 12, 14)
                .texOffs(78, 27).addBox(-5, -7.2F, 1, 10, 3, 10)
                .texOffs(92, 44).addBox(-3, 1, 10.5F, 6, 5, 5), PartPose.offsetAndRotation(0, -1.3F, 4, 9 * DEG_TO_RAD, 0, 0));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-6, -4, -7, 12, 8, 8)
                .texOffs(42, 28).addBox(-5, -5.5F, -7.35F, 10, 3, 7), PartPose.offset(0, 0, -4));
        head.addOrReplaceChild("jaw_l", CubeListBuilder.create()
                .texOffs(68, 44).addBox(-1.5F, -1, -2, 3, 4, 3)
                .texOffs(82, 44).addBox(-1, 2, -1.8F, 2, 4, 2), PartPose.offsetAndRotation(2.75F, 2.6F, -6.5F, -12 * DEG_TO_RAD, 0, -9 * DEG_TO_RAD));
        head.addOrReplaceChild("horn_l", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-1.5F, -1.5F, -1, 3, 3, 9), PartPose.offsetAndRotation(4.8F, -2.3F, -3, 28 * DEG_TO_RAD, 17 * DEG_TO_RAD, 0));
        head.addOrReplaceChild("jaw_r", CubeListBuilder.create()
                .texOffs(68, 44).addBox(-1.5F, -1, -2, 3, 4, 3)
                .texOffs(82, 44).addBox(-1, 2, -1.8F, 2, 4, 2), PartPose.offsetAndRotation(-2.75F, 2.6F, -6.5F, -12 * DEG_TO_RAD, 0, 9 * DEG_TO_RAD));
        head.addOrReplaceChild("horn_r", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-1.5F, -1.5F, -1, 3, 3, 9), PartPose.offsetAndRotation(-4.8F, -2.3F, -3, 28 * DEG_TO_RAD, -17 * DEG_TO_RAD, 0));
        for (int side : new int[]{1, -1}) {
            for (int i = 0; i < 4; i++) {
                String name = "leg" + i + (side == 1 ? "l" : "r");
                var leg = body.addOrReplaceChild(name, CubeListBuilder.create()
                        .texOffs(0, 44).addBox(side == 1 ? 0 : -9, -1.5F, -1.5F, 9, 3, 3),
                        PartPose.offsetAndRotation(side * 3.5F, 0.3F, i * 2.4F - 3.9F,
                                0, side * SPREAD[i] * DEG_TO_RAD, -26 * side * DEG_TO_RAD));
                leg.addOrReplaceChild(name + "_shin", CubeListBuilder.create()
                        .texOffs(26, 44).addBox(-2, -2, -2, 4, 4, 4)
                        .texOffs(44, 44).addBox(-1.5F, 0.5F, -1.5F, 3, 9, 3)
                        .texOffs(58, 44).addBox(-1, 7.7F, -1, 2, 6, 2),
                        PartPose.offsetAndRotation(side * 8.6F, 0, 0, 0, 0, 12 * side * DEG_TO_RAD));
            }
        }
        return LayerDefinition.create(mesh, 128, 96);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(VenomWeaver mob, float stride, float amount, float age, float yaw, float pitch) {
        for (ModelPart part : parts) part.resetPose();
        float partial = age - mob.tickCount;
        float hang = mob.hanging(partial);
        float time = mob.attackTime(partial);
        float silk = Mth.clamp(1 - (VenomWeaver.SILK_AT - time) / 14, 0, 1);
        if (time > VenomWeaver.SILK_AT) silk = Math.max(0, 1 - (time - VenomWeaver.SILK_AT) / 5);
        float venom = Mth.clamp(1 - (VenomWeaver.VENOM_AT - time) / 18, 0, 1);
        if (time > VenomWeaver.VENOM_AT) venom = Math.max(0, 1 - (time - VenomWeaver.VENOM_AT) / 5);
        float tension = silk + venom;
        float breath = Mth.sin(age * 0.13F);
        body.zRot = Mth.PI * hang;
        head.xRot = (1 - 2 * hang) * (Mth.clamp(pitch, -22, 35) * DEG_TO_RAD - 0.17F * tension);
        head.yRot = (1 - 2 * hang) * Mth.clamp(yaw, -25, 25) * DEG_TO_RAD;
        head.z += 0.85F * tension;
        left.zRot -= 0.58F * tension + 0.045F * breath;
        right.zRot = -left.zRot;
        sac.xRot += 0.035F * breath + venom * 0.24F;
        sac.xScale = sac.yScale = 1 + 0.025F * breath + venom * 0.20F;
        for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            float beat = stride * 1.5F + (i / 2 + i) % 2 * Mth.PI;
            float lift = Math.max(0, Mth.sin(beat)) * amount * (1 - hang);
            float reach = i < 2 ? silk : 0;
            legs[i].yRot += Mth.cos(beat) * amount * 0.36F * (1 - hang) + side * 0.28F * reach;
            legs[i].zRot -= side * (lift * 0.34F + 0.22F * reach);
            shins[i].zRot += side * (0.42F * lift + 0.31F * reach);
        }
    }
}
