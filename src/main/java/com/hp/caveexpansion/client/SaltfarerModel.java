package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.TideMerchant;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class SaltfarerModel extends HierarchicalModel<TideMerchant> {
    private final ModelPart root, head, tail, rope;
    private final ModelPart[] arms = new ModelPart[2], feet = new ModelPart[2], hats = new ModelPart[8];

    SaltfarerModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        tail = root.getChild("tail");
        rope = root.getChild("rope");
        for (int i = 0; i < 2; i++) {
            arms[i] = root.getChild("arm" + i);
            feet[i] = root.getChild("foot" + i);
        }
        for (int i = 0; i < hats.length; i++) hats[i] = head.getChild("hat" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("coat", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-4, 0, -3, 8, 10, 6), PartPose.offset(0, 8, 0));
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -7, -5, 10, 8, 8)
                .texOffs(36, 0).addBox(-3, -2.9F, -7, 6, 3, 2)
                .texOffs(36, 5).addBox(-5.8F, -6.6F, -0.5F, 2, 3, 2)
                .texOffs(36, 5).addBox(3.8F, -6.6F, -0.5F, 2, 3, 2), PartPose.offset(0, 8, -0.4F));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            root.addOrReplaceChild("arm" + i, CubeListBuilder.create().texOffs(28, 16).mirror(i != 0)
                    .addBox(-1.5F, -1.5F, -2, 3, 8, 4), PartPose.offset(5.5F * side, 10, 0));
            root.addOrReplaceChild("foot" + i, CubeListBuilder.create().texOffs(42, 16).mirror(i != 0)
                    .addBox(-2, 0, -2.5F, 4, 6, 5), PartPose.offset(2.01F * side, 18, 0));
        }
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-2, -1.5F, 0, 4, 3, 10), PartPose.offset(0, 15.8F, 2.4F));
        root.addOrReplaceChild("rope", CubeListBuilder.create().texOffs(28, 32)
                .addBox(-4.5F, -1, -3.5F, 9, 2, 7), PartPose.offset(0, 14, 0));
        // 摊位之间可以靠头饰辨认职业。礼帽和护目镜都跟随头部转动。
        head.addOrReplaceChild("hat0", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-7, -7.6F, -7, 14, 1, 12)
                .texOffs(64, 13).addBox(-4, -9.6F, -4, 8, 2, 6), PartPose.ZERO);
        head.addOrReplaceChild("hat1", CubeListBuilder.create()
                .texOffs(64, 21).addBox(-5.5F, -7.6F, -5.45F, 11, 2, 9)
                .texOffs(94, 13).addBox(-4, -7, -6.3F, 8, 3, 1), PartPose.ZERO);
        head.addOrReplaceChild("hat2", CubeListBuilder.create()
                .texOffs(64, 32).addBox(-4, -10, -4, 8, 3, 6)
                .texOffs(64, 41).addBox(-5, -12, -5, 10, 3, 8), PartPose.ZERO);
        head.addOrReplaceChild("hat3", CubeListBuilder.create()
                .texOffs(0, 45).addBox(-6, -7.4F, -6, 12, 1, 10)
                .texOffs(0, 56).addBox(-4, -9.4F, -4, 8, 2, 6), PartPose.ZERO);
        head.addOrReplaceChild("hat4", CubeListBuilder.create()
                .texOffs(96, 32).addBox(0.5F, -10, -4.5F, 6, 6, 0, EnumSet.of(Direction.NORTH))
                .texOffs(102, 32).addBox(-4.5F, -8, -5.35F, 9, 1, 1), PartPose.ZERO);
        head.addOrReplaceChild("hat5", CubeListBuilder.create()
                .texOffs(36, 10).addBox(-5, -7.5F, -6, 10, 3, 1)
                .texOffs(44, 42).addBox(-4.5F, -8.5F, -5, 9, 2, 8), PartPose.ZERO);
        head.addOrReplaceChild("hat6", CubeListBuilder.create()
                .texOffs(80, 52).addBox(-4, -9.4F, -5, 11, 3, 9)
                .texOffs(104, 36).addBox(-5, -7.35F, -5.5F, 10, 1, 1), PartPose.ZERO);
        head.addOrReplaceChild("hat7", CubeListBuilder.create()
                .texOffs(64, 21).addBox(-5.5F, -7.2F, -5.4F, 11, 2, 9)
                .texOffs(36, 5).addBox(4, -6, 2, 2, 3, 2), PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(TideMerchant mob, float stride, float amount, float age, float yaw, float pitch) {
        float walk = mob.bound() ? 0 : Mth.sin(stride * 0.72F) * amount;
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.82F, 0.82F);
        head.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.45F, 0.45F);
        int hat = mob.job() == TideMerchant.Job.SURVIVOR ? 7 : mob.job().ordinal();
        for (int i = 0; i < hats.length; i++) hats[i].visible = i == hat;
        rope.visible = mob.bound();
        tail.xRot = -0.55F;
        tail.yRot = Mth.sin((age + mob.getId()) * Mth.TWO_PI / 54) * 0.28F;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1 : -1;
            arms[i].xRot = mob.bound() ? -0.69F : -0.14F - walk * side * 0.55F;
            arms[i].zRot = side * (mob.bound() ? 0.27F : -0.06F);
            feet[i].xRot = walk * side * 0.86F;
        }
        float wave = Mth.clamp((mob.waving() - (age - mob.tickCount)) / 20F, 0, 1);
        float raise = Mth.sin(wave * Mth.PI);
        arms[1].zRot += raise * (0.79F + 0.4F * Mth.sin(wave * Mth.PI * 4));
        arms[1].xRot -= raise * 1.97F;
    }
}
