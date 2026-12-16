package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LanternMimic;
import java.util.EnumSet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class LanternMimicModel extends HierarchicalModel<LanternMimic> {
    private static final float DEG = Mth.DEG_TO_RAD;
    private final ModelPart root, heart, face, stalk;
    private final ModelPart[] husks = new ModelPart[2], veils = new ModelPart[2], mandibles = new ModelPart[2];
    private final ModelPart[] hooks = new ModelPart[2], knees = new ModelPart[2], spurs = new ModelPart[2];

    LanternMimicModel(ModelPart root) {
        this.root = root;
        heart = root.getChild("heart");
        face = heart.getChild("face");
        stalk = heart.getChild("stalk");
        for (int i = 0; i < 2; i++) {
            String suffix = i == 0 ? "_l" : "_r";
            husks[i] = heart.getChild("husk" + suffix);
            veils[i] = heart.getChild("veil" + suffix);
            mandibles[i] = face.getChild("biter" + suffix);
            hooks[i] = heart.getChild("hook" + suffix);
            knees[i] = heart.getChild("knee" + suffix);
            spurs[i] = heart.getChild("spur" + suffix);
        }
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var thin = EnumSet.of(Direction.NORTH);
        var heart = mesh.getRoot().addOrReplaceChild("heart", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-3, -3, -2.5F, 6, 6, 5)
                .texOffs(0, 12).addBox(-2.5F, -1.5F, 1.1F, 5, 5, 3)
                .texOffs(18, 12).addBox(-1.5F, 3.25F, 1.65F, 3, 2, 2)
                .texOffs(46, 0).addBox(-2, -5.25F, -2, 4, 3, 4), PartPose.offset(0, 16.5F, 0));
        var stalk = heart.addOrReplaceChild("stalk", CubeListBuilder.create().texOffs(46, 9)
                .addBox(-0.5F, -4, -0.5F, 1, 4, 1), PartPose.offset(0, -4.5F, 0));
        var face = heart.addOrReplaceChild("face", CubeListBuilder.create().texOffs(24, 0)
                .addBox(-3, 0.2F, -3.13F, 6, 4, 4), PartPose.offset(0, 1.1F, -0.65F));
        for (int side : new int[]{1, -1}) {
            boolean left = side > 0;
            String suffix = left ? "_l" : "_r";
            stalk.addOrReplaceChild("sepal" + suffix, CubeListBuilder.create().texOffs(left ? 30 : 37, 32)
                    .addBox(left ? 0 : -6, -3.35F, 0, 6, 5, 0, thin),
                    PartPose.offsetAndRotation(0, -0.65F, 0, (left ? -9 : 7) * DEG, (left ? -14 : 16) * DEG, 15 * side * DEG));
            face.addOrReplaceChild("biter" + suffix, CubeListBuilder.create().texOffs(left ? 46 : 50, 32)
                    .addBox(left ? -0.85F : -2.15F, -0.6F, 0, 3, 4, 0, thin),
                    PartPose.offsetAndRotation(side, 3.4F, -3.01F, -16 * DEG, 0, -11 * side * DEG));
            heart.addOrReplaceChild("husk" + suffix, CubeListBuilder.create()
                    .texOffs(left ? 30 : 52, left ? 10 : 9).addBox(left ? -2.2F : -0.8F, 0.05F, -2.57F, 3, 7, 2)
                    .texOffs(left ? 0 : 9, 21).addBox(left ? -2.2F : 0.2F, -1.86F, -2.13F, 2, 2, 2)
                    .texOffs(left ? 18 : 25, 21).addBox(left ? -2.2F : 0.2F, 6.55F, -2, 2, 2, 1)
                    .texOffs(left ? 32 : 46, 20).addBox(left ? 0.71F : -1.71F, 0.1F, -0.62F, 1, 5, 5),
                    PartPose.offset(side * 2.2F, -1.6F, -3.35F));
            heart.addOrReplaceChild("veil" + suffix, CubeListBuilder.create().texOffs(left ? 0 : 14, 32)
                    .addBox(left ? 0 : -10, -1.6F, 0, 10, 7, 0, thin),
                    PartPose.offsetAndRotation(side * 2.3F, -2.5F, left ? 3.8F : 3.88F, 0, 0, 78 * side * DEG));
            heart.addOrReplaceChild("hook" + suffix, CubeListBuilder.create().texOffs(left ? 0 : 8, 41)
                    .addBox(left ? -0.4F : -6.6F, -1.25F, 0, 7, 6, 0, thin),
                    PartPose.offsetAndRotation(side * 2.85F, 1.1F, -2.42F, 0, 0, 65 * side * DEG));
            heart.addOrReplaceChild("knee" + suffix, CubeListBuilder.create().texOffs(left ? 16 : 24, 41)
                    .addBox(left ? -0.2F : -6.8F, -1.5F, 0, 7, 5, 0, thin),
                    PartPose.offsetAndRotation(side * 2.85F, 0, -0.64F, 0, 0, 77 * side * DEG));
            heart.addOrReplaceChild("spur" + suffix, CubeListBuilder.create().texOffs(left ? 32 : 40, 41)
                    .addBox(left ? -0.3F : -6.7F, -1.9F, 0, 7, 6, 0, thin),
                    PartPose.offsetAndRotation(side * 2.75F, -1.1F, 1.24F, 0, 0, 85 * side * DEG));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public ModelPart root() {
        return root;
    }

    @Override
    public void setupAnim(LanternMimic insect, float stride, float amount, float age, float yaw, float pitch) {
        float spread = insect.opened(age - insect.tickCount);
        float flying = insect.wingBeat(age - insect.tickCount);
        float pulse = Mth.sin(age * 0.17F + insect.getId());
        float flap = Mth.cos(age * 2.0944F);
        float unfold = Mth.clamp(spread * 1.5F - 0.5F, 0, 1);
        heart.xRot = (10 * spread + 15 * flying) * DEG;
        heart.zRot = DEG * (1.9F * pulse + flying * Mth.sin(age * 0.42F) * 4);
        heart.y = 16.5F - 0.4F * flying * Mth.cos(age * 1.0472F);
        face.z = -0.65F - 1.28F * unfold;
        face.y = 1.1F - 0.25F * unfold;
        face.xRot = -15 * DEG * flying;
        stalk.xRot = 56 * DEG * spread;
        for (int i = 0; i < 2; i++) {
            int side = i == 0 ? 1 : -1;
            husks[i].zRot = -(74 + 3 * flying * flap) * spread * side * DEG;
            husks[i].yRot = -12 * spread * side * DEG;
            husks[i].xRot = 9 * spread * DEG;
            veils[i].zRot = (78 - 96 * unfold - 32 * flap * flying) * side * DEG;
            veils[i].yRot = -(14 * unfold + 19 * flap * flying) * side * DEG;
            mandibles[i].xRot = -(16 + 9 * unfold) * DEG;
            mandibles[i].zRot = -(11 + 15 * unfold * Mth.sin(age * 1.08F)) * side * DEG;
            hooks[i].zRot = (65 - 42 * unfold) * side * DEG;
            hooks[i].yRot = 38 * side * DEG * unfold;
            hooks[i].xRot = -14 * DEG * unfold;
            knees[i].zRot = (77 - 66 * spread + 17 * flying) * side * DEG;
            spurs[i].zRot = (85 - 84 * spread + 7 * flying) * side * DEG;
            spurs[i].yRot = -31 * side * DEG * spread;
            spurs[i].xRot = 10 * DEG * spread;
        }
    }
}
