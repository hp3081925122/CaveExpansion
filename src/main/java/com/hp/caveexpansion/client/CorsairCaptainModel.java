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

final class CorsairCaptainModel extends HierarchicalModel<SeaChampion> {
    private final ModelPart root, head, plume, claw, pincer, sword, cape;
    private final ModelPart[] boots = new ModelPart[2];

    CorsairCaptainModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        plume = head.getChild("plume");
        claw = root.getChild("claw");
        pincer = claw.getChild("pincer");
        sword = root.getChild("sword");
        cape = root.getChild("cape");
        for (int i = 0; i < 2; i++) boots[i] = root.getChild("boot" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -8, -5, 10, 9, 8)
                .texOffs(36, 0).addBox(-5.5F, -11, -5, 11, 5, 9)
                .texOffs(76, 0).addBox(-8, -7.5F, -7, 16, 1, 13)
                .texOffs(80, 15).addBox(-8, -12.8F, -7.12F, 16, 7, 0, EnumSet.of(Direction.NORTH))
                .texOffs(96, 15).addBox(-5, -2.4F, -5.6F, 10, 7, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offset(0, 1, -0.65F));
        head.addOrReplaceChild("plume", CubeListBuilder.create().texOffs(106, 15)
                .addBox(-1, -10, 0, 9, 12, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(4.2F, -9, 0));
        root.addOrReplaceChild("frock", CubeListBuilder.create()
                .texOffs(0, 18).addBox(-5, -1, -3.5F, 10, 14, 7)
                .texOffs(34, 18).addBox(-5.5F, 7, -4, 11, 3, 8), PartPose.offset(0, 1, 0));
        root.addOrReplaceChild("cape", CubeListBuilder.create().texOffs(0, 40)
                .addBox(-6, 0, 0, 12, 18, 1), PartPose.offset(0, 1, 3.6F));
        var claw = root.addOrReplaceChild("claw", CubeListBuilder.create()
                .texOffs(34, 30).addBox(-2.5F, -2, -2.5F, 5, 10, 5)
                .texOffs(54, 30).addBox(-3, 6, -4, 6, 7, 7)
                .texOffs(80, 30).addBox(-3.4F, 11, -3.5F, 3, 6, 4), PartPose.offset(7.5F, 2.2F, 0));
        claw.addOrReplaceChild("pincer", CubeListBuilder.create().texOffs(94, 30)
                .addBox(-1, 0, -2, 3, 7, 4), PartPose.offset(1, 10, -1.8F));
        root.addOrReplaceChild("sword", CubeListBuilder.create()
                .texOffs(28, 46).addBox(-2, -1.8F, -2, 4, 13, 5)
                .texOffs(48, 46).addBox(-2.5F, -2.5F, -2.5F, 5, 4, 6)
                .texOffs(70, 46).addBox(-0.5F, 8, -7, 1, 2, 9)
                .texOffs(90, 46).addBox(-2.5F, 6, -5, 5, 6, 1)
                .texOffs(102, 32).addBox(0, -4, -22, 0, 16, 18, EnumSet.of(Direction.WEST)), PartPose.offset(-7, 2.3F, 0));
        root.addOrReplaceChild("boot0", CubeListBuilder.create().texOffs(0, 62)
                .addBox(-2, -1, -2.5F, 4, 12, 5), PartPose.offset(2.5F, 13, 0));
        root.addOrReplaceChild("boot1", CubeListBuilder.create().texOffs(18, 62)
                .addBox(-2, -1, -2.5F, 4, 6, 5).texOffs(36, 62)
                .addBox(-1, 5, -1, 2, 6, 2), PartPose.offset(-2.5F, 13, 0));
        return LayerDefinition.create(mesh, 144, 80);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(SeaChampion mob, float stride, float amount, float age, float yaw, float pitch) {
        TideMove move = mob.move();
        float t = mob.elapsed() + (age - mob.tickCount);
        float wind = Mth.clamp(t / Math.max(1, move.wind), 0, 1);
        float follow = Mth.clamp((t - move.wind) / Math.max(3, move.duration), 0, 1);
        float ease = 1 - Mth.clamp((t - move.wind - move.duration) / Math.max(1, move.recovery), 0, 1);
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.72F, 0.72F);
        head.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.38F, 0.45F);
        boots[0].xRot = Mth.cos(stride * 0.65F) * amount * 0.79F;
        boots[1].xRot = -boots[0].xRot;
        plume.zRot = Mth.sin(age * 0.12F) * 0.09F + boots[0].xRot * 0.12F;
        cape.xRot = 0.21F + Mth.sin(age * 0.1F) * 0.06F + amount * 0.37F;
        float slash = move == TideMove.SABER || move == TideMove.CROSSCUT ? wind * ease : 0;
        float charge = move == TideMove.BOARD ? wind * ease : 0;
        float call = move == TideMove.BROADSIDE ? wind * ease : 0;
        sword.xRot = -0.1F + slash * Mth.lerp(follow, -1.31F, 0.54F) - 0.22F * charge;
        sword.yRot = 0.33F + slash * Mth.lerp(follow, 0.52F, -1.23F) - charge * 0.33F;
        sword.zRot = 0.19F + 0.4F * slash;
        sword.z = -2.8F * charge;
        claw.xRot = -0.43F - call * 0.89F + 0.14F * boots[1].xRot;
        claw.zRot = -0.19F - 0.21F * call;
        pincer.zRot = -0.15F - call * (0.36F + 0.15F * Mth.sin(t * 0.91F));
    }
}
