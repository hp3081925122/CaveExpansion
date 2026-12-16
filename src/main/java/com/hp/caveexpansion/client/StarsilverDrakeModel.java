package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.DrakeSkill;
import com.hp.caveexpansion.entity.StarsilverDrake;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

import static com.hp.caveexpansion.entity.DrakeSkill.*;

final class StarsilverDrakeModel extends HierarchicalModel<StarsilverDrake> {
    private static final float RAD = Mth.DEG_TO_RAD;
    private final ModelPart root, body, hips, neck, head, jaw;
    private final ModelPart[] parts, tail = new ModelPart[5];
    private final ModelPart[] shoulder = new ModelPart[2], forearm = new ModelPart[2], forepaw = new ModelPart[2];
    private final ModelPart[] thigh = new ModelPart[2], shin = new ModelPart[2], hindpaw = new ModelPart[2];

    StarsilverDrakeModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toArray(ModelPart[]::new);
        body = root.getChild("root").getChild("body");
        hips = body.getChild("hips");
        var chest = body.getChild("chest");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 2; i++) {
            String suffix = i == 0 ? "_l" : "_r";
            shoulder[i] = chest.getChild("shoulder" + suffix);
            forearm[i] = shoulder[i].getChild("forearm" + suffix);
            forepaw[i] = forearm[i].getChild("forepaw" + suffix);
            thigh[i] = hips.getChild("thigh" + suffix);
            shin[i] = thigh[i].getChild("shin" + suffix);
            hindpaw[i] = shin[i].getChild("hindpaw" + suffix);
        }
        for (int i = 0; i < tail.length; i++) {
            tail[i] = (i == 0 ? hips : tail[i - 1]).getChild("tail_" + (i + 1));
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var side = EnumSet.of(Direction.EAST);
        var front = EnumSet.of(Direction.NORTH);
        // 爪片、角刃和尾翼用单面展开，绕局部横轴旋转九十度以保留原始纹理方向。
        var horizontal = EnumSet.of(Direction.SOUTH);
        var root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(154, 0).addBox(-8, -5.8F, -5.5F, 16, 13, 17)
                .texOffs(231, 178).addBox(0, -19.6F, -8, 0, 13, 11, side),
                PartPose.offset(0, -18, 4));
        body.addOrReplaceChild("back_1", CubeListBuilder.create().texOffs(0, 135).addBox(-7.5F, -2.5F, -6, 15, 5, 12, new CubeDeformation(-0.0625F, 0, 0)),
                PartPose.offsetAndRotation(0, -8, -4.1F, -18 * RAD, 0, 0));

        var chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9.5F, -8, -17, 19, 16, 22)
                .texOffs(221, 72).addBox(0, -23.5F, -21, 0, 15, 17, side),
                PartPose.offset(0, 0, -4));
        chest.addOrReplaceChild("breast", CubeListBuilder.create().texOffs(146, 63).addBox(-8.5F, -7.5F, -4.5F, 17, 15, 9),
                PartPose.offsetAndRotation(0, -0.8F, -15, -10 * RAD, 0, 0));
        chest.addOrReplaceChild("heart", CubeListBuilder.create().texOffs(204, 149).addBox(-4, -4, -1.5F, 8, 8, 3),
                PartPose.offsetAndRotation(0, -0.2F, -19.7F, -10 * RAD, 0, 0));
        chest.addOrReplaceChild("pectoral_l", CubeListBuilder.create().texOffs(178, 149).mirror().addBox(-3, -5.5F, -3, 6, 11, 6),
                PartPose.offsetAndRotation(6.25F, -0.3F, -17.1F, -13 * RAD, -12 * RAD, -24 * RAD));
        chest.addOrReplaceChild("scute_l", CubeListBuilder.create().texOffs(184, 107).mirror().addBox(-2, -4, -7, 4, 8, 14),
                PartPose.offsetAndRotation(8.6F, -5.4F, -2, -16 * RAD, 6 * RAD, -18 * RAD));
        chest.addOrReplaceChild("pectoral_r", CubeListBuilder.create().texOffs(178, 149).addBox(-3, -5.5F, -3, 6, 11, 6),
                PartPose.offsetAndRotation(-6.25F, -0.3F, -17.1F, -13 * RAD, 12 * RAD, 24 * RAD));
        chest.addOrReplaceChild("scute_r", CubeListBuilder.create().texOffs(184, 107).addBox(-2, -4, -7, 4, 8, 14),
                PartPose.offsetAndRotation(-8.6F, -5.4F, -2, -16 * RAD, -6 * RAD, 18 * RAD));
        chest.addOrReplaceChild("back_0", CubeListBuilder.create().texOffs(184, 89).addBox(-7.5F, -2.5F, -5.5F, 15, 5, 11),
                PartPose.offsetAndRotation(0, -11.1F, -10.9F, -8 * RAD, 0, 0));
        var neck = chest.addOrReplaceChild("neck", CubeListBuilder.create(), PartPose.offset(0, -3, -13));
        neck.addOrReplaceChild("neck_base", CubeListBuilder.create().texOffs(84, 0).addBox(-7, -7, -10, 14, 14, 20),
                PartPose.offsetAndRotation(0, -4, -7.6F, -28 * RAD, 0, 0));
        neck.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(50, 89).addBox(-8, -8, -3, 16, 16, 6, new CubeDeformation(-0.0625F, 0, 0)),
                PartPose.offsetAndRotation(0, -5.2F, -10.3F, -28 * RAD, 0, 0));
        neck.addOrReplaceChild("cervical_l", CubeListBuilder.create().texOffs(228, 107).mirror().addBox(-2, -5, -5, 4, 10, 10),
                PartPose.offsetAndRotation(7.05F, -6.1F, -7.2F, 13 * RAD, 9 * RAD, -13 * RAD));
        neck.addOrReplaceChild("cervical_r", CubeListBuilder.create().texOffs(228, 107).addBox(-2, -5, -5, 4, 10, 10),
                PartPose.offsetAndRotation(-7.05F, -6.1F, -7.2F, 13 * RAD, -9 * RAD, 13 * RAD));

        var head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(84, 36).addBox(-8, -6.5F, -13, 16, 12, 14)
                .texOffs(0, 70).addBox(-6, -0.15F, -21.75F, 12, 5, 11)
                .texOffs(132, 165).addBox(-6.5F, -0.275F, -23, 13, 5, 4)
                .texOffs(82, 179).addBox(-6, 3.64F, -22.62F, 12, 5, 0, front)
                .texOffs(45, 169).addBox(5.91F, 2.98F, -22.4F, 0, 6, 11, side)
                .texOffs(45, 169).addBox(-5.91F, 2.98F, -22.4F, 0, 6, 11, side),
                PartPose.offsetAndRotation(0, -8.5F, -14, 8 * RAD, 0, 0));
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(0, 170).addBox(-4, -2, -5.5F, 8, 4, 11),
                PartPose.offsetAndRotation(0, -5.3F, -8.3F, -13 * RAD, 0, 0));
        head.addOrReplaceChild("forehead_star", CubeListBuilder.create().texOffs(185, 168).addBox(-2.5F, -2.5F, -1, 5, 5, 2),
                PartPose.offsetAndRotation(0, -4.75F, -13.35F, -16 * RAD, 0, 0));
        head.addOrReplaceChild("brow_l", CubeListBuilder.create().texOffs(222, 0).mirror().addBox(-3, -1.5F, -5.5F, 6, 3, 11),
                PartPose.offsetAndRotation(6.5F, -3.65F, -9.5F, -9 * RAD, -7 * RAD, -23 * RAD));
        head.addOrReplaceChild("cheek_l", CubeListBuilder.create().texOffs(228, 129).mirror().addBox(-2, -3, -5, 4, 6, 10),
                PartPose.offsetAndRotation(8, 0.9F, -4.3F, -10 * RAD, 16 * RAD, 8 * RAD));
        head.addOrReplaceChild("ear_fin_l", CubeListBuilder.create().texOffs(98, 152).addBox(0.55F, -6.3F, -3, 0, 10, 16, side),
                PartPose.offsetAndRotation(9.6F, 0.1F, -3, 0, 39 * RAD, 13 * RAD));
        head.addOrReplaceChild("whisker_l", CubeListBuilder.create().texOffs(203, 143).addBox(0.32F, -5.4F, -1.5F, 0, 10, 21, side),
                PartPose.offsetAndRotation(6.08F, 3.5F, -19, 0, 32 * RAD, 0));
        head.addOrReplaceChild("brow_r", CubeListBuilder.create().texOffs(222, 0).addBox(-3, -1.5F, -5.5F, 6, 3, 11),
                PartPose.offsetAndRotation(-6.5F, -3.65F, -9.5F, -9 * RAD, 7 * RAD, 23 * RAD));
        head.addOrReplaceChild("cheek_r", CubeListBuilder.create().texOffs(228, 129).addBox(-2, -3, -5, 4, 6, 10),
                PartPose.offsetAndRotation(-8, 0.9F, -4.3F, -10 * RAD, -16 * RAD, -8 * RAD));
        head.addOrReplaceChild("ear_fin_r", CubeListBuilder.create().texOffs(98, 152).addBox(-0.55F, -6.3F, -3, 0, 10, 16, side),
                PartPose.offsetAndRotation(-9.6F, 0.1F, -3, 0, -39 * RAD, -13 * RAD));
        head.addOrReplaceChild("whisker_r", CubeListBuilder.create().texOffs(203, 143).addBox(-0.32F, -5.4F, -1.5F, 0, 10, 21, side),
                PartPose.offsetAndRotation(-6.08F, 3.5F, -19, 0, -32 * RAD, 0));
        var jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 114).addBox(-5.5F, 0.35F, -15.5F, 11, 3, 16)
                .texOffs(160, 144).addBox(0, 1.8F, -10, 0, 7, 8, side)
                .texOffs(239, 156).addBox(5.57F, -2.5F, -12.5F, 0, 6, 8, side)
                .texOffs(239, 156).addBox(-5.57F, -2.5F, -12.5F, 0, 6, 8, side),
                PartPose.offsetAndRotation(0, 4.5F, -7, 5 * RAD, 0, 0));
        jaw.addOrReplaceChild("chin", CubeListBuilder.create().texOffs(132, 152).addBox(-4, -1, -4.5F, 8, 2, 9),
                PartPose.offsetAndRotation(0, 2.9F, -8.7F, -5 * RAD, 0, 0));
        var hornL = head.addOrReplaceChild("horn_l", CubeListBuilder.create()
                .texOffs(186, 144).addBox(0, -14.5F, 4.5F, 0, 13, 18, side),
                PartPose.offsetAndRotation(6, -4.5F, -4, 0, 36 * RAD, 0));
        hornL.addOrReplaceChild("antler_base_l", CubeListBuilder.create().texOffs(56, 133).mirror().addBox(-2.5F, -2.5F, -6.5F, 5, 5, 13),
                PartPose.offsetAndRotation(0, -2.8F, 4, 31 * RAD, 0, 0));
        hornL.addOrReplaceChild("antler_ring_l", CubeListBuilder.create().texOffs(94, 168).mirror().addBox(-3, -3, -1.5F, 6, 6, 3),
                PartPose.offsetAndRotation(0, -2.2F, 2.9F, 31 * RAD, 0, 0));
        hornL.addOrReplaceChild("antler_lance_l", CubeListBuilder.create().texOffs(156, 176).mirror().addBox(-2.5F, -8, 0, 5, 16, 0, horizontal),
                PartPose.offsetAndRotation(0, -8.1F, 13, 128 * RAD, 0, 0));
        var hornR = head.addOrReplaceChild("horn_r", CubeListBuilder.create()
                .texOffs(186, 144).addBox(0, -14.5F, 4.5F, 0, 13, 18, side),
                PartPose.offsetAndRotation(-6, -4.5F, -4, 0, -36 * RAD, 0));
        hornR.addOrReplaceChild("antler_base_r", CubeListBuilder.create().texOffs(56, 133).addBox(-2.5F, -2.5F, -6.5F, 5, 5, 13),
                PartPose.offsetAndRotation(0, -2.8F, 4, 31 * RAD, 0, 0));
        hornR.addOrReplaceChild("antler_ring_r", CubeListBuilder.create().texOffs(94, 168).addBox(-3, -3, -1.5F, 6, 6, 3),
                PartPose.offsetAndRotation(0, -2.2F, 2.9F, 31 * RAD, 0, 0));
        hornR.addOrReplaceChild("antler_lance_r", CubeListBuilder.create().texOffs(156, 176).addBox(-2.5F, -8, 0, 5, 16, 0, horizontal),
                PartPose.offsetAndRotation(0, -8.1F, 13, 128 * RAD, 0, 0));

        var shoulderL = chest.addOrReplaceChild("shoulder_l", CubeListBuilder.create(), PartPose.offset(11.8F, -2, -12.5F));
        shoulderL.addOrReplaceChild("upper_arm_l", CubeListBuilder.create().texOffs(220, 32).mirror().addBox(-4.5F, -7, -4.5F, 9, 14, 9),
                PartPose.offsetAndRotation(0.6F, 3.7F, 2.1F, 26 * RAD, 0, -8 * RAD));
        shoulderL.addOrReplaceChild("pauldron_l", CubeListBuilder.create().texOffs(48, 64).mirror().addBox(-5.5F, -5, -6.5F, 11, 10, 13),
                PartPose.offsetAndRotation(1.1F, -2.1F, 0.4F, -15 * RAD, 0, -12 * RAD));
        shoulderL.addOrReplaceChild("spauldron_l", CubeListBuilder.create().texOffs(94, 149).mirror().addBox(-3.5F, -3, -5.5F, 7, 6, 11),
                PartPose.offsetAndRotation(2.85F, -5.4F, 3.5F, 21 * RAD, 12 * RAD, -13 * RAD));
        shoulderL.addOrReplaceChild("shoulder_fin_l", CubeListBuilder.create().texOffs(153, 153).addBox(0.85F, -8.4F, -2.8F, 0, 11, 15, side),
                PartPose.offsetAndRotation(3.2F, -7, 4.5F, 0, 16 * RAD, 22 * RAD));
        var forearmL = shoulderL.addOrReplaceChild("forearm_l", CubeListBuilder.create(), PartPose.offset(1.65F, 8, 4));
        forearmL.addOrReplaceChild("radius_l", CubeListBuilder.create().texOffs(48, 40).mirror().addBox(-4, -6, -4.5F, 8, 12, 9),
                PartPose.offsetAndRotation(0.75F, 3.15F, -2.9F, -21 * RAD, 0, -6 * RAD));
        forearmL.addOrReplaceChild("bracer_l", CubeListBuilder.create().texOffs(56, 113).mirror().addBox(-4.5F, -4, -5, 9, 8, 10),
                PartPose.offsetAndRotation(1.1F, 3, -2.95F, -21 * RAD, 0, -6 * RAD));
        forearmL.addOrReplaceChild("spur_l", CubeListBuilder.create().texOffs(34, 144).addBox(0, -4, -5, 0, 8, 10, side),
                PartPose.offsetAndRotation(2.15F, -1, 4.1F, 0, 10 * RAD, 8 * RAD));
        var forepawL = forearmL.addOrReplaceChild("forepaw_l", CubeListBuilder.create()
                .texOffs(184, 131).mirror().addBox(-4.9F, -0.75F, -7.85F, 10, 5, 11).mirror(false)
                .texOffs(131, 124).addBox(-3.4F, 1.18F, -10.45F, 0, 3, 5, side)
                .texOffs(131, 124).addBox(0.1F, 1.18F, -11.21F, 0, 3, 5, side)
                .texOffs(131, 124).addBox(3.6F, 1.18F, -10.45F, 0, 3, 5, side),
                PartPose.offset(1.25F, 7.75F, -4.8F));
        forepawL.addOrReplaceChild("front_claws_l", CubeListBuilder.create().texOffs(135, 185).mirror().addBox(-5.5F, -3.5F, 0, 11, 7, 0, horizontal),
                PartPose.offsetAndRotation(0.1F, 2.33F, -8.2F, 121 * RAD, 0, 0));

        var shoulderR = chest.addOrReplaceChild("shoulder_r", CubeListBuilder.create(), PartPose.offset(-11.8F, -2, -12.5F));
        shoulderR.addOrReplaceChild("upper_arm_r", CubeListBuilder.create().texOffs(220, 32).addBox(-4.5F, -7, -4.5F, 9, 14, 9),
                PartPose.offsetAndRotation(-0.6F, 3.7F, 2.1F, 26 * RAD, 0, 8 * RAD));
        shoulderR.addOrReplaceChild("pauldron_r", CubeListBuilder.create().texOffs(48, 64).addBox(-5.5F, -5, -6.5F, 11, 10, 13),
                PartPose.offsetAndRotation(-1.1F, -2.1F, 0.4F, -15 * RAD, 0, 12 * RAD));
        shoulderR.addOrReplaceChild("spauldron_r", CubeListBuilder.create().texOffs(94, 149).addBox(-3.5F, -3, -5.5F, 7, 6, 11),
                PartPose.offsetAndRotation(-2.85F, -5.4F, 3.5F, 21 * RAD, -12 * RAD, 13 * RAD));
        shoulderR.addOrReplaceChild("shoulder_fin_r", CubeListBuilder.create().texOffs(153, 153).addBox(-0.85F, -8.4F, -2.8F, 0, 11, 15, side),
                PartPose.offsetAndRotation(-3.2F, -7, 4.5F, 0, -16 * RAD, -22 * RAD));
        var forearmR = shoulderR.addOrReplaceChild("forearm_r", CubeListBuilder.create(), PartPose.offset(-1.65F, 8, 4));
        forearmR.addOrReplaceChild("radius_r", CubeListBuilder.create().texOffs(48, 40).addBox(-4, -6, -4.5F, 8, 12, 9),
                PartPose.offsetAndRotation(-0.75F, 3.15F, -2.9F, -21 * RAD, 0, 6 * RAD));
        forearmR.addOrReplaceChild("bracer_r", CubeListBuilder.create().texOffs(56, 113).addBox(-4.5F, -4, -5, 9, 8, 10),
                PartPose.offsetAndRotation(-1.1F, 3, -2.95F, -21 * RAD, 0, 6 * RAD));
        forearmR.addOrReplaceChild("spur_r", CubeListBuilder.create().texOffs(34, 144).addBox(0, -4, -5, 0, 8, 10, side),
                PartPose.offsetAndRotation(-2.15F, -1, 4.1F, 0, -10 * RAD, -8 * RAD));
        var forepawR = forearmR.addOrReplaceChild("forepaw_r", CubeListBuilder.create()
                .texOffs(184, 131).addBox(-5.1F, -0.75F, -7.85F, 10, 5, 11)
                .texOffs(131, 124).addBox(3.4F, 1.18F, -10.45F, 0, 3, 5, side)
                .texOffs(131, 124).addBox(-0.1F, 1.18F, -11.21F, 0, 3, 5, side)
                .texOffs(131, 124).addBox(-3.6F, 1.18F, -10.45F, 0, 3, 5, side),
                PartPose.offset(-1.25F, 7.75F, -4.8F));
        forepawR.addOrReplaceChild("front_claws_r", CubeListBuilder.create().texOffs(135, 185).addBox(-5.5F, -3.5F, 0, 11, 7, 0, horizontal),
                PartPose.offsetAndRotation(-0.1F, 2.33F, -8.2F, 121 * RAD, 0, 0));

        var hips = body.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(228, 162).addBox(0, -15.8F, -4, 0, 11, 14, side),
                PartPose.offset(0, 0, 7));
        hips.addOrReplaceChild("rump", CubeListBuilder.create().texOffs(154, 32).addBox(-8.5F, -7, -7.5F, 17, 14, 15),
                PartPose.offsetAndRotation(0, 0.9F, 6.5F, -6 * RAD, 0, 0));
        hips.addOrReplaceChild("hip_scute_l", CubeListBuilder.create().texOffs(146, 111).mirror().addBox(-2.5F, -4, -6.5F, 5, 8, 13),
                PartPose.offsetAndRotation(7.5F, -4.15F, 4, -19 * RAD, 4 * RAD, -20 * RAD));
        hips.addOrReplaceChild("hip_scute_r", CubeListBuilder.create().texOffs(146, 111).addBox(-2.5F, -4, -6.5F, 5, 8, 13),
                PartPose.offsetAndRotation(-7.5F, -4.15F, 4, -19 * RAD, -4 * RAD, 20 * RAD));
        hips.addOrReplaceChild("back_2", CubeListBuilder.create().texOffs(96, 111).addBox(-6.5F, -2.5F, -5.5F, 13, 5, 11),
                PartPose.offsetAndRotation(0, -6.1F, -1, -13 * RAD, 0, 0));
        hips.addOrReplaceChild("back_3", CubeListBuilder.create().texOffs(0, 154).addBox(-6, -2.5F, -4.5F, 12, 5, 9),
                PartPose.offsetAndRotation(0, -5.4F, 8, -16 * RAD, 0, 0));
        var thighL = hips.addOrReplaceChild("thigh_l", CubeListBuilder.create(), PartPose.offset(9.1F, -0.6F, 6.7F));
        thighL.addOrReplaceChild("thigh_base_l", CubeListBuilder.create().texOffs(0, 40).mirror().addBox(-5, -7.5F, -6.5F, 10, 15, 13),
                PartPose.offsetAndRotation(0.9F, 3.5F, -2.7F, -27 * RAD, -5 * RAD, -5 * RAD));
        thighL.addOrReplaceChild("haunch_l", CubeListBuilder.create().texOffs(98, 64).mirror().addBox(-5, -5, -6, 10, 10, 12),
                PartPose.offsetAndRotation(2, -0.05F, -0.7F, -19 * RAD, 0, -11 * RAD));
        var shinL = thighL.addOrReplaceChild("shin_l", CubeListBuilder.create(), PartPose.offset(2.1F, 7.9F, -5.2F));
        shinL.addOrReplaceChild("hock_l", CubeListBuilder.create().texOffs(98, 88).mirror().addBox(-3.5F, -4, -6.5F, 7, 8, 13),
                PartPose.offsetAndRotation(0.7F, 2.7F, 4.5F, -25 * RAD, -4 * RAD, 0));
        shinL.addOrReplaceChild("ankle_l", CubeListBuilder.create().texOffs(228, 147).mirror().addBox(-3.5F, -4, -3.5F, 7, 8, 7),
                PartPose.offsetAndRotation(0.45F, 5.7F, 7.7F, 5 * RAD, 0, 0));
        var hindpawL = shinL.addOrReplaceChild("hindpaw_l", CubeListBuilder.create()
                .texOffs(136, 134).mirror().addBox(-4.45F, -1.1F, -8.05F, 9, 5, 11).mirror(false)
                .texOffs(131, 124).addBox(-2.95F, 0.83F, -10.55F, 0, 3, 5, side)
                .texOffs(131, 124).addBox(0.05F, 0.83F, -11.31F, 0, 3, 5, side)
                .texOffs(131, 124).addBox(3.05F, 0.83F, -10.55F, 0, 3, 5, side),
                PartPose.offset(0.5F, 6.8F, 7.2F));
        hindpawL.addOrReplaceChild("hind_claws_l", CubeListBuilder.create().texOffs(60, 172).mirror().addBox(-5, -3.5F, 0, 10, 7, 0, horizontal),
                PartPose.offsetAndRotation(0.05F, 1.98F, -8.3F, 121 * RAD, 0, 0));
        var thighR = hips.addOrReplaceChild("thigh_r", CubeListBuilder.create(), PartPose.offset(-9.1F, -0.6F, 6.7F));
        thighR.addOrReplaceChild("thigh_base_r", CubeListBuilder.create().texOffs(0, 40).addBox(-5, -7.5F, -6.5F, 10, 15, 13),
                PartPose.offsetAndRotation(-0.9F, 3.5F, -2.7F, -27 * RAD, 5 * RAD, 5 * RAD));
        thighR.addOrReplaceChild("haunch_r", CubeListBuilder.create().texOffs(98, 64).addBox(-5, -5, -6, 10, 10, 12),
                PartPose.offsetAndRotation(-2, -0.05F, -0.7F, -19 * RAD, 0, 11 * RAD));
        var shinR = thighR.addOrReplaceChild("shin_r", CubeListBuilder.create(), PartPose.offset(-2.1F, 7.9F, -5.2F));
        shinR.addOrReplaceChild("hock_r", CubeListBuilder.create().texOffs(98, 88).addBox(-3.5F, -4, -6.5F, 7, 8, 13),
                PartPose.offsetAndRotation(-0.7F, 2.7F, 4.5F, -25 * RAD, 4 * RAD, 0));
        shinR.addOrReplaceChild("ankle_r", CubeListBuilder.create().texOffs(228, 147).addBox(-3.5F, -4, -3.5F, 7, 8, 7),
                PartPose.offsetAndRotation(-0.45F, 5.7F, 7.7F, 5 * RAD, 0, 0));
        var hindpawR = shinR.addOrReplaceChild("hindpaw_r", CubeListBuilder.create()
                .texOffs(136, 134).addBox(-4.55F, -1.1F, -8.05F, 9, 5, 11)
                .texOffs(131, 124).addBox(2.95F, 0.83F, -10.55F, 0, 3, 5, side)
                .texOffs(131, 124).addBox(-0.05F, 0.83F, -11.31F, 0, 3, 5, side)
                .texOffs(131, 124).addBox(-3.05F, 0.83F, -10.55F, 0, 3, 5, side),
                PartPose.offset(-0.5F, 6.8F, 7.2F));
        hindpawR.addOrReplaceChild("hind_claws_r", CubeListBuilder.create().texOffs(60, 172).addBox(-5, -3.5F, 0, 10, 7, 0, horizontal),
                PartPose.offsetAndRotation(-0.05F, 1.98F, -8.3F, 121 * RAD, 0, 0));

        var tail1 = hips.addOrReplaceChild("tail_1", CubeListBuilder.create()
                .texOffs(200, 63).addBox(-6.5F, -5.5F, -0.4F, 13, 11, 13)
                .texOffs(120, 164).addBox(0, -11.5F, 0.76F, 0, 8, 12, side),
                PartPose.offsetAndRotation(0, 0.4F, 10, -14 * RAD, -5 * RAD, 0));
        var tail2 = tail1.addOrReplaceChild("tail_2", CubeListBuilder.create()
                .texOffs(0, 89).addBox(-5, -4.5F, -0.4F, 10, 9, 14)
                .texOffs(133, 163).addBox(0, -10, 0.78F, 0, 7, 13, side),
                PartPose.offsetAndRotation(0, 0, 12, -7 * RAD, -9 * RAD, 0));
        var tail3 = tail2.addOrReplaceChild("tail_3", CubeListBuilder.create()
                .texOffs(140, 89).addBox(-4, -3.5F, -0.4F, 8, 7, 13)
                .texOffs(44, 160).addBox(0, -8.5F, 0.76F, 0, 6, 12, side),
                PartPose.offsetAndRotation(0, 0, 13, 5 * RAD, -9 * RAD, 0));
        var tail4 = tail3.addOrReplaceChild("tail_4", CubeListBuilder.create()
                .texOffs(96, 129).addBox(-3, -2.5F, -0.4F, 6, 5, 13),
                PartPose.offsetAndRotation(0, 0, 12, 10 * RAD, -9 * RAD, 0));
        var tail5 = tail4.addOrReplaceChild("tail_5", CubeListBuilder.create()
                .texOffs(222, 16).addBox(-2.5F, -2, -0.4F, 5, 4, 10)
                .texOffs(208, 160).addBox(0, -6.6F, 7, 0, 12, 16, side),
                PartPose.offsetAndRotation(0, 0, 12, 12 * RAD, -6 * RAD, 0));
        tail5.addOrReplaceChild("terminal", CubeListBuilder.create().texOffs(56, 153).addBox(-4, -3.5F, -5, 8, 7, 10),
                PartPose.offsetAndRotation(0, 0, 7, 9 * RAD, 0, 0));
        tail5.addOrReplaceChild("tail_leaf", CubeListBuilder.create().texOffs(26, 170).addBox(-7, -7.5F, 0, 14, 15, 0, horizontal),
                PartPose.offsetAndRotation(0, 0, 14, 90 * RAD, 0, 0));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(StarsilverDrake drake, float stride, float amount, float age, float yaw, float pitch) {
        float partial = age - drake.tickCount;
        DrakeSkill move = drake.isAlive() && !drake.isNoAi() ? drake.skill() : IDLE;
        pose(move, drake.elapsed(partial), stride, amount, age, yaw, pitch);
        if (move != IDLE) {
            root.yRot += Mth.wrapDegrees(drake.aim() - Mth.rotLerp(partial, drake.yBodyRotO, drake.yBodyRot)) * RAD;
        }
    }

    private static float ease(float t, float a, float b) {
        float u = ramp(t, a, b);
        return u * u * (3 - 2 * u);
    }

    void pose(DrakeSkill move, float t, float stride, float amount, float age, float yaw, float pitch) {
        for (ModelPart part : parts) part.resetPose();
        float hit = move.hit;
        float rest = move == IDLE ? 1 : 1 - ease(t, 0, 3) + ease(t, move.duration - 4, move.duration);
        float gait = Math.min(1, amount * 1.7F) * rest;
        float step = stride * 0.64F;
        float breathing = Mth.sin(age * 0.115F) * rest;
        float tilt = 0, push = 0, lift = 0, reach = 0, curl = 0;
        float drop = 0.38F * breathing + 0.62F * gait * Mth.cos(2 * step);
        neck.yRot += Mth.clamp(yaw, -48, 48) * 0.42F * RAD * rest;
        head.yRot += neck.yRot;
        head.xRot += (Mth.clamp(pitch, -24, 22) * rest * 0.58F + 2 * breathing) * RAD;
        jaw.xRot += (2 + 2 * breathing) * RAD * rest;
        switch (move) {
            case BITE -> {
                float pull = ease(t, 0, 4) - ease(t, 5, hit);
                float snap = ease(t, 5, hit) - ease(t, hit + 2, move.duration);
                float clamp = ease(t, hit - 1, hit) - ease(t, hit + 1, hit + 4);
                tilt = -5 * pull + 5 * snap;
                push = -3.3F * pull + 6.4F * snap;
                neck.xRot += (-14 * pull + 10 * snap) * RAD;
                head.xRot += (-12 * pull + 7 * clamp) * RAD;
                head.zRot += (12 * pull - 8 * snap) * RAD;
                jaw.xRot += (42 * (ease(t, 0, 4) - ease(t, hit - 1, hit)) - 5 * clamp) * RAD;
                reach = 5 * snap;
                curl = 4 * pull - 3 * snap;
            }
            case SWEEP -> {
                float brace = ease(t, 0, 6) - ease(t, hit, hit + 3);
                float whip = ease(t, hit - 2, hit) - ease(t, hit + SPIN_TICKS, move.duration);
                root.yRot += spin(t) * RAD;
                drop += 2.5F * brace - 1.2F * whip;
                neck.yRot += (26 * brace - 19 * whip) * RAD;
                head.zRot -= 15 * whip * RAD;
                jaw.xRot += 16 * whip * RAD;
                lift = 3.5F * whip;
                for (int i = 0; i < tail.length; i++) {
                    var bone = tail[i];
                    bone.yRot = bone.yRot * (1 - whip) - RAD * (13 - i) * brace * (1 - whip);
                    bone.xRot = Mth.lerp(whip, bone.xRot, (i == 0 ? -9 : 0) * RAD);
                }
            }
            case SPIRES -> {
                float crouch = ease(t, 0, 3) - ease(t, 3, 6);
                float rear = ease(t, 3, 9) - ease(t, hit - 3, hit);
                float crush = ease(t, hit - 2, hit) - ease(t, hit + 2, hit + 8);
                float kick = ease(t, hit + 2, hit + 4) - ease(t, hit + 4, hit + 9);
                tilt = 4 * crouch - 25 * rear + 7 * crush - 4 * kick;
                push = -2 * rear + 3.8F * crush;
                drop += 2 * crouch + 2.3F * crush;
                lift = 15 * rear;
                reach = 6 * rear + 4 * crush;
                neck.xRot += (7 * rear + 9 * crush - 6 * kick) * RAD;
                head.xRot += (9 * rear - 5 * crush) * RAD;
                jaw.xRot += (24 * rear + 6 * crush) * RAD;
                curl = 5 * rear - 3 * crush;
            }
            case BREATH -> {
                float load = ease(t, 0, 8) - ease(t, hit - 2, hit);
                float fire = ease(t, hit - 2, hit) - ease(t, hit + 6, move.duration);
                float recoil = ease(t, hit, hit + 1.5F) - ease(t, hit + 2, hit + 6);
                tilt = -5 * load + 2 * fire;
                drop += 1.8F * load + 1.4F * fire;
                push = -3 * load + 2 * fire - 4 * recoil;
                neck.xRot += (-11 * load - 2 * fire - 3 * recoil) * RAD;
                head.xRot += (17 * load - 11 * fire) * RAD;
                jaw.xRot += (14 * load + 31 * fire) * RAD;
                curl = -4 * load + 5 * recoil;
            }
            case STARFALL -> {
                float gather = ease(t, 0, 5) - ease(t, 5, 8);
                float roar = ease(t, 5, 8) - ease(t, hit - 3, hit);
                float slam = ease(t, hit - 3, hit) - ease(t, hit + 2, hit + 8);
                float echo = ease(t, hit + 3, hit + FALL_DELAY) - ease(t, hit + FALL_DELAY + 1, move.duration);
                tilt = 4 * gather - 18 * roar + 6 * slam;
                drop += 2 * gather + 1.5F * slam;
                lift = 9 * roar;
                reach = 4 * roar + 2 * slam;
                neck.xRot += (12 * gather - 24 * roar + 8 * slam) * RAD;
                head.xRot += (-14 * roar + 9 * echo) * RAD;
                jaw.xRot += (40 * roar + 14 * echo) * RAD;
                curl = 6 * roar - 3 * slam;
            }
        }
        // 以髋关节为支点抬起前身，后腿保持着地。
        body.xRot += tilt * RAD;
        float sin = Mth.sin(body.xRot), cos = Mth.cos(body.xRot);
        body.y += drop + 7 * sin;
        body.z += 7 * (1 - cos) - push;
        hips.xRot -= body.xRot;
        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.103F - i * 0.6F) * (3 + gait * 2) * RAD * rest;
            tail[i].xRot += (curl * (i == 0 ? 1 : -0.3F) + breathing * 0.7F) * RAD;
        }
        for (int i = 0; i < 2; i++) {
            float sign = i == 0 ? 1 : -1;
            float swing = sign * Mth.cos(step) * 5.5F * gait;
            float foot = sign * Mth.sin(step) * 3.6F * gait;
            float dy = 15.75F - drop - lift - Math.max(0, foot);
            float dz = -0.8F - reach + push + swing;
            // 将足端目标逆变换到肩部局部坐标，再解两段腿骨。
            solveLeg(shoulder[i], forearm[i], forepaw[i],
                    (dy - 2) * cos + (dz - 23.5F) * sin + 2,
                    (dz - 23.5F) * cos - (dy - 2) * sin + 23.5F, body.xRot, -1);
            solveLeg(thigh[i], shin[i], hindpaw[i], 14.7F - drop - Math.max(0, -foot),
                    2 + push - swing, 0, 1);
        }
    }

    private static void solveLeg(ModelPart upper, ModelPart lower, ModelPart paw, float y, float z, float tilt, int bend) {
        double a = Math.hypot(lower.y, lower.z), b = Math.hypot(paw.y, paw.z);
        double joint = bend * Math.acos(Mth.clamp((y * y + z * z - a * a - b * b) / (2 * a * b), -1, 1));
        double angle = Math.atan2(z, y) - Math.atan2(b * Math.sin(joint), a + b * Math.cos(joint));
        upper.xRot = (float) (angle - Math.atan2(lower.z, lower.y));
        lower.xRot = (float) (angle + joint - Math.atan2(paw.z, paw.y)) - upper.xRot;
        paw.xRot = -tilt - upper.xRot - lower.xRot;
    }
}
