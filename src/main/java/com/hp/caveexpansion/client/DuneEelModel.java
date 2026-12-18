package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.DuneEel;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class DuneEelModel extends HierarchicalModel<DuneEel> {
    private final ModelPart root, head, body, tail, tip, barb, crest;

    DuneEelModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        body = head.getChild("body");
        tail = body.getChild("tail");
        tip = tail.getChild("tip");
        barb = tail.getChild("barb");
        crest = body.getChild("crest");
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var head = mesh.getRoot().addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-2.5F, -2, -3.6F, 5, 4, 7)
                .texOffs(25, 0).addBox(-2, -0.3F, -5.4F, 4, 2, 2),
                PartPose.offset(0, 21.5F, -6));
        var body = head.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 12).addBox(-2, -1.85F, -1, 4, 4, 8), PartPose.offset(0, 0, 3));
        var tail = body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(0, 25).addBox(-1.5F, -1.5F, -0.9F, 3, 3, 8), PartPose.offset(0, 0.47F, 6.75F));
        tail.addOrReplaceChild("tip", CubeListBuilder.create()
                .texOffs(0, 37).addBox(-1, -1, -0.9F, 2, 2, 8)
                .texOffs(24, 47).addBox(0, -2.2F, 6.25F, 0, 5, 7, EnumSet.of(Direction.WEST)),
                PartPose.offset(0, 0.38F, 6.8F));
        var fin = EnumSet.of(Direction.WEST);
        body.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(28, 13)
                .addBox(0, -5, 0, 0, 4, 6, fin), PartPose.offset(0, 0, 0));
        tail.addOrReplaceChild("barb", CubeListBuilder.create().texOffs(28, 24)
                .addBox(0, -4.7F, 0, 0, 4, 6, fin), PartPose.offset(0, 0, 0));
        for (int i : new int[] {-1, 1}) {
            head.addOrReplaceChild("paddle" + i, CubeListBuilder.create().texOffs(24, 39).mirror(i < 0)
                    .addBox(i > 0 ? 0 : -4, 0, 0, 4, 0, 5, EnumSet.of(Direction.DOWN)),
                    PartPose.offsetAndRotation(i * 2, 0.8F, -1, 0, -0.22F * i, 0.18F * i));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(DuneEel mob, float stride, float amount, float age, float yaw, float pitch) {
        float sink = mob.sink(age - mob.tickCount);
        float phase = (age + mob.getId()) * Mth.TWO_PI / 42 + stride * 1.45F;
        float motion = 1 - sink;
        head.y = 21.5F + sink * 3.45F;
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.3F, 0.3F);
        head.xRot = -sink * 0.12F;
        body.yRot = Mth.sin(phase) * (0.15F + amount * 0.2F) * motion;
        tail.yRot = Mth.sin(phase - 0.85F) * (0.29F + amount * 0.2F) * motion;
        tip.yRot = Mth.sin(phase - 1.70F) * (0.38F + amount * 0.2F) * motion;
        crest.visible = barb.visible = mob.hasSpines();
    }
}
