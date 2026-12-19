package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ShatterUrchin;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class ShatterUrchinModel extends HierarchicalModel<ShatterUrchin> {
    private final ModelPart root, orb, pupil;
    private final ModelPart[] spikes = new ModelPart[12], petals = new ModelPart[6];

    ShatterUrchinModel(ModelPart root) {
        this.root = root;
        orb = root.getChild("orb");
        pupil = orb.getChild("pupil");
        for (int i = 0; i < spikes.length; i++) spikes[i] = root.getChild("spine" + i);
        for (int i = 0; i < petals.length; i++) petals[i] = root.getChild("petal" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var orb = root.addOrReplaceChild("orb", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -5, -5, 10, 10, 10)
                .texOffs(0, 20).addBox(-4, 5, -4, 8, 2, 8), PartPose.offset(0, 17, 0));
        orb.addOrReplaceChild("pupil", CubeListBuilder.create().texOffs(40, 0)
                .addBox(-3, -1.8F, -1, 6, 4, 1), PartPose.offset(0, -1, -5));
        for (int i = 0; i < 12; i++) {
            float angle = i * Mth.TWO_PI / 12 + Mth.PI / 12;
            root.addOrReplaceChild("spine" + i, CubeListBuilder.create()
                    .texOffs(0, 32).addBox(-2.5F, 0, -12, 5, 0, 12, EnumSet.of(Direction.DOWN))
                    .texOffs(28, 32).addBox(0, -2.5F, -12, 0, 5, 12, EnumSet.of(Direction.WEST)),
                    PartPose.offsetAndRotation(0, 18, 0, 0, angle, 0));
        }
        for (int i = 0; i < 6; i++) {
            float angle = i * Mth.TWO_PI / 6;
            root.addOrReplaceChild("petal" + i, CubeListBuilder.create()
                    .texOffs(48, 8).addBox(-2, -12, 0, 4, 12, 0, EnumSet.of(Direction.NORTH)),
                    PartPose.offsetAndRotation(3 * Mth.sin(angle), 16, 3 * Mth.cos(angle), 0, angle, 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(ShatterUrchin mob, float stride, float amount, float age, float yaw, float pitch) {
        float t = mob.elapsed() + age - mob.tickCount;
        float close = mob.action() == 1 ? Mth.clamp(t / 16, 0, 1) * Mth.clamp((18 - t) / 2, 0, 1) : 0;
        float spread = mob.action() == 1 ? Mth.clamp((t - 16.5F) / 1.5F, 0, 1)
                * Mth.clamp((ShatterUrchin.END - t) / 12, 0, 1) : 0;
        float pulse = 1 + 0.025F * Mth.sin(age * Mth.TWO_PI / 70) + 0.2F * close;
        orb.xScale = orb.yScale = orb.zScale = pulse;
        orb.y = 24 - 7 * pulse;
        pupil.yScale = 1 + 0.6F * close;
        for (int i = 0; i < spikes.length; i++) {
            spikes[i].xRot = (-0.19F - 0.16F * (i % 2) - 0.7F * close) * (1 - spread);
            spikes[i].zScale = 1 + 3 * spread;
        }
        for (var petal : petals) petal.xRot = -0.19F - 0.66F * spread + 0.21F * close;
    }
}
