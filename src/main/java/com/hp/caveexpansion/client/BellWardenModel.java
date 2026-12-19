package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.SeaChampion;
import com.hp.caveexpansion.entity.TideMove;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

final class BellWardenModel extends HierarchicalModel<SeaChampion> {
    private final ModelPart root, bell, clapper, arch;
    private final ModelPart[] arms = new ModelPart[2], palms = new ModelPart[2], feet = new ModelPart[2];

    BellWardenModel(ModelPart root) {
        this.root = root;
        bell = root.getChild("bell");
        arch = root.getChild("arch");
        clapper = bell.getChild("clapper");
        for (int i = 0; i < 2; i++) {
            arms[i] = root.getChild("arm" + i);
            palms[i] = arms[i].getChild("palm");
            feet[i] = root.getChild("foot" + i);
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("arch", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-12, -2, -2.5F, 24, 4, 5)
                .texOffs(58, 0).addBox(-4, -5, -2, 8, 3, 4)
                .texOffs(82, 0).addBox(-2, 1, -1.5F, 4, 5, 3), PartPose.offset(0, -5.5F, 0));
        var shell = root.addOrReplaceChild("bell", CubeListBuilder.create()
                .texOffs(0, 10).addBox(-6, 1, -6, 12, 9, 12)
                .texOffs(48, 10).addBox(-7, 8, -7, 14, 5, 14)
                .texOffs(0, 31).addBox(-8, 13, -8, 16, 3, 16), PartPose.offset(0, -3.5F, 0));
        shell.addOrReplaceChild("clapper", CubeListBuilder.create()
                .texOffs(96, 0).addBox(-1.5F, 0, -1.5F, 3, 7, 3)
                .texOffs(64, 31).addBox(-2.5F, 5, -2.5F, 5, 4, 5), PartPose.offset(0, 13, -3.8F));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            var arm = root.addOrReplaceChild("arm" + i, CubeListBuilder.create().texOffs(88, 30).mirror(i != 0)
                    .addBox(-2, -1, -2, 4, 12, 4)
                    .texOffs(64, 42).addBox(-3.5F, -2, -3.5F, 7, 6, 7), PartPose.offset(10.7F * side, -3.8F, 0));
            arm.addOrReplaceChild("palm", CubeListBuilder.create().texOffs(0, 51).mirror(i != 0)
                    .addBox(-4.5F, 0, -5, 9, 10, 10).texOffs(38, 51)
                    .addBox(-3, 2, -6.5F, 6, 6, 2), PartPose.offset(0, 9.5F, -0.65F));
            root.addOrReplaceChild("foot" + i, CubeListBuilder.create().texOffs(54, 56).mirror(i != 0)
                    .addBox(-2.5F, -2, -2.5F, 5, 11, 5).texOffs(92, 52)
                    .addBox(-3.5F, 7, -5, 7, 5, 9), PartPose.offset(4.4F * side, 12, 1));
        }
        return LayerDefinition.create(mesh, 128, 80);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(SeaChampion mob, float stride, float amount, float age, float yaw, float pitch) {
        TideMove move = mob.move();
        float t = mob.elapsed() + (age - mob.tickCount);
        float wind = Mth.clamp(t / Math.max(1, move.wind), 0, 1);
        float follow = Mth.clamp((t - move.wind) / Math.max(3, move.duration), 0, 1);
        float ease = 1 - Mth.clamp((t - move.wind - move.duration) / Math.max(1, move.recovery), 0, 1);
        float swing = move == TideMove.TOLL || move == TideMove.RETURN_TOLL ? wind * ease : 0;
        float smash = move == TideMove.HAMMER || move == TideMove.CLAPPER ? wind * ease : 0;
        float step = Mth.cos(stride * 0.56F) * amount;
        bell.zRot = Mth.sin(t * Mth.TWO_PI / 23) * swing * 0.34F;
        bell.xRot = step * 0.04F + smash * 0.14F;
        arch.zRot = step * 0.045F;
        clapper.zRot = -1.73F * bell.zRot;
        clapper.xRot = -bell.xRot + Mth.sin(age * 0.09F) * 0.12F;
        for (int i = 0; i < 2; i++) {
            float sign = i == 0 ? 1 : -1;
            feet[i].xRot = sign * step * 0.64F;
            arms[i].zRot = -sign * (0.14F + swing * 0.44F + smash * 0.16F);
            arms[i].xRot = -0.15F + smash * Mth.lerp(follow, -1.76F, 0.13F) - sign * step * 0.21F;
            palms[i].xRot = -arms[i].xRot * 0.36F;
        }
    }
}
