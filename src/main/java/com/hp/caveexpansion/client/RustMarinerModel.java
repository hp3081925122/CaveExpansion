package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.RustMariner;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class RustMarinerModel extends HierarchicalModel<RustMariner> {
    private final ModelPart root, head, rope, anchor, jaw;
    private final ModelPart[] arms = new ModelPart[2], legs = new ModelPart[2];

    RustMarinerModel(ModelPart root) {
        this.root = root;
        head = root.getChild("head");
        jaw = head.getChild("jaw");
        rope = root.getChild("chain");
        anchor = root.getChild("anchor");
        for (int i = 0; i < 2; i++) {
            arms[i] = root.getChild("arm" + i);
            legs[i] = root.getChild("leg" + i);
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("jacket", CubeListBuilder.create().texOffs(0, 18)
                .addBox(-4.5F, -1, -3, 9, 12, 6).texOffs(0, 36)
                .addBox(-5, 7, -3.5F, 10, 3, 7), PartPose.offset(0, 2, 0));
        var head = root.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -7, -6, 10, 7, 9)
                .texOffs(38, 0).addBox(-3.5F, -9, -4, 7, 2, 7)
                .texOffs(38, 9).addBox(-4.5F, -10.5F, -3, 4, 3, 4)
                .texOffs(57, 9).addBox(1, -9.5F, -6, 8, 5, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offset(0, 1.5F, -1));
        head.addOrReplaceChild("jaw", CubeListBuilder.create().texOffs(0, 46)
                .addBox(-4, -0.3F, -6.3F, 8, 3, 6), PartPose.offset(0, -0.6F, 0));
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            root.addOrReplaceChild("arm" + i, CubeListBuilder.create().texOffs(30, 18).mirror(i != 0)
                    .addBox(-2, -2, -2.5F, 4, 13, 5), PartPose.offset(side * 6.5F, 3, 0));
            root.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(48, 18).mirror(i != 0)
                    .addBox(-2, -1, -2.5F, 4, 13, 5), PartPose.offset(side * 2.25F, 12, 0));
        }
        root.addOrReplaceChild("anchor", CubeListBuilder.create()
                .texOffs(68, 0).addBox(-7.5F, -4, 0, 15, 16, 0, EnumSet.of(Direction.NORTH))
                .texOffs(68, 18).addBox(-1, -0.5F, -1, 2, 10, 2), PartPose.offset(-6.5F, 10, -8));
        root.addOrReplaceChild("chain", CubeListBuilder.create()
                .texOffs(34, 36).addBox(-0.5F, -0.5F, -16, 1, 1, 16), PartPose.offset(0, 7, -5));
        return LayerDefinition.create(mesh, 96, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(RustMariner mob, float stride, float amount, float age, float yaw, float pitch) {
        float partial = age - mob.tickCount, t = mob.elapsed() + partial;
        boolean casting = mob.action() == 1;
        float length = casting ? mob.reach(t) : 0;
        float ready = casting ? Mth.sin(Math.min(1, t / RustMariner.RECOVER) * Mth.PI) : 0;
        float attack = Mth.sin(mob.getAttackAnim(partial) * Mth.PI);
        head.yRot = casting ? 0 : Mth.clamp(yaw * Mth.DEG_TO_RAD, -0.78F, 0.78F);
        head.xRot = Mth.clamp(pitch * Mth.DEG_TO_RAD, -0.44F, 0.44F);
        legs[0].xRot = Mth.cos(stride * 0.65F) * amount * 0.73F;
        legs[1].xRot = -legs[0].xRot;
        arms[0].xRot = -0.2F - legs[0].xRot - attack * 1.45F - ready * 0.85F;
        arms[1].xRot = -0.7F - ready * 0.85F;
        arms[1].yRot = -0.51F * ready;
        jaw.xRot = 0.16F * ready + 0.27F * attack;
        anchor.x = Mth.lerp(ready, -6.5F, 0);
        anchor.y = Mth.lerp(ready, 10.5F, 7);
        anchor.z = length > 0.55F ? -16 * length : -8.2F - 2 * ready;
        anchor.zRot = -0.26F * (1 - ready);
        rope.visible = length > 0.55F;
        rope.zScale = Math.max(0.02F, length - 5F / 16F);
    }
}
