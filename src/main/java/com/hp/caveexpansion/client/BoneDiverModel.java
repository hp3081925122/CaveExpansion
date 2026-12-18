package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.TideMerchant;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.util.Mth;

final class BoneDiverModel extends HierarchicalModel<TideMerchant> {
    private final ModelPart root, dome, tank;
    private final ModelPart[] arms = new ModelPart[2], boots = new ModelPart[2];

    BoneDiverModel(ModelPart root) {
        this.root = root;
        dome = root.getChild("dome");
        tank = root.getChild("tank");
        for (int i = 0; i < 2; i++) {
            arms[i] = root.getChild("arm" + i);
            boots[i] = root.getChild("boot" + i);
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("suit", CubeListBuilder.create()
                .texOffs(0, 24).addBox(-5, -1, -3.5F, 10, 11, 7)
                .texOffs(0, 42).addBox(-6, -1, -4.5F, 12, 3, 9), PartPose.offset(0, 6, 0));
        root.addOrReplaceChild("dome", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6, -10, -6, 12, 10, 12)
                .texOffs(48, 0).addBox(-4, -11, -4, 8, 1, 8)
                .texOffs(48, 9).addBox(-5, -9, -7.3F, 10, 8, 2)
                .texOffs(72, 9).addBox(5.8F, -8, -2, 1, 5, 5)
                .texOffs(72, 9).addBox(-6.8F, -8, -2, 1, 5, 5), PartPose.offset(0, 5.5F, 0));
        root.addOrReplaceChild("tank", CubeListBuilder.create()
                .texOffs(52, 22).addBox(-4, -1, -1, 8, 10, 5)
                .texOffs(80, 0).addBox(-1.5F, -3, 0.5F, 3, 2, 3), PartPose.offset(0, 7, 4));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            root.addOrReplaceChild("arm" + i, CubeListBuilder.create().texOffs(34, 24).mirror(i != 0)
                    .addBox(-2, -1.5F, -2.5F, 4, 11, 5), PartPose.offset(side * 7, 8, 0));
            root.addOrReplaceChild("boot" + i, CubeListBuilder.create().texOffs(42, 40).mirror(i != 0)
                    .addBox(-2.5F, -1, -2.5F, 5, 9, 5)
                    .texOffs(62, 40).addBox(-2.5F, 5, -5.5F, 5, 3, 3), PartPose.offset(2.51F * side, 16, 0));
        }
        return LayerDefinition.create(mesh, 96, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(TideMerchant mob, float stride, float amount, float age, float yaw, float pitch) {
        float walk = Mth.sin(stride * 0.62F) * amount;
        float salute = Mth.sin(Mth.clamp((mob.waving() - age + mob.tickCount) / 20F, 0, 1) * Mth.PI);
        dome.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.6F, 0.6F);
        dome.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD + salute * 0.16F, -0.23F, 0.23F);
        tank.y = 7 + Mth.sin((age + mob.getId()) * Mth.TWO_PI / 64) * 0.12F;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1;
            boots[i].xRot = walk * side * 0.7F;
            arms[i].xRot = -0.08F - walk * side * 0.46F;
            arms[i].zRot = -side * 0.12F;
        }
        arms[1].xRot -= salute * 1.97F;
        arms[1].zRot += salute * 0.27F;
    }
}
