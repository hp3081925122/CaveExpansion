package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.SeaChampion;
import com.hp.caveexpansion.entity.TideMove;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class LostNavigatorModel extends HierarchicalModel<SeaChampion> {
    private final ModelPart root, heart, mask, meridian, orbit, needle;
    private final ModelPart[] sleeves = new ModelPart[2], tablets = new ModelPart[4];

    LostNavigatorModel(ModelPart root) {
        this.root = root;
        heart = root.getChild("heart");
        mask = heart.getChild("mask");
        meridian = heart.getChild("meridian");
        orbit = heart.getChild("orbit");
        needle = heart.getChild("needle");
        for (int i = 0; i < 2; i++) sleeves[i] = heart.getChild("sleeve" + i);
        for (int i = 0; i < 4; i++) tablets[i] = heart.getChild("tablet" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("heart", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -5, -4, 10, 11, 8)
                .texOffs(36, 0).addBox(-6.5F, -5, -5, 13, 3, 10)
                .texOffs(0, 19).addBox(-3, -2, -5.5F, 6, 6, 3)
                .texOffs(20, 19).addBox(-4, 6.5F, -3, 8, 6, 6)
                .texOffs(48, 19).addBox(-2, 12.5F, -2, 4, 4, 4), PartPose.offset(0, 4, 0));
        body.addOrReplaceChild("mask", CubeListBuilder.create()
                .texOffs(0, 32).addBox(-4.5F, -9, -4, 9, 9, 8)
                .texOffs(34, 32).addBox(-5, -10, -4.5F, 10, 3, 9)
                .texOffs(72, 32).addBox(-6, -7, -5, 12, 10, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offset(0, -6, 0));
        body.addOrReplaceChild("meridian", CubeListBuilder.create()
                .texOffs(0, 76).addBox(-25, -25, 0, 50, 50, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(0, -2, 6));
        body.addOrReplaceChild("orbit", CubeListBuilder.create()
                .texOffs(51, 76).addBox(-20, -20, 0, 40, 40, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(0, -2, 4));
        body.addOrReplaceChild("needle", CubeListBuilder.create()
                .texOffs(91, 72).addBox(-2, -15, -1, 4, 30, 2)
                .texOffs(104, 72).addBox(-3, -3, -1.5F, 6, 6, 3), PartPose.offset(0, -2, 7));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            body.addOrReplaceChild("sleeve" + i, CubeListBuilder.create().texOffs(0, 50).mirror(i != 0)
                    .addBox(-3, -3, -3, 6, 6, 6)
                    .texOffs(24, 50).addBox(-2, 4, -2, 4, 7, 4)
                    .texOffs(40, 50).addBox(-3, 10, -3, 6, 6, 6)
                    .texOffs(64, 50).addBox(-1.5F, 15, -1.5F, 3, 7, 3),
                    PartPose.offset(10 * side, -2, -0.5F));
        }
        for (int i = 0; i < 4; i++) {
            body.addOrReplaceChild("tablet" + i, CubeListBuilder.create().texOffs(78, 50)
                    .addBox(-1.5F, -4, -1, 3, 8, 2).texOffs(88, 50)
                    .addBox(-1, -2, -1.5F, 2, 4, 1), PartPose.ZERO);
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(SeaChampion mob, float stride, float amount, float age, float yaw, float pitch) {
        TideMove move = mob.move();
        float t = mob.elapsed() + (age - mob.tickCount);
        float wind = Mth.clamp(t / Math.max(1, move.wind), 0, 1);
        float follow = Mth.clamp((t - move.wind) / Math.max(3, move.duration), 0, 1);
        float ease = 1 - Mth.clamp((t - move.wind - move.duration) / Math.max(1, move.recovery), 0, 1);
        float rise = move == TideMove.WAKE || move == TideMove.CHANGE ? 1 - wind : 0;
        float charge = move == TideMove.COMPASS || move == TideMove.METEORS ? wind * ease : 0;
        float align = move == TideMove.MERIDIAN || move == TideMove.ECLIPSE ? wind * ease : 0;
        float spin = align * (Mth.PI + follow * Mth.PI);
        heart.y = 4 + Mth.sin(age * Mth.TWO_PI / 80) * 0.57F;
        heart.xScale = heart.yScale = heart.zScale = 1 - 0.27F * rise;
        mask.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.35F, 0.43F) - 0.23F * align;
        mask.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.64F, 0.64F);
        meridian.zRot = age * 0.018F + spin;
        orbit.zRot = -age * 0.031F - spin;
        orbit.xRot = 0.11F * Mth.sin(age * 0.044F);
        needle.zRot = -age * 0.061F;
        for (int i = 0; i < tablets.length; i++) {
            float angle = age * 0.035F + Mth.HALF_PI * i;
            float radius = 16 + 4.8F * align;
            tablets[i].x = radius * Mth.cos(angle);
            tablets[i].z = radius * Mth.sin(angle);
            tablets[i].yRot = -angle + Mth.HALF_PI;
            tablets[i].y = -2 + 2 * Mth.sin(age * 0.12F + i);
        }
        for (int i = 0; i < 2; i++) {
            sleeves[i].zRot = (i == 0 ? -1 : 1) * (0.23F + 1.65F * charge + 0.95F * align);
            sleeves[i].xRot = -0.34F - (move == TideMove.ASTROLABE ? wind * ease * 1.27F : 0);
        }
    }
}
