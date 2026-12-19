package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.SkyRay;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class SkyRayModel extends HierarchicalModel<SkyRay> {
    private final ModelPart root, body, left, right, leftTip, rightTip, tail, streamer, harness;

    SkyRayModel(ModelPart root) {
        super(RenderType::entityTranslucent);
        this.root = root;
        body = root.getChild("body");
        harness = body.getChild("harness");
        left = body.getChild("left");
        right = body.getChild("right");
        leftTip = left.getChild("tip");
        rightTip = right.getChild("tip");
        tail = body.getChild("tail");
        streamer = tail.getChild("streamer");
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6, -2.5F, -9, 12, 5, 18), PartPose.offset(0, 20, 0));
        body.addOrReplaceChild("harness", CubeListBuilder.create()
                .texOffs(30, 24).addBox(-6.5F, -3, 3, 13, 6, 3)
                .texOffs(30, 34).addBox(-1, 2.9F, 3.5F, 2, 3, 2), PartPose.ZERO);
        var fin = EnumSet.of(Direction.DOWN);
        for (int side : new int[] {-1, 1}) {
            boolean mirror = side < 0;
            // 上下两面共用一张薄鳍，鳍尖以鳍根外缘为转轴。
            var wing = body.addOrReplaceChild(mirror ? "right" : "left", CubeListBuilder.create().mirror(mirror)
                    .texOffs(0, 40).addBox(mirror ? -10 : 0, 0, -9, 10, 0, 22, fin),
                    PartPose.offset(side * 6, -0.65F, 0));
            wing.addOrReplaceChild("tip", CubeListBuilder.create().mirror(mirror)
                    .texOffs(10, 40).addBox(mirror ? -12 : 0, 0, -9, 12, 0, 22, fin),
                    PartPose.offset(side * 10, 0, 0));
            body.addOrReplaceChild(mirror ? "right_horn" : "left_horn", CubeListBuilder.create().mirror(mirror)
                    .texOffs(37, 40).addBox(mirror ? -4 : 0, 0, -7, 4, 0, 7, fin),
                    PartPose.offsetAndRotation(side * 2, 1, -9, -0.16F, 0, 0));
        }
        var tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 24)
                .addBox(-1, -1, 0, 2, 2, 12), PartPose.offset(0, 0, 8.8F));
        tail.addOrReplaceChild("streamer", CubeListBuilder.create().texOffs(0, 40)
                .addBox(-2, 0, 0, 4, 0, 16, fin), PartPose.offset(0, 0, 12));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override
    public void setupAnim(SkyRay ray, float stride, float amount, float age, float yaw, float pitch) {
        harness.visible = ray.bonded();
        float phase = age * Mth.TWO_PI / 40.0F + ray.getId() * 0.81F;
        float swim = Mth.sin(phase);
        body.y = 20 + swim * (ray.isVehicle() ? 0.1F : 0.55F);
        body.xRot = swim * 0.035F;
        left.zRot = swim * 0.32F;
        right.zRot = -left.zRot;
        leftTip.zRot = Mth.sin(phase - 1.1F) * 0.38F;
        rightTip.zRot = -leftTip.zRot;
        tail.yRot = swim * 0.13F;
        streamer.yRot = Mth.sin(phase - 0.8F) * 0.23F;
    }
}
