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

final class ReefCrownModel extends HierarchicalModel<SeaChampion> {
    private final ModelPart root, carapace, crown;
    private final ModelPart[] legs = new ModelPart[8], elbows = new ModelPart[2], claws = new ModelPart[2], eyes = new ModelPart[2];

    ReefCrownModel(ModelPart root) {
        this.root = root;
        carapace = root.getChild("shell");
        crown = carapace.getChild("crown");
        for (int i = 0; i < 8; i++) legs[i] = root.getChild("leg" + i);
        for (int i = 0; i < 2; i++) {
            elbows[i] = root.getChild("elbow" + i);
            eyes[i] = carapace.getChild("eye" + i);
            claws[i] = elbows[i].getChild("claw");
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var shell = root.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-10, -4, -7.5F, 20, 9, 15)
                .texOffs(0, 24).addBox(-8, -7, -6, 16, 4, 13)
                .texOffs(70, 0).addBox(-5, 0, -9, 10, 5, 3), PartPose.offset(0, 13, 0));
        shell.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(60, 24).addBox(-5, -2, -4, 10, 2, 8)
                .texOffs(96, 0).addBox(-3, -6, -3, 6, 5, 6)
                .texOffs(60, 35).addBox(-8, -10, -4, 16, 10, 0, EnumSet.of(Direction.NORTH))
                .texOffs(76, 35).addBox(-8, -9, 3, 16, 9, 0, EnumSet.of(Direction.NORTH))
                .texOffs(98, 28).addBox(-5, -8, -3, 0, 8, 7, EnumSet.of(Direction.WEST))
                .texOffs(98, 28).addBox(5, -8, -3, 0, 8, 7, EnumSet.of(Direction.WEST)), PartPose.offset(0, -6.6F, 0));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            shell.addOrReplaceChild("eye" + i, CubeListBuilder.create().texOffs(98, 11).mirror(i != 0)
                    .addBox(-1, -5, -1, 2, 6, 2).texOffs(108, 12)
                    .addBox(-2, -7, -2.5F, 4, 4, 4), PartPose.offset(6 * side, -2.3F, -6.5F));
            var shoulder = root.addOrReplaceChild("elbow" + i, CubeListBuilder.create()
                    .texOffs(0, 45).mirror(i != 0).addBox(-2.5F, -2.5F, -9, 5, 5, 10)
                    .texOffs(30, 45).addBox(-4, -3.5F, -16, 8, 7, 8)
                    .texOffs(62, 46).addBox(-3.5F, 0, -22, 7, 3, 7), PartPose.offset(8 * side, 13, -3));
            shoulder.addOrReplaceChild("claw", CubeListBuilder.create().texOffs(90, 46)
                    .addBox(-3, -2, -9, 6, 4, 9), PartPose.offset(0, -1.8F, -13));
            for (int j = 0; j < 4; j++) {
                int index = 2 * j + i;
                var knee = root.addOrReplaceChild("leg" + index, CubeListBuilder.create()
                        .texOffs(0, 62).mirror(i != 0).addBox(i == 0 ? -1 : -8, -1, -1.5F, 9, 3, 3),
                        PartPose.offset(side * 8, 15, -4 + 3.25F * j));
                knee.addOrReplaceChild("toe", CubeListBuilder.create().texOffs(24, 62).mirror(i != 0)
                        .addBox(-1.5F, -1, -1.5F, 3, 11, 3), PartPose.offsetAndRotation(7 * side, 0, 0, 0, 0, side * 0.37F));
            }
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
        for (int i = 0; i < 8; i++) {
            float sign = i % 2 == 0 ? 1 : -1;
            float cycle = stride * 0.67F + (i / 2 + i % 2) * Mth.PI;
            legs[i].yRot = sign * (0.61F - i / 2 * 0.44F + Mth.cos(cycle) * amount * 0.21F);
            legs[i].zRot = -sign * (0.04F + Math.max(0, Mth.sin(cycle)) * amount * 0.22F);
        }
        float pinch = move == TideMove.CLAWS || move == TideMove.SHEAR ? wind * ease : 0;
        float call = move == TideMove.CORAL || move == TideMove.REEF_BURST ? wind * ease : 0;
        carapace.zRot = Mth.sin(t * 1.5F) * 0.054F * call;
        crown.y = -6.6F + Mth.sin(age * 0.15F) * 0.11F;
        for (int i = 0; i < 2; i++) {
            float sign = i == 0 ? 1 : -1;
            elbows[i].xRot = 0.11F - 0.5F * pinch * (1 - follow) - call * 0.79F;
            elbows[i].yRot = sign * (-0.38F + pinch * (0.56F * follow - 0.25F));
            claws[i].xRot = -0.18F - 0.66F * pinch * (1 - follow) - 0.24F * call;
            eyes[i].xRot = -0.18F + 0.14F * call;
            eyes[i].yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.47F, 0.47F);
        }
    }
}
