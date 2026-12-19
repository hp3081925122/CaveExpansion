package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.BoneHermit;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class BoneHermitModel extends HierarchicalModel<BoneHermit> {
    private final ModelPart root, shell, body, left, right;
    private final ModelPart[] legs = new ModelPart[6];

    BoneHermitModel(ModelPart root) {
        this.root = root;
        shell = root.getChild("shell");
        body = root.getChild("body");
        left = body.getChild("left");
        right = body.getChild("right");
        for (int i = 0; i < legs.length; i++) legs[i] = body.getChild("leg" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var shell = mesh.getRoot().addOrReplaceChild("shell", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-6, -9, -5, 12, 9, 11), PartPose.offset(0, 18.5F, 1));
        shell.addOrReplaceChild("teeth", CubeListBuilder.create().texOffs(48, 0)
                .addBox(-6, 0, 0, 12, 3, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(0, 0, -5.1F));
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 22)
                .addBox(-4, -1.5F, -4, 8, 3, 8), PartPose.offset(0, 20, -0.5F));
        for (int side = 0; side < 2; side++) {
            boolean mirror = side == 1;
            int sign = mirror ? -1 : 1;
            var claw = body.addOrReplaceChild(mirror ? "right" : "left", CubeListBuilder.create()
                    .texOffs(34, 22).mirror(mirror).addBox(-2, -2, -4, 4, 4, 4),
                    PartPose.offset(sign * 4.8F, 0.6F, -3.2F));
            claw.addOrReplaceChild("tips", CubeListBuilder.create().texOffs(47, 6).mirror(mirror)
                    .addBox(-2, 0, -4, 4, 0, 4, EnumSet.of(Direction.DOWN)), PartPose.offset(0, -0.25F, -4));
            for (int k = 0; k < 3; k++) {
                body.addOrReplaceChild("leg" + (3 * side + k), CubeListBuilder.create().texOffs(0, 35).mirror(mirror)
                        .addBox(mirror ? -5 : 0, -1, -1, 5, 2, 2)
                        .texOffs(16, 35).addBox(mirror ? -5 : 3, 1, -1, 2, 3, 2),
                        PartPose.offset(sign * 3.8F, 0, k * 2.7F - 2));
            }
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(BoneHermit crab, float stride, float amount, float age, float yaw, float pitch) {
        float fold = crab.fold(age - crab.tickCount);
        shell.y = 18.5F + fold * 3.8F;
        body.z = -0.5F + fold * 1.3F;
        body.xScale = body.zScale = Mth.lerp(fold, 1, 0.54F);
        float walk = Mth.sin(stride * 1.25F) * amount * 0.46F;
        for (int i = 0; i < legs.length; i++) {
            float spread = i < 3 ? 0.3F : -0.3F;
            legs[i].yRot = (spread * (1 - i % 3) + (i % 2 == 0 ? walk : -walk)) * (1 - fold);
        }
        float stroke = crab.isDigging() ? Mth.sin(age * Mth.PI / 4) : 0;
        left.y = 0.6F + Math.max(0, stroke) * 0.75F;
        right.y = 0.6F + Math.max(0, -stroke) * 0.75F;
        left.xRot = 0.30F * stroke;
        right.xRot = -left.xRot;
    }
}
