package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.DriftJelly;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class DriftJellyModel extends HierarchicalModel<DriftJelly> {
    private final ModelPart root, cap, pearl;
    private final ModelPart[] tendrils = new ModelPart[4], ends = new ModelPart[4];

    DriftJellyModel(ModelPart root) {
        this.root = root;
        cap = root.getChild("cap");
        pearl = cap.getChild("pearl");
        for (int i = 0; i < 4; ++i) {
            tendrils[i] = cap.getChild("ribbon" + i);
            ends[i] = tendrils[i].getChild("tip");
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var cap = mesh.getRoot().addOrReplaceChild("cap", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6, -5, -6, 12, 7, 12)
                .texOffs(0, 20).addBox(-7, 1.88F, -7, 14, 0, 14, EnumSet.of(Direction.DOWN)),
                PartPose.offset(0, 9, 0));
        cap.addOrReplaceChild("pearl", CubeListBuilder.create()
                .texOffs(0, 45).addBox(-3, -2.5F, -3, 6, 5, 6), PartPose.offset(0, 0, 0));
        var front = EnumSet.of(Direction.NORTH);
        for (int i = 0; i < 4; ++i) {
            int sx = i % 2 == 0 ? -1 : 1;
            int sz = i < 2 ? -1 : 1;
            var ribbon = cap.addOrReplaceChild("ribbon" + i, CubeListBuilder.create().texOffs(0, 36).mirror(sx < 0)
                    .addBox(-2, 0, 0, 4, 6, 0, front),
                    PartPose.offsetAndRotation(sx * 3.5F, 1.87F, sz * 3.5F, 0, -0.68F * sx * sz, 0));
            ribbon.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(4, 36).mirror(sx < 0)
                    .addBox(-2, 0, 0, 4, 7, 0, front), PartPose.offset(0, 6, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(DriftJelly mob, float stride, float amount, float age, float yaw, float pitch) {
        float phase = (age + mob.getId()) * Mth.PI / 22;
        float pulse = Mth.sin(phase);
        cap.xScale = cap.zScale = 1 + pulse * 0.075F;
        cap.yScale = 1 - pulse * 0.07F;
        cap.y = 9 + pulse * 0.5F;
        for (int i = 0; i < tendrils.length; i++) {
            float p = phase + i * 0.7F;
            tendrils[i].xRot = Mth.sin(p) * 0.15F + (i < 2 ? -0.10F : 0.10F);
            tendrils[i].zRot = Mth.cos(p) * 0.11F + (i % 2 == 0 ? 0.06F : -0.06F);
            ends[i].xRot = Mth.sin(p - 0.8F) * 0.17F;
        }
        pearl.visible = mob.charged();
    }
}
