package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Saltback;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class SaltbackModel extends HierarchicalModel<Saltback> {
    private final ModelPart root, shell, head, salt;
    private final ModelPart[] feet = new ModelPart[4];

    SaltbackModel(ModelPart root) {
        this.root = root;
        shell = root.getChild("shell");
        head = shell.getChild("head");
        salt = shell.getChild("salt");
        for (int i = 0; i < 4; i++) feet[i] = root.getChild("foot" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var shell = mesh.getRoot().addOrReplaceChild("shell", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7, -7, -8, 14, 7, 16)
                .texOffs(0, 24).addBox(-8, -0.12F, -7.85F, 16, 3, 16),
                PartPose.offset(0, 17.5F, 0));
        shell.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 44).addBox(-3.5F, -2.5F, -6, 7, 5, 7), PartPose.offset(0, 0, -7));
        var crest = shell.addOrReplaceChild("salt", CubeListBuilder.create().texOffs(0, 56)
                .addBox(-6.5F, -7, 0, 13, 7, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(0, -6.92F, 1));
        for (int side : new int[] {-1, 1}) {
            crest.addOrReplaceChild("crown" + side, CubeListBuilder.create().texOffs(16, 56).mirror(side < 0)
                    .addBox(-4, -5, 0, 8, 5, 0, EnumSet.of(Direction.NORTH)),
                    PartPose.offsetAndRotation(side * 3.15F, 0, -0.2F, 0, side * 1.16F, 0));
        }
        for (int n = 0; n < 4; n++) {
            int sign = n % 2 == 0 ? 1 : -1;
            mesh.getRoot().addOrReplaceChild("foot" + n, CubeListBuilder.create().texOffs(28, 44)
                    .mirror(sign < 0).addBox(-2, -0.65F, -3, 4, 4, 6),
                    PartPose.offsetAndRotation(sign * 6, 20.65F, n < 2 ? -5 : 5, 0, sign * (n < 2 ? -0.27F : 0.24F), 0));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(Saltback mob, float stride, float amount, float age, float yaw, float pitch) {
        float breath = Mth.sin((age + mob.getId()) * Mth.TWO_PI / 80);
        float step = stride * 1.6F;
        shell.y = 17.5F + breath * 0.12F;
        shell.zRot = Mth.sin(step) * amount * 0.032F;
        salt.visible = mob.encrusted();
        head.yRot = Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.48F, 0.48F);
        head.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.32F, 0.32F) + breath * 0.045F;
        for (int i = 0; i < feet.length; i++) {
            float phase = step + (i == 1 || i == 2 ? Mth.PI : 0);
            feet[i].xRot = Mth.sin(phase) * amount * 0.3F;
            feet[i].y = 20.65F - Math.max(0, Mth.cos(phase)) * amount * 0.9F;
        }
    }
}
