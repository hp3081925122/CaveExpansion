package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Sailfox;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class SailfoxModel extends HierarchicalModel<Sailfox> {
    private final ModelPart root, head, body, tail, collar;
    private final ModelPart[] ears = new ModelPart[2], legs = new ModelPart[4];

    SailfoxModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        head = root.getChild("head");
        collar = body.getChild("collar");
        tail = root.getChild("tail");
        for (int i = 0; i < 4; i++) legs[i] = root.getChild("leg" + i);
        for (int i = 0; i < 2; i++) ears[i] = head.getChild("ear" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3.5F, -3.5F, -6.5F, 7, 7, 13), PartPose.offset(0, 14.5F, 0));
        body.addOrReplaceChild("collar", CubeListBuilder.create()
                .texOffs(0, 49).addBox(-4, -4, -1, 8, 8, 2), PartPose.offset(0, 0, -5));
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 20).addBox(-4, -4, -5, 8, 6, 6)
                .texOffs(40, 13).addBox(-2, -0.8F, -7.75F, 4, 3, 3), PartPose.offset(0, 12, -5));
        for (int i = 0; i < 2; i++) {
            int sign = i == 0 ? 1 : -1;
            head.addOrReplaceChild("ear" + i, CubeListBuilder.create().texOffs(40, 0).mirror(i != 0)
                    .addBox(-3, -8.7F, 0, 6, 9, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(sign * 2, -4, -2.8F));
        }
        for (int i = 0; i < 4; i++) {
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(28, 20).mirror(i % 2 == 1)
                    .addBox(-1.5F, -0.5F, -1.5F, 3, 6, 3),
                    PartPose.offset(i % 2 == 0 ? 2.2F : -2.2F, 18.5F, i < 2 ? -4 : 4));
        }
        root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(0, 32)
                .addBox(-2.5F, -2.5F, -0.7F, 5, 5, 11), PartPose.offset(0, 15, 5));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(Sailfox mob, float stride, float amount, float age, float yaw, float pitch) {
        float seat = mob.seat(age - mob.tickCount);
        float nose = mob.nose(age - mob.tickCount);
        float step = stride * 0.85F;
        collar.visible = mob.isTame();
        body.y = 14.5F + seat * 1.6F;
        body.xRot = -0.32F * seat;
        head.y = 12 + 4 * nose;
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.85F, 0.85F) * (1 - 0.65F * nose);
        head.xRot = Mth.lerp(nose, Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.56F, 0.56F),
                0.69F + Mth.sin(age * Mth.TWO_PI / 14) * 0.1F);
        for (int i = 0; i < legs.length; i++) {
            boolean rear = i >= 2;
            float gait = Mth.sin(step + (i == 1 || i == 2 ? Mth.PI : 0)) * amount * 0.84F;
            legs[i].y = 18.5F + (rear ? seat * 2.35F : 0);
            legs[i].xRot = rear ? Mth.lerp(seat, gait, -1.25F) : gait * (1 - seat);
        }
        for (int i = 0; i < ears.length; i++) {
            ears[i].zRot = (i == 0 ? 1 : -1) * (0.2F + Mth.sin(age * 0.9F + i * Mth.PI) * nose * 0.06F);
        }
        float phase = (age + mob.getId()) * Mth.TWO_PI / 55;
        tail.y = 15 + seat * 5;
        tail.yRot = Mth.lerp(seat, Mth.sin(phase) * (0.28F + amount * 0.18F), 0.95F);
        tail.xRot = 0.28F * (1 - seat);
    }
}
