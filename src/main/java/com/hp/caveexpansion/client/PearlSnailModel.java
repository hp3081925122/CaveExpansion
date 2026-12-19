package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.PearlSnail;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

final class PearlSnailModel extends HierarchicalModel<PearlSnail> {
    private final ModelPart root, foot, head, shell, pearl;
    private final ModelPart[] stalks = new ModelPart[2];

    PearlSnailModel(ModelPart root) {
        this.root = root;
        foot = root.getChild("foot");
        head = root.getChild("head");
        shell = root.getChild("shell");
        pearl = shell.getChild("pearl");
        for (int i = 0; i < 2; i++) stalks[i] = head.getChild("eye" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("foot", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-5, -1.1F, -7.5F, 10, 3, 15), PartPose.offset(0, 22, 0));
        var shell = root.addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-5, -11, -5.5F, 10, 11, 11)
                .texOffs(33, 46).addBox(-2.5F, -11.88F, -2.5F, 5, 1, 5), PartPose.offset(0, 21.5F, 2));
        shell.addOrReplaceChild("pearl", CubeListBuilder.create().texOffs(0, 52)
                .addBox(-1.5F, -2.9F, -1.5F, 3, 3, 3), PartPose.offset(0, -11.85F, 0));
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 42).addBox(-3, -1.9F, -4, 6, 4, 4), PartPose.offset(0, 19.6F, -5));
        for (int i = 0; i < 2; ++i) {
            head.addOrReplaceChild("eye" + i, CubeListBuilder.create()
                    .texOffs(21, 42).addBox(-0.5F, -4.8F, -0.5F, 1, 5, 1)
                    .texOffs(21, 50).addBox(-1, -6.5F, -1, 2, 2, 2), PartPose.offset(i == 0 ? 2 : -2, -1.9F, -3));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(PearlSnail mob, float stride, float amount, float age, float yaw, float pitch) {
        float phase = (age + mob.getId()) * Mth.TWO_PI / 60 + stride * 1.7F;
        float swell = Mth.sin(phase);
        foot.xScale = 0.91F;
        foot.zScale = 1 + swell * 0.05F;
        head.z = -5.0F + swell * 0.65F;
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.45F, 0.45F);
        shell.zRot = swell * 0.045F;
        for (int i = 0; i < stalks.length; i++) {
            stalks[i].zRot = (i == 0 ? 0.19F : -0.19F) + Mth.sin(phase + i) * 0.12F;
        }
        float size = switch (mob.stage()) {
            case 1 -> 0.38F;
            case 2 -> 0.66F;
            case 3 -> 1 + swell * 0.05F;
            default -> 0;
        };
        pearl.visible = size > 0;
        pearl.xScale = pearl.yScale = pearl.zScale = size;
    }
}
