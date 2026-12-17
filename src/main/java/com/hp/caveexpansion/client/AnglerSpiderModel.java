package com.hp.caveexpansion.client;

import java.util.EnumSet;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import org.jspecify.annotations.Nullable;

final class AnglerSpiderModel extends EntityModel<AnglerSpiderModel.State> {
    static final class State extends LivingEntityRenderState {
        float coiled;
        float hanging;
        boolean anchored;
        boolean pendantVisible;
        float attackTime;
        AnglerSpiderRenderer.@Nullable SilkState silk;
    }

    private static final String[] PAIRS = {"hook", "fore", "hind", "brace"};
    private static final float[] SPREAD = {50, 19, -19, -50};
    private final ModelPart mantle, mask, jaws, spool;
    private final ModelPart[] thighs = new ModelPart[8], knees = new ModelPart[8];
    final ModelPart pendant, cocoon;

    AnglerSpiderModel(ModelPart root) {
        super(root);
        cocoon = root.getChild("cocoon");
        mantle = root.getChild("mantle");
        mask = mantle.getChild("mask");
        jaws = mask.getChild("fangs");
        pendant = mask.getChild("pendant");
        spool = mantle.getChild("spool");
        for (int i = 0; i < 8; i++) {
            String name = PAIRS[i / 2] + (i % 2 == 0 ? "_l" : "_r");
            thighs[i] = mantle.getChild(name);
            knees[i] = thighs[i].getChild(name + "_tibia");
        }
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var flat = EnumSet.of(Direction.NORTH);
        mesh.getRoot().addOrReplaceChild("cocoon", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-6, -5, -6, 12, 10, 12)
                .texOffs(0, 24).addBox(-4.5F, -8, -4.5F, 9, 3, 9)
                .texOffs(0, 37).addBox(-4.5F, 5, -4.5F, 9, 3, 9), PartPose.offset(0, 0, 0));
        var mantle = mesh.getRoot().addOrReplaceChild("mantle", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -3, -4, 8, 6, 8), PartPose.offset(0, 17, 0));
        var face = mantle.addOrReplaceChild("mask", CubeListBuilder.create().texOffs(34, 0)
                .addBox(-4.5F, -2.5F, -4.75F, 9, 5, 5), PartPose.offset(0, 0, -3.75F));
        face.addOrReplaceChild("fangs", CubeListBuilder.create().texOffs(42, 12)
                .addBox(-5, -0.5F, 0, 10, 5, 0, flat),
                PartPose.offsetAndRotation(0, 1.25F, -4.65F, 13 * Mth.DEG_TO_RAD, 0, 0));
        face.addOrReplaceChild("pendant", CubeListBuilder.create().texOffs(52, 27)
                .addBox(-1.5F, 0, -1.5F, 3, 3, 3), PartPose.offset(0, 2.3F, -3.25F));
        var spool = mantle.addOrReplaceChild("spool", CubeListBuilder.create()
                .texOffs(0, 15).addBox(-5, -5, 0, 10, 9, 11)
                .texOffs(45, 18).addBox(-3, -2.5F, 10.5F, 6, 4, 3),
                PartPose.offsetAndRotation(0, 0, 3, 10 * Mth.DEG_TO_RAD, 0, 0));
        spool.addOrReplaceChild("combs", CubeListBuilder.create().texOffs(54, 12)
                .addBox(-4, -3, 0, 8, 5, 0, flat),
                PartPose.offsetAndRotation(0, -1, 12.75F, 19 * Mth.DEG_TO_RAD, 0, 0));
        for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            int row = i / 2;
            boolean outer = row == 0 || row == 3;
            int length = outer ? 9 : 10;
            String name = PAIRS[row] + (side > 0 ? "_l" : "_r");
            var thigh = mantle.addOrReplaceChild(name, CubeListBuilder.create().texOffs(0, 36)
                    .addBox(side > 0 ? 0 : -9, -1, -1, 9, 2, 2),
                    PartPose.offsetAndRotation(side * 3.25F, 0.1F, 2 * row - 3, 0,
                            SPREAD[row] * side * Mth.DEG_TO_RAD, -33 * side * Mth.DEG_TO_RAD));
            thigh.addOrReplaceChild(name + "_tibia", CubeListBuilder.create()
                    .texOffs(24, outer ? 37 : 50).addBox(-1, -0.5F, -1, 2, length, 2)
                    .texOffs(side > 0 ? 35 : 39, 40).addBox(-1.5F, length - 1.25F, 0, 3, 4, 0, flat),
                    PartPose.offsetAndRotation(side * 9, 0, 0, 0, 0, (outer ? 4 : 8) * side * Mth.DEG_TO_RAD));
        }
        return LayerDefinition.create(mesh, 64, 64);
    }

    private static float ease(float t) {
        float u = Mth.clamp(t, 0, 1);
        return u * u * (3 - 2 * u);
    }

    private static float quadOut(float t) {
        float r = 1 - Mth.clamp(t, 0, 1);
        return 1 - r * r;
    }

    private static float snapOut(float t) {
        float r = 1 - Mth.clamp(t, 0, 1);
        return 1 - r * r * r;
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos;
        float amount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        float attackTime = state.attackTime;
        float fold = state.coiled;
        float hang = state.hanging;
        float flip = 1 - 2 * hang;
        float walk = state.anchored ? 0 : amount;

        // 地面扑咬与悬吊进食共用的非线性捕食突刺：高抬镰钩张颚 -> 爆发前冲抱杀咬合 -> 平顺回位。
        float biteCoil = 0, biteStrike = 0;
        if (attackTime > 0) {
            if (attackTime < 0.26F) {
                biteCoil = quadOut(attackTime / 0.26F);
            } else if (attackTime < 0.52F) {
                biteStrike = snapOut((attackTime - 0.26F) / 0.26F);
                biteCoil = 1 - biteStrike;
            } else {
                biteStrike = 1 - ease((attackTime - 0.52F) / 0.48F);
            }
        }

        mantle.zRot = hang * Mth.PI;
        mantle.xRot = flip * (-0.19F * biteCoil + 0.24F * biteStrike);
        mantle.y = 17 - walk * Math.abs(Mth.sin(stride * 1.4F)) * 0.7F
                + hang * (-0.7F * biteCoil + 1.6F * biteStrike)
                + (1 - hang) * (-0.55F * biteCoil + 0.45F * biteStrike);
        mantle.z = 1.25F * biteCoil - 2.6F * biteStrike;

        mask.yRot = Mth.clamp(yaw, -32, 32) * Mth.DEG_TO_RAD * flip;
        mask.xRot = Mth.lerp(hang, Mth.clamp(pitch, -15, 32) * Mth.DEG_TO_RAD, -0.32F - 0.18F * fold)
                + flip * (-0.14F * biteCoil + 0.20F * biteStrike);
        mask.z = -3.75F + 0.65F * biteCoil - 1.85F * biteStrike;

        jaws.xRot = 0.225F - fold * 0.54F + 0.08F * Mth.sin(age * 0.18F)
                - 0.56F * biteCoil + 0.72F * biteStrike;
        spool.xRot = 0.1745F + 0.04F * Mth.sin(age * 0.12F) + fold * 0.23F
                - 0.14F * biteCoil + 0.30F * biteStrike;

        cocoon.visible = false;
        pendant.visible = state.pendantVisible;
        for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? 1 : -1, row = i / 2;
            float beat = stride * 1.45F + ((row + i) % 2) * Mth.PI;
            float hookYaw = row == 0 ? (0.18F * biteCoil + 0.28F * biteStrike)
                    : row == 1 ? (0.10F * biteCoil + 0.20F * biteStrike)
                    : (0.08F * biteCoil - 0.18F * biteStrike);
            float hookLift = row == 0 ? (-0.60F * biteCoil + 0.24F * biteStrike)
                    : row == 1 ? (-0.36F * biteCoil + 0.16F * biteStrike)
                    : (-0.10F * biteCoil + 0.08F * biteStrike);
            float tibiaClamp = row == 0 ? (-0.34F * biteCoil + 0.56F * biteStrike)
                    : row == 1 ? (-0.20F * biteCoil + 0.38F * biteStrike)
                    : (0.10F * biteCoil - 0.12F * biteStrike);

            thighs[i].yRot = side * (SPREAD[row] * Mth.DEG_TO_RAD + hookYaw) + Mth.cos(beat) * 0.34F * walk;
            thighs[i].zRot = side * (-0.576F - 0.33F * fold - Math.max(0, Mth.sin(beat)) * walk * 0.3F + hookLift);
            knees[i].zRot = side * ((row == 0 || row == 3 ? 0.07F : 0.14F) + fold * 1.06F
                    + hang * Mth.sin(age * 0.13F + row) * 0.07F + tibiaClamp);
        }
    }
}
