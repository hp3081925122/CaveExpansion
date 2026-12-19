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

final class DirgeLeviathanModel extends HierarchicalModel<SeaChampion> {
    private final ModelPart root, spine, head, jaw, soul, tail, fin;
    private final ModelPart[] flippers = new ModelPart[2], ribs = new ModelPart[8], horns = new ModelPart[2];
    private final ModelPart[] barbels = new ModelPart[2];

    DirgeLeviathanModel(ModelPart root) {
        this.root = root;
        spine = root.getChild("spine");
        head = spine.getChild("head");
        jaw = head.getChild("jaw");
        soul = spine.getChild("soul");
        tail = spine.getChild("tail");
        fin = tail.getChild("fin");
        for (int i = 0; i < 2; i++) {
            flippers[i] = spine.getChild("flipper" + i);
            horns[i] = head.getChild("horn" + i);
            barbels[i] = jaw.getChild("barbel" + i);
        }
        for (int i = 0; i < ribs.length; i++) ribs[i] = spine.getChild("rib" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("spine", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4, -9, -13, 8, 6, 31)
                .texOffs(78, 0).addBox(-5, -4, -11, 10, 9, 24)
                .texOffs(78, 34).addBox(0, -20, -3, 0, 13, 23, EnumSet.of(Direction.WEST)),
                PartPose.offset(0, 10, 10));
        var skull = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-10, -10, -15, 20, 14, 17)
                .texOffs(0, 70).addBox(-8.5F, -7, -24, 17, 9, 10)
                .texOffs(54, 70).addBox(-7, -5, -28, 14, 6, 4)
                .texOffs(92, 72).addBox(-8, 1, -24.1F, 16, 5, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offset(0, 0, -11.4F));
        var chin = skull.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 90).addBox(-8, 0, -21, 16, 4, 21)
                .texOffs(78, 100).addBox(-7, -4, -20.5F, 14, 4, 0, EnumSet.of(Direction.NORTH))
                .texOffs(74, 79).addBox(7, -4, -20, 0, 4, 14, EnumSet.of(Direction.WEST))
                .texOffs(74, 79).addBox(-7, -4, -20, 0, 4, 14, EnumSet.of(Direction.WEST)),
                PartPose.offset(0, 4, -4));
        body.addOrReplaceChild("soul", CubeListBuilder.create().texOffs(104, 36)
                .addBox(-4, -4, -4, 8, 8, 8), PartPose.offset(0, 5, -7));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            skull.addOrReplaceChild("brow" + i, CubeListBuilder.create().texOffs(128, 110).mirror(i != 0)
                    .addBox(-4, -3, -4, 8, 6, 7),
                    PartPose.offsetAndRotation(8.4F * side, -8.4F, -13, 0, -0.28F * side, -0.12F * side));
            chin.addOrReplaceChild("barbel" + i, CubeListBuilder.create().texOffs(160, 108)
                    .addBox(0, -1, -1, 0, 12, 18, EnumSet.of(Direction.WEST)),
                    PartPose.offset(7.8F * side, 2, -17));
            skull.addOrReplaceChild("horn" + i, CubeListBuilder.create().texOffs(146, 0).mirror(i != 0)
                    .addBox(-2.5F, -3, -4, 5, 6, 13)
                    .texOffs(146, 20).addBox(0, -14, 1, 0, 15, 18, EnumSet.of(Direction.WEST)),
                    PartPose.offset(9 * side, -7, -8));
            body.addOrReplaceChild("flipper" + i, CubeListBuilder.create().texOffs(0, 116).mirror(i != 0)
                    .addBox(i == 0 ? -1 : -27, 0, -5, 28, 0, 21, EnumSet.of(Direction.DOWN)),
                    PartPose.offset(side * 8, 1, -6));
            for (int j = 0; j < 4; j++) {
                var rib = body.addOrReplaceChild("rib" + (2 * j + i), CubeListBuilder.create()
                        .texOffs(112, 55).mirror(i != 0).addBox(i == 0 ? -1 : -9, -1.5F, -2, 10, 4, 4),
                        PartPose.offset(side * 3, -6, -7 + j * 5.7F));
                var flank = rib.addOrReplaceChild("flank", CubeListBuilder.create().texOffs(140, 55)
                        .addBox(-1.5F, -1.5F, -2, 3, 12, 4), PartPose.offsetAndRotation(8 * side, 0, 0, 0, 0, side * 0.33F));
                flank.addOrReplaceChild("end", CubeListBuilder.create().texOffs(154, 55)
                        .addBox(-1.5F, -1.2F, -1.5F, 3, 7, 3),
                        PartPose.offsetAndRotation(0, 9.8F, 0, 0, 0, side * 0.8F));
            }
        }
        var tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(100, 82)
                .addBox(-3.5F, -4, -2, 7, 7, 18)
                .texOffs(150, 82).addBox(-2.5F, -3, 14, 5, 5, 10), PartPose.offset(0, -1.5F, 14));
        tail.addOrReplaceChild("fin", CubeListBuilder.create().texOffs(56, 116)
                .addBox(-22, 0, -5, 44, 0, 21, EnumSet.of(Direction.DOWN)), PartPose.offset(0, 0, 23));
        return LayerDefinition.create(mesh, 192, 144);
    }

    @Override public ModelPart root() { return root; }

    // 武器放出的鲸影有独立模型实例，尾鳍比本体摆动得更快。
    void projection(float age) {
        spine.y = 0;
        spine.z = -0.5F;
        spine.zRot = Mth.sin(age * 0.31F) * 0.16F;
        tail.xRot = Mth.sin(age * 0.52F) * 0.39F;
        fin.xRot = Mth.sin(age * 0.52F - 0.9F) * 0.42F;
        jaw.xRot = 0.19F + 0.16F * Mth.cos(age * 0.42F);
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1;
            horns[i].zRot = side * 0.38F;
            flippers[i].zRot = side * (0.17F + 0.23F * Mth.sin(age * 0.35F));
            barbels[i].yRot = side * 0.42F;
        }
    }

    @Override public void setupAnim(SeaChampion mob, float stride, float amount, float age, float yaw, float pitch) {
        TideMove move = mob.move();
        float t = mob.elapsed() + (age - mob.tickCount);
        float wind = Mth.clamp(t / Math.max(1, move.wind), 0, 1);
        float follow = Mth.clamp((t - move.wind) / Math.max(3, move.duration), 0, 1);
        float ease = 1 - Mth.clamp((t - move.wind - move.duration) / Math.max(1, move.recovery), 0, 1);
        float stretch = move == TideMove.MAW || move == TideMove.BREACH ? wind * (1 - follow) * ease : 0;
        float dirge = move == TideMove.DIRGE || move == TideMove.RIBS || move == TideMove.REQUIEM ? wind * ease : 0;
        float wake = move == TideMove.CHANGE || move == TideMove.WAKE ? Mth.sin(wind * Mth.PI) : 0;
        float sway = age * Mth.TWO_PI / 73;
        spine.y = 10 + Mth.sin(sway) * 0.56F;
        spine.zRot = Mth.sin(sway * 0.75F) * 0.045F;
        tail.xRot = Mth.sin(age * 0.12F) * 0.25F + 0.1F * stretch;
        tail.yRot = Mth.sin(age * 0.084F) * 0.26F;
        fin.xRot = Mth.sin(age * 0.12F - 0.76F) * 0.34F;
        head.xRot = -0.21F * dirge - 0.14F * stretch - 0.18F * wake;
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.28F, 0.28F);
        jaw.xRot = 0.07F + 0.33F * stretch + 0.27F * dirge + 0.39F * wake;
        for (int i = 0; i < 2; i++) {
            float sign = i == 0 ? 1 : -1;
            horns[i].zRot = sign * (0.23F + 0.35F * wake);
            barbels[i].yRot = sign * (0.39F + 0.12F * Mth.sin(sway - 0.75F) + 0.27F * dirge);
            barbels[i].zRot = -sign * (0.32F + 0.14F * Mth.sin(sway) + 0.18F * stretch);
            flippers[i].zRot = sign * (0.26F + Mth.sin(sway) * 0.18F - dirge * 0.29F);
        }
        for (int i = 0; i < ribs.length; i++) {
            float open = dirge * (0.26F + 0.14F * Mth.sin(t * 0.34F - i / 2));
            ribs[i].zRot = (i % 2 == 0 ? 1 : -1) * (0.12F - open);
        }
        soul.xScale = soul.yScale = soul.zScale = 1 + 0.12F * Mth.sin(age * Mth.TWO_PI / 22) + 0.19F * dirge;
        soul.y = 5 + 1.3F * dirge;
    }
}
