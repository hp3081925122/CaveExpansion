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
    private final ModelPart root, body, chest, hips, neck, head, jaw;
    private final ModelPart[] parts, tail = new ModelPart[5], horn = new ModelPart[2];
    private final ModelPart[] shoulder = new ModelPart[2], forearm = new ModelPart[2], forepaw = new ModelPart[2];
    private final ModelPart[] thigh = new ModelPart[2], shin = new ModelPart[2], hindpaw = new ModelPart[2];

    StarsilverDrakeModel(ModelPart root) {
        this.root = root;
        parts = root.getAllParts().toArray(ModelPart[]::new);
        body = root.getChild("root").getChild("body");
        hips = body.getChild("hips");
        chest = body.getChild("chest");
        neck = chest.getChild("neck");
        head = neck.getChild("head");
        jaw = head.getChild("jaw");
        for (int i = 0; i < 2; i++) {
            String suffix = i == 0 ? "_l" : "_r";
            horn[i] = head.getChild("horn" + suffix);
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
        // 以贴图像素数展开各面，再沿三轴补回原尺寸，保持骨骼、外轮廓和动作不变。
        var mesh = new MeshDefinition();
        var side = EnumSet.of(Direction.EAST);
        var front = EnumSet.of(Direction.NORTH);
        // 爪片、角刃和尾翼用单面展开，绕局部横轴旋转九十度以保留原始纹理方向。
        var horizontal = EnumSet.of(Direction.SOUTH);
        var root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(), PartPose.offset(0, 24, 0));
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(19, 98).addBox(-2.5F, -1.3F, 0, 5, 4, 6, new CubeDeformation(5.5F, 4.5F, 5.5F))
                .texOffs(-11, -11).addBox(0, -19.6F, -8, 0, 13, 11, side),
                PartPose.offset(0, -18, 4));
        body.addOrReplaceChild("back_1", CubeListBuilder.create().texOffs(0, 26).addBox(-5.5F, -2, -4.5F, 11, 4, 9, new CubeDeformation(1.9375F, 0.5F, 1.5F)),
                PartPose.offsetAndRotation(0, -8, -4.1F, -18 * RAD, 0, 0));

        var chest = body.addOrReplaceChild("chest", CubeListBuilder.create()
                .texOffs(87, 96).addBox(-2.5F, -2, -9, 5, 4, 6, new CubeDeformation(7, 6, 8))
                .texOffs(94, 50).addBox(0, -23.5F, -21, 0, 15, 17, side),
                PartPose.offset(0, 0, -4));
        chest.addOrReplaceChild("breast", CubeListBuilder.create().texOffs(94, 116).addBox(-3, -3, -1.5F, 6, 6, 3, new CubeDeformation(5.5F, 4.5F, 3)),
                PartPose.offsetAndRotation(0, -0.8F, -15, -10 * RAD, 0, 0));
        chest.addOrReplaceChild("heart", CubeListBuilder.create().texOffs(106, 105).addBox(-4, -4, -1.5F, 8, 8, 3),
                PartPose.offsetAndRotation(0, -0.2F, -19.7F, -10 * RAD, 0, 0));
        chest.addOrReplaceChild("pectoral_l", CubeListBuilder.create().texOffs(77, 0).mirror().addBox(-2, -3.5F, -2, 4, 7, 4, new CubeDeformation(1, 2, 1)),
                PartPose.offsetAndRotation(6.25F, -0.3F, -17.1F, -13 * RAD, -12 * RAD, -24 * RAD));
        chest.addOrReplaceChild("scute_l", CubeListBuilder.create().texOffs(0, 82).mirror().addBox(-1, -2.5F, -4, 2, 5, 8, new CubeDeformation(1, 1.5F, 3)),
                PartPose.offsetAndRotation(8.6F, -5.4F, -2, -16 * RAD, 6 * RAD, -18 * RAD));
        chest.addOrReplaceChild("pectoral_r", CubeListBuilder.create().texOffs(77, 0).addBox(-2, -3.5F, -2, 4, 7, 4, new CubeDeformation(1, 2, 1)),
                PartPose.offsetAndRotation(-6.25F, -0.3F, -17.1F, -13 * RAD, 12 * RAD, 24 * RAD));
        chest.addOrReplaceChild("scute_r", CubeListBuilder.create().texOffs(0, 82).addBox(-1, -2.5F, -4, 2, 5, 8, new CubeDeformation(1, 1.5F, 3)),
                PartPose.offsetAndRotation(-8.6F, -5.4F, -2, -16 * RAD, -6 * RAD, 18 * RAD));
        chest.addOrReplaceChild("back_0", CubeListBuilder.create().texOffs(71, 73).addBox(-5.5F, -2, -4, 11, 4, 8, new CubeDeformation(2, 0.5F, 1.5F)),
                PartPose.offsetAndRotation(0, -11.1F, -10.9F, -8 * RAD, 0, 0));
        var neck = chest.addOrReplaceChild("neck", CubeListBuilder.create(), PartPose.offset(0, -3, -13));
        neck.addOrReplaceChild("neck_base", CubeListBuilder.create().texOffs(32, 30).addBox(-3.5F, -3.5F, -5, 7, 7, 10, new CubeDeformation(3.5F, 3.5F, 5)),
                PartPose.offsetAndRotation(0, -4, -7.6F, -28 * RAD, 0, 0));
        neck.addOrReplaceChild("collar", CubeListBuilder.create().texOffs(44, 47).addBox(-4.5F, -4.5F, -2, 9, 9, 4, new CubeDeformation(3.4375F, 3.5F, 1)),
                PartPose.offsetAndRotation(0, -5.2F, -10.3F, -28 * RAD, 0, 0));
        neck.addOrReplaceChild("cervical_l", CubeListBuilder.create().texOffs(110, 34).mirror().addBox(-1, -3, -3, 2, 6, 6, new CubeDeformation(1, 2, 2)),
                PartPose.offsetAndRotation(7.05F, -6.1F, -7.2F, 13 * RAD, 9 * RAD, -13 * RAD));
        neck.addOrReplaceChild("cervical_r", CubeListBuilder.create().texOffs(110, 34).addBox(-1, -3, -3, 2, 6, 6, new CubeDeformation(1, 2, 2)),
                PartPose.offsetAndRotation(-7.05F, -6.1F, -7.2F, 13 * RAD, -9 * RAD, 13 * RAD));

        var head = neck.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8, -6.5F, -13, 16, 12, 14)
                .texOffs(82, 0).addBox(-6, -0.15F, -21.75F, 12, 5, 11)
                .texOffs(35, 95).addBox(-6.5F, -0.275F, -23, 13, 5, 4)
                .texOffs(94, 52).addBox(-6, 3.64F, -22.62F, 12, 5, 0, front)
                .texOffs(-11, 45).addBox(5.91F, 2.98F, -22.4F, 0, 6, 11, side)
                .texOffs(-11, 45).addBox(-5.91F, 2.98F, -22.4F, 0, 6, 11, side),
                PartPose.offsetAndRotation(0, -8.5F, -14, 8 * RAD, 0, 0));
        head.addOrReplaceChild("crown", CubeListBuilder.create().texOffs(49, 15).addBox(-4, -2, -5.5F, 8, 4, 11),
                PartPose.offsetAndRotation(0, -5.3F, -8.3F, -13 * RAD, 0, 0));
        head.addOrReplaceChild("forehead_star", CubeListBuilder.create().texOffs(72, 61).addBox(-2.5F, -2.5F, -1, 5, 5, 2),
                PartPose.offsetAndRotation(0, -4.75F, -13.35F, -16 * RAD, 0, 0));
        head.addOrReplaceChild("brow_l", CubeListBuilder.create().texOffs(0, 56).mirror().addBox(-3, -1.5F, -5.5F, 6, 3, 11),
                PartPose.offsetAndRotation(6.5F, -3.65F, -9.5F, -9 * RAD, -7 * RAD, -23 * RAD));
        head.addOrReplaceChild("cheek_l", CubeListBuilder.create().texOffs(26, 50).mirror().addBox(-2, -3, -5, 4, 6, 10),
                PartPose.offsetAndRotation(8, 0.9F, -4.3F, -10 * RAD, 16 * RAD, 8 * RAD));
        head.addOrReplaceChild("ear_fin_l", CubeListBuilder.create().texOffs(-16, 90).addBox(0.55F, -6.3F, -3, 0, 10, 16, side),
                PartPose.offsetAndRotation(9.6F, 0.1F, -3, 0, 39 * RAD, 13 * RAD));
        head.addOrReplaceChild("whisker_l", CubeListBuilder.create().texOffs(20, 83).addBox(0.32F, -5.4F, -1.5F, 0, 10, 21, side),
                PartPose.offsetAndRotation(6.08F, 3.5F, -19, 0, 32 * RAD, 0));
        head.addOrReplaceChild("brow_r", CubeListBuilder.create().texOffs(0, 56).addBox(-3, -1.5F, -5.5F, 6, 3, 11),
                PartPose.offsetAndRotation(-6.5F, -3.65F, -9.5F, -9 * RAD, 7 * RAD, 23 * RAD));
        head.addOrReplaceChild("cheek_r", CubeListBuilder.create().texOffs(26, 50).addBox(-2, -3, -5, 4, 6, 10),
                PartPose.offsetAndRotation(-8, 0.9F, -4.3F, -10 * RAD, -16 * RAD, -8 * RAD));
        head.addOrReplaceChild("ear_fin_r", CubeListBuilder.create().texOffs(-16, 90).addBox(-0.55F, -6.3F, -3, 0, 10, 16, side),
                PartPose.offsetAndRotation(-9.6F, 0.1F, -3, 0, -39 * RAD, -13 * RAD));
        head.addOrReplaceChild("whisker_r", CubeListBuilder.create().texOffs(20, 83).addBox(-0.32F, -5.4F, -1.5F, 0, 10, 21, side),
                PartPose.offsetAndRotation(-6.08F, 3.5F, -19, 0, -32 * RAD, 0));
        var jaw = head.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(24, 72).addBox(-3.5F, 0.85F, -12.5F, 7, 2, 10, new CubeDeformation(2, 0.5F, 3))
                .texOffs(110, 8).addBox(0, 1.8F, -10, 0, 7, 8, side)
                .texOffs(-8, 18).addBox(5.57F, -2.5F, -12.5F, 0, 6, 8, side)
                .texOffs(-8, 18).addBox(-5.57F, -2.5F, -12.5F, 0, 6, 8, side),
                PartPose.offsetAndRotation(0, 4.5F, -7, 5 * RAD, 0, 0));
        jaw.addOrReplaceChild("chin", CubeListBuilder.create().texOffs(42, 114).addBox(-2.5F, -1, -2.5F, 5, 2, 5, new CubeDeformation(1.5F, 0, 2)),
                PartPose.offsetAndRotation(0, 2.9F, -8.7F, -5 * RAD, 0, 0));
        var hornL = head.addOrReplaceChild("horn_l", CubeListBuilder.create()
                .texOffs(92, 74).addBox(0, -14.5F, 4.5F, 0, 13, 18, side),
                PartPose.offsetAndRotation(6, -4.5F, -4, 0, 36 * RAD, 0));
        hornL.addOrReplaceChild("antler_base_l", CubeListBuilder.create().texOffs(87, 34).mirror().addBox(-2.5F, -2.5F, -6.5F, 5, 5, 13),
                PartPose.offsetAndRotation(0, -2.8F, 4, 31 * RAD, 0, 0));
        hornL.addOrReplaceChild("antler_ring_l", CubeListBuilder.create().texOffs(56, 30).mirror().addBox(-3, -3, -1.5F, 6, 6, 3),
                PartPose.offsetAndRotation(0, -2.2F, 2.9F, 31 * RAD, 0, 0));
        hornL.addOrReplaceChild("antler_lance_l", CubeListBuilder.create().texOffs(11, 108).mirror().addBox(-2.5F, -8, 0, 5, 16, 0, horizontal),
                PartPose.offsetAndRotation(0, -8.1F, 13, 128 * RAD, 0, 0));
        var hornR = head.addOrReplaceChild("horn_r", CubeListBuilder.create()
                .texOffs(92, 74).addBox(0, -14.5F, 4.5F, 0, 13, 18, side),
                PartPose.offsetAndRotation(-6, -4.5F, -4, 0, -36 * RAD, 0));
        hornR.addOrReplaceChild("antler_base_r", CubeListBuilder.create().texOffs(87, 34).addBox(-2.5F, -2.5F, -6.5F, 5, 5, 13),
                PartPose.offsetAndRotation(0, -2.8F, 4, 31 * RAD, 0, 0));
        hornR.addOrReplaceChild("antler_ring_r", CubeListBuilder.create().texOffs(56, 30).addBox(-3, -3, -1.5F, 6, 6, 3),
                PartPose.offsetAndRotation(0, -2.2F, 2.9F, 31 * RAD, 0, 0));
        hornR.addOrReplaceChild("antler_lance_r", CubeListBuilder.create().texOffs(11, 108).addBox(-2.5F, -8, 0, 5, 16, 0, horizontal),
                PartPose.offsetAndRotation(0, -8.1F, 13, 128 * RAD, 0, 0));

        var shoulderL = chest.addOrReplaceChild("shoulder_l", CubeListBuilder.create(), PartPose.offset(11.8F, -2, -12.5F));
        shoulderL.addOrReplaceChild("upper_arm_l", CubeListBuilder.create().texOffs(0, 95).mirror().addBox(-2, -3.5F, -2, 4, 7, 4, new CubeDeformation(2.5F, 3.5F, 2.5F)),
                PartPose.offsetAndRotation(0.6F, 3.7F, 2.1F, 26 * RAD, 0, -8 * RAD));
        shoulderL.addOrReplaceChild("pauldron_l", CubeListBuilder.create().texOffs(90, 16).mirror().addBox(-4.5F, -4, -5, 9, 8, 10, new CubeDeformation(1, 1, 1.5F)),
                PartPose.offsetAndRotation(1.1F, -2.1F, 0.4F, -15 * RAD, 0, -12 * RAD));
        shoulderL.addOrReplaceChild("spauldron_l", CubeListBuilder.create().texOffs(72, 99).mirror().addBox(-2, -2, -3.5F, 4, 4, 7, new CubeDeformation(1.5F, 1, 2)),
                PartPose.offsetAndRotation(2.85F, -5.4F, 3.5F, 21 * RAD, 12 * RAD, -13 * RAD));
        shoulderL.addOrReplaceChild("shoulder_fin_l", CubeListBuilder.create().texOffs(-15, 101).addBox(0.85F, -8.4F, -2.8F, 0, 11, 15, side),
                PartPose.offsetAndRotation(3.2F, -7, 4.5F, 0, 16 * RAD, 22 * RAD));
        var forearmL = shoulderL.addOrReplaceChild("forearm_l", CubeListBuilder.create(), PartPose.offset(1.65F, 8, 4));
        forearmL.addOrReplaceChild("radius_l", CubeListBuilder.create().texOffs(90, 106).mirror().addBox(-2, -3, -2, 4, 6, 4, new CubeDeformation(2, 3, 2.5F)),
                PartPose.offsetAndRotation(0.75F, 3.15F, -2.9F, -21 * RAD, 0, -6 * RAD));
        forearmL.addOrReplaceChild("bracer_l", CubeListBuilder.create().texOffs(46, 0).mirror().addBox(-3.5F, -3, -3.5F, 7, 6, 7, new CubeDeformation(1, 1, 1.5F)),
                PartPose.offsetAndRotation(1.1F, 3, -2.95F, -21 * RAD, 0, -6 * RAD));
        forearmL.addOrReplaceChild("spur_l", CubeListBuilder.create().texOffs(107, -10).addBox(0, -4, -5, 0, 8, 10, side),
                PartPose.offsetAndRotation(2.15F, -1, 4.1F, 0, 10 * RAD, 8 * RAD));
        var forepawL = forearmL.addOrReplaceChild("forepaw_l", CubeListBuilder.create()
                .texOffs(102, 82).mirror().addBox(-2.9F, 0.25F, -5.85F, 6, 3, 7, new CubeDeformation(2, 1, 2)).mirror(false)
                .texOffs(41, -5).addBox(-3.4F, 1.18F, -10.45F, 0, 3, 5, side)
                .texOffs(41, -5).addBox(0.1F, 1.18F, -11.21F, 0, 3, 5, side)
                .texOffs(41, -5).addBox(3.6F, 1.18F, -10.45F, 0, 3, 5, side),
                PartPose.offset(1.25F, 7.75F, -4.8F));
        forepawL.addOrReplaceChild("front_claws_l", CubeListBuilder.create().texOffs(20, 26).mirror().addBox(-5.5F, -3.5F, 0, 11, 7, 0, horizontal),
                PartPose.offsetAndRotation(0.1F, 2.33F, -8.2F, 121 * RAD, 0, 0));

        var shoulderR = chest.addOrReplaceChild("shoulder_r", CubeListBuilder.create(), PartPose.offset(-11.8F, -2, -12.5F));
        shoulderR.addOrReplaceChild("upper_arm_r", CubeListBuilder.create().texOffs(0, 95).addBox(-2, -3.5F, -2, 4, 7, 4, new CubeDeformation(2.5F, 3.5F, 2.5F)),
                PartPose.offsetAndRotation(-0.6F, 3.7F, 2.1F, 26 * RAD, 0, 8 * RAD));
        shoulderR.addOrReplaceChild("pauldron_r", CubeListBuilder.create().texOffs(90, 16).addBox(-4.5F, -4, -5, 9, 8, 10, new CubeDeformation(1, 1, 1.5F)),
                PartPose.offsetAndRotation(-1.1F, -2.1F, 0.4F, -15 * RAD, 0, 12 * RAD));
        shoulderR.addOrReplaceChild("spauldron_r", CubeListBuilder.create().texOffs(72, 99).addBox(-2, -2, -3.5F, 4, 4, 7, new CubeDeformation(1.5F, 1, 2)),
                PartPose.offsetAndRotation(-2.85F, -5.4F, 3.5F, 21 * RAD, -12 * RAD, 13 * RAD));
        shoulderR.addOrReplaceChild("shoulder_fin_r", CubeListBuilder.create().texOffs(-15, 101).addBox(-0.85F, -8.4F, -2.8F, 0, 11, 15, side),
                PartPose.offsetAndRotation(-3.2F, -7, 4.5F, 0, -16 * RAD, -22 * RAD));
        var forearmR = shoulderR.addOrReplaceChild("forearm_r", CubeListBuilder.create(), PartPose.offset(-1.65F, 8, 4));
        forearmR.addOrReplaceChild("radius_r", CubeListBuilder.create().texOffs(90, 106).addBox(-2, -3, -2, 4, 6, 4, new CubeDeformation(2, 3, 2.5F)),
                PartPose.offsetAndRotation(-0.75F, 3.15F, -2.9F, -21 * RAD, 0, 6 * RAD));
        forearmR.addOrReplaceChild("bracer_r", CubeListBuilder.create().texOffs(46, 0).addBox(-3.5F, -3, -3.5F, 7, 6, 7, new CubeDeformation(1, 1, 1.5F)),
                PartPose.offsetAndRotation(-1.1F, 3, -2.95F, -21 * RAD, 0, 6 * RAD));
        forearmR.addOrReplaceChild("spur_r", CubeListBuilder.create().texOffs(107, -10).addBox(0, -4, -5, 0, 8, 10, side),
                PartPose.offsetAndRotation(-2.15F, -1, 4.1F, 0, -10 * RAD, -8 * RAD));
        var forepawR = forearmR.addOrReplaceChild("forepaw_r", CubeListBuilder.create()
                .texOffs(102, 82).addBox(-3.1F, 0.25F, -5.85F, 6, 3, 7, new CubeDeformation(2, 1, 2))
                .texOffs(41, -5).addBox(3.4F, 1.18F, -10.45F, 0, 3, 5, side)
                .texOffs(41, -5).addBox(-0.1F, 1.18F, -11.21F, 0, 3, 5, side)
                .texOffs(41, -5).addBox(-3.6F, 1.18F, -10.45F, 0, 3, 5, side),
                PartPose.offset(-1.25F, 7.75F, -4.8F));
        forepawR.addOrReplaceChild("front_claws_r", CubeListBuilder.create().texOffs(20, 26).addBox(-5.5F, -3.5F, 0, 11, 7, 0, horizontal),
                PartPose.offsetAndRotation(-0.1F, 2.33F, -8.2F, 121 * RAD, 0, 0));

        var hips = body.addOrReplaceChild("hips", CubeListBuilder.create()
                .texOffs(62, 96).addBox(0, -15.8F, -4, 0, 11, 14, side),
                PartPose.offset(0, 0, 7));
        hips.addOrReplaceChild("rump", CubeListBuilder.create().texOffs(78, 16).addBox(-3, -2.5F, -2.5F, 6, 5, 5, new CubeDeformation(5.5F, 4.5F, 5)),
                PartPose.offsetAndRotation(0, 0.9F, 6.5F, -6 * RAD, 0, 0));
        hips.addOrReplaceChild("hip_scute_l", CubeListBuilder.create().texOffs(57, 77).mirror().addBox(-1.5F, -2.5F, -4, 3, 5, 8, new CubeDeformation(1, 1.5F, 2.5F)),
                PartPose.offsetAndRotation(7.5F, -4.15F, 4, -19 * RAD, 4 * RAD, -20 * RAD));
        hips.addOrReplaceChild("hip_scute_r", CubeListBuilder.create().texOffs(57, 77).addBox(-1.5F, -2.5F, -4, 3, 5, 8, new CubeDeformation(1, 1.5F, 2.5F)),
                PartPose.offsetAndRotation(-7.5F, -4.15F, 4, -19 * RAD, -4 * RAD, 20 * RAD));
        hips.addOrReplaceChild("back_2", CubeListBuilder.create().texOffs(0, 70).addBox(-4.5F, -2, -4, 9, 4, 8, new CubeDeformation(2, 0.5F, 1.5F)),
                PartPose.offsetAndRotation(0, -6.1F, -1, -13 * RAD, 0, 0));
        hips.addOrReplaceChild("back_3", CubeListBuilder.create().texOffs(65, 90).addBox(-4, -1.5F, -3, 8, 3, 6, new CubeDeformation(2, 1, 1.5F)),
                PartPose.offsetAndRotation(0, -5.4F, 8, -16 * RAD, 0, 0));
        var thighL = hips.addOrReplaceChild("thigh_l", CubeListBuilder.create(), PartPose.offset(9.1F, -0.6F, 6.7F));
        thighL.addOrReplaceChild("thigh_base_l", CubeListBuilder.create().texOffs(70, 46).mirror().addBox(-2.5F, -4, -3.5F, 5, 8, 7, new CubeDeformation(2.5F, 3.5F, 3)),
                PartPose.offsetAndRotation(0.9F, 3.5F, -2.7F, -27 * RAD, -5 * RAD, -5 * RAD));
        thighL.addOrReplaceChild("haunch_l", CubeListBuilder.create().texOffs(98, 52).mirror().addBox(-3.5F, -3.5F, -4, 7, 7, 8, new CubeDeformation(1.5F, 1.5F, 2)),
                PartPose.offsetAndRotation(2, -0.05F, -0.7F, -19 * RAD, 0, -11 * RAD));
        var shinL = thighL.addOrReplaceChild("shin_l", CubeListBuilder.create(), PartPose.offset(2.1F, 7.9F, -5.2F));
        shinL.addOrReplaceChild("hock_l", CubeListBuilder.create().texOffs(87, 85).mirror().addBox(-2, -2, -3.5F, 4, 4, 7, new CubeDeformation(1.5F, 2, 3)),
                PartPose.offsetAndRotation(0.7F, 2.7F, 4.5F, -25 * RAD, -4 * RAD, 0));
        shinL.addOrReplaceChild("ankle_l", CubeListBuilder.create().texOffs(48, 74).mirror().addBox(-2, -2, -2, 4, 4, 4, new CubeDeformation(1.5F, 2, 1.5F)),
                PartPose.offsetAndRotation(0.45F, 5.7F, 7.7F, 5 * RAD, 0, 0));
        var hindpawL = shinL.addOrReplaceChild("hindpaw_l", CubeListBuilder.create()
                .texOffs(13, 88).mirror().addBox(-2.95F, -0.1F, -6.05F, 6, 3, 7, new CubeDeformation(1.5F, 1, 2)).mirror(false)
                .texOffs(41, -5).addBox(-2.95F, 0.83F, -10.55F, 0, 3, 5, side)
                .texOffs(41, -5).addBox(0.05F, 0.83F, -11.31F, 0, 3, 5, side)
                .texOffs(41, -5).addBox(3.05F, 0.83F, -10.55F, 0, 3, 5, side),
                PartPose.offset(0.5F, 6.8F, 7.2F));
        hindpawL.addOrReplaceChild("hind_claws_l", CubeListBuilder.create().texOffs(57, 0).mirror().addBox(-5, -3.5F, 0, 10, 7, 0, horizontal),
                PartPose.offsetAndRotation(0.05F, 1.98F, -8.3F, 121 * RAD, 0, 0));
        var thighR = hips.addOrReplaceChild("thigh_r", CubeListBuilder.create(), PartPose.offset(-9.1F, -0.6F, 6.7F));
        thighR.addOrReplaceChild("thigh_base_r", CubeListBuilder.create().texOffs(70, 46).addBox(-2.5F, -4, -3.5F, 5, 8, 7, new CubeDeformation(2.5F, 3.5F, 3)),
                PartPose.offsetAndRotation(-0.9F, 3.5F, -2.7F, -27 * RAD, 5 * RAD, 5 * RAD));
        thighR.addOrReplaceChild("haunch_r", CubeListBuilder.create().texOffs(98, 52).addBox(-3.5F, -3.5F, -4, 7, 7, 8, new CubeDeformation(1.5F, 1.5F, 2)),
                PartPose.offsetAndRotation(-2, -0.05F, -0.7F, -19 * RAD, 0, 11 * RAD));
        var shinR = thighR.addOrReplaceChild("shin_r", CubeListBuilder.create(), PartPose.offset(-2.1F, 7.9F, -5.2F));
        shinR.addOrReplaceChild("hock_r", CubeListBuilder.create().texOffs(87, 85).addBox(-2, -2, -3.5F, 4, 4, 7, new CubeDeformation(1.5F, 2, 3)),
                PartPose.offsetAndRotation(-0.7F, 2.7F, 4.5F, -25 * RAD, 4 * RAD, 0));
        shinR.addOrReplaceChild("ankle_r", CubeListBuilder.create().texOffs(48, 74).addBox(-2, -2, -2, 4, 4, 4, new CubeDeformation(1.5F, 2, 1.5F)),
                PartPose.offsetAndRotation(-0.45F, 5.7F, 7.7F, 5 * RAD, 0, 0));
        var hindpawR = shinR.addOrReplaceChild("hindpaw_r", CubeListBuilder.create()
                .texOffs(13, 88).addBox(-3.05F, -0.1F, -6.05F, 6, 3, 7, new CubeDeformation(1.5F, 1, 2))
                .texOffs(41, -5).addBox(2.95F, 0.83F, -10.55F, 0, 3, 5, side)
                .texOffs(41, -5).addBox(-0.05F, 0.83F, -11.31F, 0, 3, 5, side)
                .texOffs(41, -5).addBox(-3.05F, 0.83F, -10.55F, 0, 3, 5, side),
                PartPose.offset(-0.5F, 6.8F, 7.2F));
        hindpawR.addOrReplaceChild("hind_claws_r", CubeListBuilder.create().texOffs(57, 0).addBox(-5, -3.5F, 0, 10, 7, 0, horizontal),
                PartPose.offsetAndRotation(-0.05F, 1.98F, -8.3F, 121 * RAD, 0, 0));

        var tail1 = hips.addOrReplaceChild("tail_1", CubeListBuilder.create()
                .texOffs(0, 39).addBox(-4.5F, -4, 1.6F, 9, 8, 9, new CubeDeformation(2, 1.5F, 2))
                .texOffs(18, 104).addBox(0, -11.5F, 0.76F, 0, 8, 12, side),
                PartPose.offsetAndRotation(0, 0.4F, 10, -14 * RAD, -5 * RAD, 0));
        var tail2 = tail1.addOrReplaceChild("tail_2", CubeListBuilder.create()
                .texOffs(66, 30).addBox(-3.5F, -3, 1.6F, 7, 6, 10, new CubeDeformation(1.5F, 1.5F, 2))
                .texOffs(23, 71).addBox(0, -10, 0.78F, 0, 7, 13, side),
                PartPose.offsetAndRotation(0, 0, 12, -7 * RAD, -9 * RAD, 0));
        var tail3 = tail2.addOrReplaceChild("tail_3", CubeListBuilder.create()
                .texOffs(49, 60).addBox(-3, -2.5F, 1.6F, 6, 5, 9, new CubeDeformation(1, 1, 2))
                .texOffs(22, 54).addBox(0, -8.5F, 0.76F, 0, 6, 12, side),
                PartPose.offsetAndRotation(0, 0, 13, 5 * RAD, -9 * RAD, 0));
        var tail4 = tail3.addOrReplaceChild("tail_4", CubeListBuilder.create()
                .texOffs(41, 84).addBox(-2, -1.5F, 2.1F, 4, 3, 8, new CubeDeformation(1, 1, 2.5F)),
                PartPose.offsetAndRotation(0, 0, 12, 10 * RAD, -9 * RAD, 0));
        var tail5 = tail4.addOrReplaceChild("tail_5", CubeListBuilder.create()
                .texOffs(29, 108).addBox(-1.5F, -1, 1.6F, 3, 2, 6, new CubeDeformation(1, 1, 2))
                .texOffs(96, 100).addBox(0, -6.6F, 7, 0, 12, 16, side),
                PartPose.offsetAndRotation(0, 0, 12, 12 * RAD, -6 * RAD, 0));
        tail5.addOrReplaceChild("terminal", CubeListBuilder.create().texOffs(79, 61).addBox(-3, -2.5F, -3.5F, 6, 5, 7, new CubeDeformation(1, 1, 1.5F)),
                PartPose.offsetAndRotation(0, 0, 7, 9 * RAD, 0, 0));
        tail5.addOrReplaceChild("tail_leaf", CubeListBuilder.create().texOffs(48, 110).addBox(-7, -7.5F, 0, 14, 15, 0, horizontal),
                PartPose.offsetAndRotation(0, 0, 14, 90 * RAD, 0, 0));
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(StarsilverDrake drake, float stride, float amount, float age, float yaw, float pitch) {
        float partial = age - drake.tickCount;
        DrakeSkill move = drake.isAlive() && !drake.isNoAi() ? drake.skill() : IDLE;
        float t = drake.elapsed(partial);
        if (drake.dormant() || drake.waking()) {
            pose(IDLE, t, 0, 0, age, 0, 0, drake.dormant() ? 0 : t);
            return;
        }
        pose(move, t, stride, amount, age, yaw, pitch);
        if (move != IDLE) {
            root.yRot += Mth.wrapDegrees(drake.aim() - Mth.rotLerp(partial, drake.yBodyRotO, drake.yBodyRot)) * RAD;
        }
    }

    private static float ease(float t, float a, float b) {
        float u = ramp(t, a, b);
        return u * u * (3 - 2 * u);
    }

    private static float quadOut(float t, float a, float b) {
        float r = 1 - ramp(t, a, b);
        return 1 - r * r;
    }

    private static float snapOut(float t, float a, float b) {
        float r = 1 - ramp(t, a, b);
        return 1 - r * r * r;
    }

    // 重力加速砸地曲线：初段加速蓄势，末段以最高速度撞击地面产生硬停顿感。
    private static float slamIn(float t, float a, float b) {
        float u = ramp(t, a, b);
        return u * u * (2.25F - 1.25F * u);
    }

    void pose(DrakeSkill move, float t, float stride, float amount, float age, float yaw, float pitch) {
        pose(move, t, stride, amount, age, yaw, pitch, StarsilverDrake.WAKE_TICKS);
    }

    void pose(DrakeSkill move, float t, float stride, float amount, float age, float yaw, float pitch, float wake) {
        for (ModelPart part : parts) part.resetPose();
        float hit = move.hit;
        float rest = move == IDLE ? 1 : 1 - ease(t, 0, 2.5F) + ease(t, move.duration - 3.5F, move.duration);
        float gait = Math.min(1, amount * 1.7F) * rest;
        float step = stride * 0.64F;
        float strideCos = Mth.cos(step), strideSin = Mth.sin(step);
        float breathing = Mth.sin(age * 0.115F) * rest;

        float tilt = 1.8F * gait * Mth.sin(2 * step);
        float push = 0, reach = 0, curl = 0;
        float drop = 0.42F * breathing + 0.78F * gait * Mth.cos(2 * step);
        // 左右前后足的非对称步差、腾空权重与肩部外展角，破除机械镜像感。
        float foreStrideDiff = 0, hindStrideDiff = 0, shoulderSpread = 0;
        float airL = 0, airR = 0, clawPitch = 0, elbowBend = 0;
        float tailWaveAmp = (6.5F + gait * 3.5F) * rest;

        // 待机呼吸与重型爬行巨兽的 S 型脊柱行走联动。
        body.zRot += 3.0F * strideCos * gait * RAD;
        chest.xRot += -1.6F * breathing * RAD;
        chest.yRot += -5.5F * strideCos * gait * RAD;
        chest.zRot += 2.2F * strideCos * gait * RAD;
        hips.yRot += 6.5F * strideCos * gait * RAD;
        hips.zRot += -2.4F * strideCos * gait * RAD;

        float lookYaw = Mth.clamp(yaw, -48, 48) * 0.42F * RAD * rest;
        neck.yRot += lookYaw + 4.2F * strideCos * gait * RAD;
        neck.xRot += (1.6F * breathing - 1.4F * gait * Mth.cos(2 * step)) * RAD;
        head.yRot += lookYaw + 2.6F * strideCos * gait * RAD;
        head.xRot += (Mth.clamp(pitch, -24, 22) * rest * 0.58F + 2.2F * breathing) * RAD;
        head.zRot += -2.4F * strideCos * gait * RAD;
        jaw.xRot += (2 + 2.4F * breathing) * RAD * rest;

        switch (move) {
            case BITE -> {
                // 4.8 刻快速拧身蓄扑 -> 2.2 刻暴起撕咬合颚 -> 3.5 刻咬合甩首顿帧 -> 收身回架。
                float pull = quadOut(t, 0, 4.6F) * (1 - snapOut(t, 4.8F, hit));
                float lunge = snapOut(t, 4.8F, hit) * (1 - ease(t, hit + 3.5F, move.duration));
                float crunch = snapOut(t, hit - 1.4F, hit) * (1 - ease(t, hit + 3.2F, move.duration));
                float rip = Mth.sin(ramp(t, hit, hit + 3.6F) * Mth.PI) * (1 - ease(t, hit + 3.6F, move.duration));

                tilt += -7.5F * pull + 8.5F * lunge;
                drop += 2.2F * pull + 2.8F * lunge;
                push = -6.0F * pull + 11.2F * lunge;
                reach = -1.8F * pull + 5.8F * lunge;
                // 蓄力时右前爪离地后收，扑击时右爪大幅前踏撑地、左爪后蹬形成交叉扑杀。
                airR = 0.72F * pull;
                clawPitch = -26.0F;
                elbowBend = 8.0F;
                foreStrideDiff = -2.5F * pull + 5.4F * lunge;
                hindStrideDiff = 1.8F * pull - 3.2F * lunge;
                shoulderSpread = 8.0F * pull + 11.0F * lunge;

                body.yRot += (9.0F * pull - 8.0F * lunge - 4.0F * rip) * RAD;
                body.zRot += (5.0F * pull - 6.0F * lunge + 5.0F * rip) * RAD;
                chest.xRot += (-6.0F * pull + 7.0F * lunge) * RAD;
                chest.yRot += (11.0F * pull - 12.0F * lunge - 6.0F * rip) * RAD;
                hips.yRot += (-8.0F * pull + 7.0F * lunge) * RAD;

                neck.xRot += (-18.0F * pull + 19.0F * lunge) * RAD;
                neck.yRot += (9.0F * pull - 8.0F * lunge - 8.0F * rip) * RAD;
                head.xRot += (-12.0F * pull + 8.0F * crunch - 5.0F * rip) * RAD;
                head.yRot += (-12.0F * pull + 6.0F * lunge - 10.0F * rip) * RAD;
                head.zRot += (22.0F * pull - 18.0F * lunge - 16.0F * rip) * RAD;
                jaw.xRot += (54.0F * quadOut(t, 0, 4.6F) * (1 - snapOut(t, hit - 1.5F, hit)) - 6.5F * crunch) * RAD;
                curl = 6.0F * pull - 5.0F * lunge;

                for (int i = 0; i < tail.length; i++) {
                    tail[i].yRot += (-7.0F * pull + 9.0F * lunge + 8.0F * rip) * (1 + i * 0.18F) * RAD;
                }
            }
            case SWEEP -> {
                // 深度拧腰盘尾蓄紧弹簧 -> 离心侧倾高速甩尾波 -> 利爪抓地急停与尾尖惯性回抽。
                float brace = quadOut(t, 0, 8.5F) * (1 - snapOut(t, hit - 0.8F, hit + 1.2F));
                float whip = snapOut(t, hit - 0.8F, hit + 1.2F) * (1 - ease(t, hit + SPIN_TICKS, move.duration));
                float spinPhase = ramp(t, hit, hit + SPIN_TICKS);
                float brake = Mth.sin(ramp(t, hit + SPIN_TICKS - 0.5F, move.duration) * Mth.PI);

                root.yRot += spin(t) * RAD;
                tilt += 3.5F * brace - 2.0F * whip + 3.0F * brake;
                drop += 3.2F * brace + 1.4F * whip + 2.2F * brake;
                push = -2.2F * brace + 1.5F * brake;
                foreStrideDiff = -3.8F * brace + 4.6F * whip - 3.0F * brake;
                hindStrideDiff = 3.0F * brace - 3.6F * whip;
                shoulderSpread = 11.0F * brace + 14.0F * whip + 9.0F * brake;

                // 旋转时躯干向内侧压低重心抵抗离心力，前胸先于髋部发力产生脊柱扭矩。
                body.zRot += (-8.0F * brace + 11.5F * whip - 6.5F * brake) * RAD;
                chest.yRot += (-10.0F * brace + 15.0F * whip - 9.0F * brake) * RAD;
                hips.yRot += (-14.0F * brace - 10.0F * whip + 11.0F * brake) * RAD;

                neck.yRot += (28.0F * brace - 22.0F * whip + 12.0F * brake) * RAD;
                neck.xRot += (6.0F * brace - 5.0F * whip) * RAD;
                head.yRot += (14.0F * brace - 10.0F * whip + 6.0F * brake) * RAD;
                head.zRot += (10.0F * brace - 18.0F * whip + 8.0F * brake) * RAD;
                jaw.xRot += (10.0F * brace + 28.0F * whip) * RAD;

                // 破除直棍尾巴：起转时尾段受惯性向后弯折蓄能，中后段沿尾节依次向外猛甩，急停时反向回弹。
                for (int i = 0; i < tail.length; i++) {
                    var bone = tail[i];
                    float lag = Mth.clamp(spinPhase * 1.45F - i * 0.14F, 0, 1);
                    float lashAngle = Mth.lerp(lag * lag, 15.0F + i * 2.5F, -11.0F - i * 2.2F);
                    float brakeLash = Mth.sin((ramp(t, hit + SPIN_TICKS, move.duration) * 1.3F - i * 0.11F) * Mth.PI) * (9.0F + i * 2.8F);
                    float targetYaw = -(16.5F + i * 1.8F) * brace + lashAngle * whip + brakeLash * (1 - whip) * (t >= hit + SPIN_TICKS ? 1 : 0);
                    bone.yRot = bone.yRot * (1 - Math.min(1, brace + whip)) + targetYaw * RAD;
                    bone.xRot = Mth.lerp(whip, bone.xRot, (i == 0 ? -7.0F : 1.5F) * RAD);
                }
            }
            case SPIRES -> {
                // 3 刻蓄蹲 -> 7.5 刻巨兽高耸人立张爪 -> 2.5 刻重力加速轰砸地面 -> 7.5 刻伏地镇压晶刺震颤 -> 沉稳起身。
                float crouch = quadOut(t, 0, 3.0F) * (1 - quadOut(t, 3.0F, 5.5F));
                float rear = quadOut(t, 3.0F, 9.8F) * (1 - slamIn(t, 10.2F, hit));
                float crush = slamIn(t, 10.2F, hit) * (1 - ease(t, hit + 8.0F, move.duration));
                float tremor = (t >= hit && t < hit + 8.5F)
                        ? Mth.sin((t - hit) * Mth.PI) * 0.35F * (1 - ramp(t, hit, hit + 8.5F)) : 0;

                tilt += 6.0F * crouch - 29.0F * rear + 10.5F * crush + 2.5F * tremor;
                push = -2.5F * rear + 5.6F * crush;
                drop += 2.6F * crouch + 4.1F * crush + 0.9F * Math.abs(tremor);
                reach = 7.2F * crush;
                shoulderSpread = 24.0F * rear + 13.0F * crush;

                // 人立阶段双前臂彻底脱离地面锁死，向两侧高举张开巨爪；下砸触地瞬间无缝回归地面 IK 抓地。
                airL = rear;
                airR = rear;
                clawPitch = -24.0F;
                elbowBend = 12.0F;

                chest.xRot += (4.0F * crouch - 8.5F * rear + 6.5F * crush + 2.0F * tremor) * RAD;
                // 人立时收颌俯视目标，既具压迫感又严密遮挡颈圈底面避免穿帮。
                neck.xRot += (6.0F * crouch + 14.0F * rear + 11.0F * crush - 4.0F * tremor) * RAD;
                head.xRot += (11.0F * rear - 12.0F * crush + 4.0F * tremor) * RAD;
                jaw.xRot += (36.0F * rear + 18.0F * crush + 8.0F * Math.abs(tremor)) * RAD;
                curl = 8.0F * rear - 4.5F * crush;
            }
            case BREATH -> {
                // 12.5 刻深吸气扩胸蓄压（末段高频震颤） -> 2.5 刻猛探龙颈喷吐光束 -> 强光束后坐力蹬地抗衡。
                float load = quadOut(t, 0, 11.5F) * (1 - snapOut(t, hit - 2.5F, hit));
                float chargeVib = (t >= 7.5F && t < hit) ? Mth.sin(t * 2.8F) * ramp(t, 7.5F, hit - 1.0F) * (1 - snapOut(t, hit - 2.0F, hit)) : 0;
                float fire = snapOut(t, hit - 2.5F, hit) * (1 - ease(t, hit + 6.5F, move.duration));
                float kick = snapOut(t, hit, hit + 1.4F) * (1 - ease(t, hit + 2.2F, hit + 7.0F));
                float beamRoar = (t >= hit && t < hit + 6.0F) ? Mth.sin((t - hit) * 2.6F) * (1 - ramp(t, hit, hit + 6.0F)) : 0;

                tilt += -11.5F * load + 7.5F * fire - 2.5F * kick;
                drop += 2.2F * load + 3.4F * fire + 0.6F * kick;
                push = -7.6F * load + 6.2F * fire - 4.2F * kick;
                reach = -2.2F * load + 6.4F * fire;
                shoulderSpread = 10.0F * load + 15.0F * fire;

                chest.xRot += (-10.0F * load + 8.5F * fire - 3.0F * kick + 1.5F * chargeVib) * RAD;
                neck.xRot += (-22.0F * load + 18.0F * fire - 5.0F * kick + 2.0F * beamRoar) * RAD;
                neck.yRot += 1.8F * chargeVib * RAD;
                head.xRot += (20.0F * load - 23.0F * fire + 4.0F * kick - 2.2F * beamRoar) * RAD;
                head.zRot += 2.2F * chargeVib * RAD;
                jaw.xRot += (18.0F * load + 52.0F * fire + 5.0F * Math.abs(beamRoar)) * RAD;
                curl = -6.0F * load + 6.5F * fire + 3.0F * kick;

                for (int i = 0; i < 2; i++) {
                    float s = i == 0 ? 1 : -1;
                    horn[i].yRot += s * (-4.0F * load + 5.0F * fire + 1.5F * beamRoar) * RAD;
                }
            }
            case STARFALL -> {
                // 4.5 刻伏地蓄能 -> 11 刻擎天咆哮召星（颈头平顺衔接不露黑颈圈） -> 3.5 刻重砸引爆主星 -> 第 24 刻外圈四星余震怒吼。
                float gather = quadOut(t, 0, 4.5F) * (1 - quadOut(t, 4.5F, 7.5F));
                float roar = quadOut(t, 4.5F, 13.5F) * (1 - slamIn(t, hit - 3.2F, hit));
                float skySweep = Mth.sin(ramp(t, 6.0F, 15.5F) * Mth.PI) * roar;
                float slam = slamIn(t, hit - 3.2F, hit) * (1 - ease(t, hit + FALL_DELAY + 4.0F, move.duration));
                float echo = snapOut(t, hit + FALL_DELAY - 1.8F, hit + FALL_DELAY)
                        * (1 - ease(t, hit + FALL_DELAY + 2.5F, move.duration));

                tilt += 7.5F * gather - 25.0F * roar + 10.0F * slam - 4.5F * echo;
                drop += 3.2F * gather + 4.0F * slam + 0.8F * echo;
                push = -3.5F * gather - 2.0F * roar + 6.2F * slam + 2.4F * echo;
                reach = 6.8F * slam + 1.5F * echo;
                shoulderSpread = 22.0F * roar + 14.0F * slam + 5.0F * echo;

                airL = 0.92F * roar;
                airR = 0.92F * roar;
                clawPitch = -22.0F;
                elbowBend = 14.0F;

                chest.xRot += (5.0F * gather - 10.0F * roar + 6.5F * slam - 6.0F * echo) * RAD;
                chest.yRot += 6.0F * skySweep * RAD;
                // 躯干与前胸已仰起 35 度，颈部略收以使下颌与胸甲自然衔接，不外露颈圈底面。
                neck.xRot += (10.0F * gather + 4.0F * roar + 11.0F * slam - 6.0F * echo) * RAD;
                neck.yRot += 9.0F * skySweep * RAD;
                head.xRot += (-8.0F * roar - 10.0F * slam - 8.0F * echo) * RAD;
                head.zRot += -8.0F * skySweep * RAD;
                jaw.xRot += (46.0F * roar + 14.0F * slam + 36.0F * echo) * RAD;
                curl = 8.5F * roar - 4.5F * slam + 4.0F * echo;

                for (int i = 0; i < 2; i++) {
                    float s = i == 0 ? 1 : -1;
                    horn[i].yRot += s * (6.0F * roar + 4.0F * echo) * RAD;
                }
            }
        }

        // 伏地时盘尾收颈，惊醒时先抬头再撑起前身，四足仍由下方的腿骨解算贴地。
        if (wake < StarsilverDrake.WAKE_TICKS) {
            float sleep = 1 - ease(wake, 1, 9);
            float roar = ease(wake, 2, 7) * (1 - ease(wake, 9, StarsilverDrake.WAKE_TICKS));
            drop += 3.1F * sleep;
            tilt -= 5 * roar;
            reach += 0.8F * sleep;
            shoulderSpread += 4 * sleep;
            neck.xRot += (27 * sleep - 10 * roar) * RAD;
            neck.yRot += 16 * sleep * RAD;
            head.xRot -= (19 * sleep + 7 * roar) * RAD;
            jaw.xRot += (31 * roar - 2 * sleep) * RAD;
            float tailLift = 1 - ease(wake, 6, 14);
            for (int i = 0; i < tail.length; i++) {
                tail[i].yRot += (18 + i * 5) * sleep * RAD;
                tail[i].xRot += (i == 0 ? 6 : -0.5F) * tailLift * RAD;
            }
            tailWaveAmp *= 1 - sleep;
            rest *= 1 - sleep;
        }

        // 以髋关节为支点俯仰躯干，后腿稳固抓地。
        body.xRot += tilt * RAD;
        float totalForePitch = body.xRot + chest.xRot;
        float sin = Mth.sin(body.xRot), cos = Mth.cos(body.xRot);
        body.y += drop + 7 * sin;
        body.z += 7 * (1 - cos) - push;
        hips.xRot -= body.xRot;

        for (int i = 0; i < tail.length; i++) {
            tail[i].yRot += Mth.sin(age * 0.103F - i * 0.6F) * 3.0F * RAD * rest
                    + Mth.sin(step - i * 0.55F) * (tailWaveAmp * (0.75F + i * 0.22F)) * RAD;
            tail[i].xRot += (curl * (i == 0 ? 1 : -0.32F) + breathing * 0.75F) * RAD;
        }

        for (int i = 0; i < 2; i++) {
            float sign = i == 0 ? 1 : -1;
            float swing = sign * strideCos * 5.8F * gait;
            float foot = sign * strideSin * 3.8F * gait;
            float dy = 15.75F - drop - Math.max(0, foot);
            float dz = -0.8F - reach + push + swing + sign * foreStrideDiff;
            // 依次经躯干与前胸两级俯仰逆变换到肩部局部坐标，再解算接地双段腿骨 IK，按腾空权重过渡到张爪姿态。
            float yBody = (dy - 2) * cos + (dz - 23.5F) * sin;
            float zChest = (dz - 23.5F) * cos - (dy - 2) * sin + 11.0F;
            float cosC = Mth.cos(chest.xRot), sinC = Mth.sin(chest.xRot);
            solveLeg(shoulder[i], forearm[i], forepaw[i],
                    yBody * cosC + zChest * sinC + 2.0F,
                    zChest * cosC - yBody * sinC + 12.5F, totalForePitch, -1);
            float air = i == 0 ? airL : airR;
            if (air > 0.001F) {
                shoulder[i].xRot = Mth.lerp(air, shoulder[i].xRot, clawPitch * RAD);
                forearm[i].xRot = Mth.lerp(air, forearm[i].xRot, elbowBend * RAD);
                forepaw[i].xRot = Mth.lerp(air, forepaw[i].xRot, 68.0F * RAD);
                shoulder[i].yRot += sign * (-14.0F * air) * RAD;
            }
            shoulder[i].zRot += -sign * shoulderSpread * RAD;
            forepaw[i].zRot += sign * (shoulderSpread * 0.45F * (1 - air)) * RAD;

            solveLeg(thigh[i], shin[i], hindpaw[i], 14.7F - drop - Math.max(0, -foot),
                    2 + push - swing + sign * hindStrideDiff, 0, 1);
            thigh[i].zRot += -sign * (shoulderSpread * 0.35F) * RAD;
            hindpaw[i].zRot += sign * (shoulderSpread * 0.30F) * RAD;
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
