package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.SaltMimic;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class SaltMimicModel extends HierarchicalModel<SaltMimic> {
    private final ModelPart root, lid, face, feet;
    private final ModelPart[] limbs = new ModelPart[4];

    SaltMimicModel(ModelPart root) {
        this.root = root;
        lid = root.getChild("cap");
        face = root.getChild("jaw");
        feet = root.getChild("feet");
        for (int i = 0; i < limbs.length; i++) limbs[i] = feet.getChild("leg" + i);
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        root.addOrReplaceChild("cap", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8, -6, -15, 16, 6, 16)
                .texOffs(0, 43).addBox(-6, -0.1F, -14, 12, 3, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offset(0, 15, 7));
        root.addOrReplaceChild("jaw", CubeListBuilder.create()
                .texOffs(0, 22).addBox(-8, 0, -15, 16, 5, 16)
                .texOffs(14, 43).addBox(-6, -2.9F, -14.45F, 12, 3, 0, EnumSet.of(Direction.NORTH))
                .texOffs(0, 47).addBox(-6, -4.5F, -10, 12, 5, 9), PartPose.offset(0, 15, 7));
        var feet = root.addOrReplaceChild("feet", CubeListBuilder.create(), PartPose.offset(0, 18.8F, 0));
        for (int i = 0; i < 4; i++) {
            feet.addOrReplaceChild("leg" + i, CubeListBuilder.create().texOffs(44, 45).mirror(i % 2 == 0)
                    .addBox(-2, -1, -2, 4, 6, 4), PartPose.offset(i % 2 == 0 ? 5 : -5, 0, i < 2 ? -4.5F : 4.5F));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override public ModelPart root() { return root; }

    @Override public void setupAnim(SaltMimic mob, float stride, float amount, float age, float yaw, float pitch) {
        int state = mob.action();
        float t = mob.elapsed() + age - mob.tickCount;
        float rise = state == SaltMimic.SEALED ? 0 : state == SaltMimic.CRACK ? Mth.clamp(t / 14, 0, 1) : 1;
        float bite = Mth.sin(mob.getAttackAnim(age - mob.tickCount) * Mth.PI);
        lid.y = face.y = Mth.lerp(rise, 19, 15);
        lid.xRot = -0.55F * rise * (1 - bite);
        if (state == SaltMimic.CRACK && t < 9) lid.xRot += Mth.sin(t * 3) * 0.045F;
        if (state == SaltMimic.REEL) lid.xRot = -0.82F + 0.13F * Mth.sin(t * 0.64F);
        face.xRot = 0.08F * rise * (1 - bite);
        feet.visible = rise > 0;
        feet.yScale = Math.max(0.01F, rise);
        feet.y = 24 - 5.1F * rise;
        for (int i = 0; i < limbs.length; i++) {
            limbs[i].xRot = Mth.cos(stride * 0.76F + (i == 0 || i == 3 ? 0 : Mth.PI)) * amount * 0.71F;
            limbs[i].zRot = (i % 2 == 0 ? -0.17F : 0.17F);
        }
    }
}
