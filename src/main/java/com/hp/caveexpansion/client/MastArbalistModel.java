package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.MastArbalist;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class MastArbalistModel extends HierarchicalModel<MastArbalist> {
    private final ModelPart root, head, bow, string, bolt;
    private final ModelPart[] arms = new ModelPart[2], feet = new ModelPart[2], beard = new ModelPart[3];

    MastArbalistModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        bow = root.getChild("arbalest");
        string = bow.getChild("string");
        bolt = bow.getChild("bolt");
        for (int i = 0; i < 2; i++) {
            arms[i] = root.getChild("arm" + i);
            feet[i] = root.getChild("foot" + i);
        }
        for (int i = 0; i < beard.length; i++) beard[i] = head.getChild("tendril" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-4.5F, -7, -5, 9, 8, 8)
                .texOffs(34, 0).addBox(-5, -8, -5.5F, 10, 3, 9)
                .texOffs(72, 0).addBox(-4.5F, -4.5F, -6, 4, 4, 1)
                .texOffs(73, 6).addBox(2, -9, 2, 6, 9, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(0, 3, 0));
        for (int i = 0; i < 3; i++) {
            head.addOrReplaceChild("tendril" + i, CubeListBuilder.create().texOffs(82, 0)
                    .addBox(-1, 0, -1, 2, 6, 2), PartPose.offset((i - 1) * 2.45F, -0.5F, -4.5F));
        }
        root.addOrReplaceChild("coat", CubeListBuilder.create().texOffs(0, 16)
                .addBox(-4, -0.5F, -2.5F, 8, 11, 5).texOffs(0, 32)
                .addBox(-4.5F, 8, -3, 9, 4, 6), PartPose.offset(0, 3, 0));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            root.addOrReplaceChild("arm" + i, CubeListBuilder.create().texOffs(26, 16).mirror(i != 0)
                    .addBox(-1.5F, -1.5F, -2, 3, 12, 4), PartPose.offset(side * 5.5F, 5, 0));
            root.addOrReplaceChild("foot" + i, CubeListBuilder.create().texOffs(40, 16).mirror(i != 0)
                    .addBox(-1.5F, 0, -2, 3, 11, 4), PartPose.offset(1.95F * side, 13, 0));
        }
        var crossbow = root.addOrReplaceChild("arbalest", CubeListBuilder.create()
                .texOffs(54, 16).addBox(-1.5F, -1, -15, 3, 3, 14)
                .texOffs(0, 43).addBox(-9, -0.9F, -13, 18, 2, 3)
                .texOffs(42, 34).addBox(-1, 1.5F, -7, 2, 4, 3), PartPose.offset(-1.8F, 6, 0));
        crossbow.addOrReplaceChild("string", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-9, -0.6F, -11, 18, 0, 7, EnumSet.of(Direction.DOWN)), PartPose.ZERO);
        crossbow.addOrReplaceChild("bolt", CubeListBuilder.create().texOffs(49, 34)
                .addBox(-0.5F, -2, -17, 1, 1, 13), PartPose.ZERO);
        return LayerDefinition.create(mesh, 96, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(MastArbalist mob, float stride, float amount, float age, float yaw, float pitch) {
        float t = mob.elapsed() + age - mob.tickCount;
        boolean firing = mob.action() == 1;
        float aim = firing ? Mth.clamp(t / 10, 0, 1) * Mth.clamp((MastArbalist.END - t) / 4, 0, 1) : 0;
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.72F, 0.72F);
        head.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.48F, 0.48F);
        feet[0].xRot = Mth.cos(stride * 0.65F) * amount * 0.7F;
        feet[1].xRot = -feet[0].xRot;
        for (int i = 0; i < beard.length; i++) {
            beard[i].xRot = -0.25F - aim * 0.14F + Mth.sin(age * Mth.TWO_PI / 30 + i * 1.15F) * 0.12F;
        }
        float since = t >= MastArbalist.SECOND ? t - MastArbalist.SECOND : t - MastArbalist.FIRST;
        float recoil = firing && since >= 0 ? Math.max(0, 1 - since / 3F) : 0;
        bow.xRot = Mth.lerp(aim, 0.56F, head.xRot) - recoil * 0.23F;
        bow.yRot = head.yRot * aim;
        bow.z = -1.5F + recoil * 1.3F;
        arms[0].xRot = bow.xRot - 1.36F;
        arms[0].yRot = 0.69F + bow.yRot * 0.7F;
        arms[1].xRot = bow.xRot - 1.25F;
        arms[1].yRot = -0.36F + bow.yRot * 0.7F;
        bolt.visible = !firing || (recoil <= 0 && t < MastArbalist.SECOND);
        string.zScale = 1 - recoil * 0.59F;
        string.z = -11 * (1 - string.zScale);
    }
}
