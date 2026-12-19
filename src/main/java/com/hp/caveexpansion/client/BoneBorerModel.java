package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.BoneBorer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

final class BoneBorerModel extends HierarchicalModel<BoneBorer> {
    private final ModelPart root, head;
    private final ModelPart[] body = new ModelPart[5], jaws = new ModelPart[2], claws = new ModelPart[6];

    BoneBorerModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        for (int i = 0; i < body.length; i++) body[i] = root.getChild("ring" + i);
        for (int i = 0; i < jaws.length; i++) jaws[i] = head.getChild("jaw" + i);
        for (int i = 0; i < claws.length; i++) claws[i] = root.getChild("claw" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -4, -5, 9, 8, 6)
                .texOffs(30, 0).addBox(-3.5F, -2, -6, 7, 5, 1), PartPose.offset(0, 18, -5));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            head.addOrReplaceChild("jaw" + i, CubeListBuilder.create().texOffs(32, 7).mirror(i != 0)
                    .addBox(-1, -1, -5, 2, 3, 5)
                    .texOffs(46, 7).addBox(i == 0 ? -3 : 0, -0.5F, -6, 3, 2, 2),
                    PartPose.offset(side * 3.4F, 1, -4.9F));
        }
        for (int i = 0; i < 5; i++) {
            int width = i < 2 ? 9 : (i == 2 ? 7 : (i == 3 ? 6 : 4));
            root.addOrReplaceChild("ring" + i, CubeListBuilder.create()
                    .texOffs(i < 2 ? 0 : (i == 2 ? 26 : (i == 3 ? 0 : 22)), i < 3 ? 16 : 30)
                    .addBox(-width / 2F, 1 - width / 2F, -2, width, width - 1, 4),
                    PartPose.offset(0, 18.5F + i * 0.55F, -3 + 3.4F * i));
        }
        for (int i = 0; i < 6; i++) {
            root.addOrReplaceChild("claw" + i, CubeListBuilder.create()
                    .texOffs(45, 16).addBox(-1, -0.5F, -1, 2, 5, 2),
                    PartPose.offset(i % 2 == 0 ? 3.7F : -3.7F, 20, -4 + i / 2 * 3.6F));
        }
        return LayerDefinition.create(mesh, 64, 48);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(BoneBorer mob, float stride, float amount, float age, float yaw, float pitch) {
        float t = mob.elapsed() + age - mob.tickCount;
        float coil = mob.action() == BoneBorer.COIL ? Mth.clamp(t / 13, 0, 1) : 0;
        float leap = mob.action() == BoneBorer.LEAP ? 1 : 0;
        float daze = mob.action() == BoneBorer.DAZED ? 1 : 0;
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.46F, 0.46F);
        head.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.22F, 0.22F) + daze * 0.14F - 0.19F * coil;
        head.y = 18 + daze - coil;
        for (int i = 0; i < body.length; i++) {
            float arch = Mth.sin(i * Mth.PI / 4);
            body[i].y = 18.5F + i * 0.55F - 1.85F * coil * arch + daze * 0.25F;
            body[i].z = -3 + i * (3.4F - 0.85F * coil + 0.15F * leap);
            body[i].x = Mth.sin(stride * 0.78F - i * 0.78F + age * 0.09F) * (0.18F + amount * 0.53F);
        }
        for (int i = 0; i < claws.length; i++) {
            claws[i].xRot = amount * Mth.sin(stride - i * 1.48F) * 0.42F;
            claws[i].zRot = (i % 2 == 0 ? -1 : 1) * (0.4F + 0.68F * leap);
        }
        float bite = Mth.sin(mob.getAttackAnim(age - mob.tickCount) * Mth.PI);
        jaws[0].yRot = -0.14F - coil * 0.58F - leap * 0.18F + bite * 0.25F;
        jaws[1].yRot = -jaws[0].yRot;
    }
}
