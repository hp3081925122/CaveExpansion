package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.VenomWeaver;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.util.Mth;

import static net.minecraft.util.Mth.DEG_TO_RAD;

final class VenomWeaverModel extends EntityModel<VenomWeaverModel.State> {
    static final class State extends LivingEntityRenderState {
        float hanging;
        float attackTime = -1;
        boolean hasAnchor;
        float anchorX;
        float anchorY;
        float anchorZ;
        float lineWidth = 1.0F;
    }

    private static final int[] SPREAD = {53, 20, -16, -49};
    private final ModelPart body, sac, head, left, right;
    private final ModelPart[] legs = new ModelPart[8], shins = new ModelPart[8];

    VenomWeaverModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        sac = body.getChild("sac");
        head = body.getChild("head");
        left = head.getChild("jaw_l");
        right = head.getChild("jaw_r");
        for (int i = 0; i < 8; i++) {
            String part = "leg" + (i / 2) + (i % 2 == 0 ? "l" : "r");
            legs[i] = body.getChild(part);
            shins[i] = legs[i].getChild(part + "_shin");
        }
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        // 胸甲与毒囊略微下移，避免与下颌、腹甲的底面重叠闪烁。
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(56, 0).addBox(-5, -3.875F, -5, 10, 8, 10), PartPose.offset(0, 14.4F, 0));
        body.addOrReplaceChild("sac", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-7, -6, -1, 14, 12, 14)
                .texOffs(78, 27).addBox(-5, -7.2F, 1, 10, 3, 10)
                .texOffs(92, 44).addBox(-3, 1.25F, 10.5F, 6, 5, 5), PartPose.offsetAndRotation(0, -1.3F, 4, 9 * DEG_TO_RAD, 0, 0));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 27).addBox(-6, -4, -7, 12, 8, 8)
                .texOffs(42, 28).addBox(-5, -5.5F, -7.35F, 10, 3, 7), PartPose.offset(0, 0, -4));
        head.addOrReplaceChild("jaw_l", CubeListBuilder.create()
                .texOffs(68, 44).addBox(-1.5F, -1, -2, 3, 4, 3)
                .texOffs(82, 44).addBox(-1, 2, -1.8F, 2, 4, 2), PartPose.offsetAndRotation(2.75F, 2.6F, -6.5F, -12 * DEG_TO_RAD, 0, -9 * DEG_TO_RAD));
        head.addOrReplaceChild("horn_l", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-1.5F, -1.5F, -1, 3, 3, 9), PartPose.offsetAndRotation(4.8F, -2.3F, -3, 28 * DEG_TO_RAD, 17 * DEG_TO_RAD, 0));
        head.addOrReplaceChild("jaw_r", CubeListBuilder.create()
                .texOffs(68, 44).addBox(-1.5F, -1, -2, 3, 4, 3)
                .texOffs(82, 44).addBox(-1, 2, -1.8F, 2, 4, 2), PartPose.offsetAndRotation(-2.75F, 2.6F, -6.5F, -12 * DEG_TO_RAD, 0, 9 * DEG_TO_RAD));
        head.addOrReplaceChild("horn_r", CubeListBuilder.create()
                .texOffs(0, 59).addBox(-1.5F, -1.5F, -1, 3, 3, 9), PartPose.offsetAndRotation(-4.8F, -2.3F, -3, 28 * DEG_TO_RAD, -17 * DEG_TO_RAD, 0));
        for (int side : new int[]{1, -1}) {
            for (int i = 0; i < 4; i++) {
                String name = "leg" + i + (side == 1 ? "l" : "r");
                var leg = body.addOrReplaceChild(name, CubeListBuilder.create()
                        .texOffs(0, 44).addBox(side == 1 ? 0 : -9, -1.5F, -1.5F, 9, 3, 3),
                        PartPose.offsetAndRotation(side * 3.5F, 0.3F, i * 2.4F - 3.9F,
                                0, side * SPREAD[i] * DEG_TO_RAD, -26 * side * DEG_TO_RAD));
                leg.addOrReplaceChild(name + "_shin", CubeListBuilder.create()
                        .texOffs(26, 44).addBox(-2, -2, -2, 4, 4, 4)
                        .texOffs(44, 44).addBox(-1.5F, 0.5F, -1.5F, 3, 9, 3)
                        .texOffs(58, 44).addBox(-1, 7.7F, -1, 2, 6, 2),
                        PartPose.offsetAndRotation(side * 8.6F, 0, 0, 0, 0, 12 * side * DEG_TO_RAD));
            }
        }
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static float quadOut(float t) {
        float r = 1 - Mth.clamp(t, 0, 1);
        return 1 - r * r;
    }

    private static float snapOut(float t) {
        float r = 1 - Mth.clamp(t, 0, 1);
        return 1 - r * r * r;
    }

    private static float smooth(float t) {
        float u = Mth.clamp(t, 0, 1);
        return u * u * (3 - 2 * u);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos;
        float amount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        float hang = state.hanging;
        float flip = 1 - 2 * hang;
        float time = state.attackTime;
        float breath = Mth.sin(age * 0.13F);

        float silkCoil = 0, silkSpit = 0, venomCoil = 0, venomSpit = 0, churn = 0;
        if (time >= 0) {
            if (time < 9.2F) {
                silkCoil = quadOut(time / 9.2F);
            } else if (time < VenomWeaver.SILK_AT) {
                silkSpit = snapOut((time - 9.2F) / (VenomWeaver.SILK_AT - 9.2F));
                silkCoil = 1 - silkSpit;
            } else if (time < 16.0F) {
                silkSpit = 1 - smooth((time - VenomWeaver.SILK_AT) / 5.0F);
            } else if (time < 27.0F) {
                venomCoil = quadOut((time - 16.0F) / 11.0F);
                churn = Mth.sin((time - 16.0F) * 2.3F) * venomCoil;
            } else if (time < VenomWeaver.VENOM_AT) {
                venomSpit = snapOut((time - 27.0F) / (VenomWeaver.VENOM_AT - 27.0F));
                venomCoil = 1 - venomSpit;
            } else {
                venomSpit = 1 - smooth((time - VenomWeaver.VENOM_AT) / 7.0F);
            }
        }

        float coil = silkCoil + 1.35F * venomCoil;
        float spit = silkSpit + 1.45F * venomSpit;

        body.zRot = Mth.PI * hang;
        // 蓄压时后缩压腹，吐射瞬间整躯猛然前扑并带动腹囊急剧收缩挤压。
        body.xRot += flip * (-10.0F * coil + 13.0F * spit) * DEG_TO_RAD;
        body.y += flip * (0.9F * coil - 0.6F * spit);
        body.z += 1.85F * coil - 2.65F * spit;

        head.xRot = flip * (Mth.clamp(pitch, -22, 35) * DEG_TO_RAD + (-15.0F * coil + 18.0F * spit) * DEG_TO_RAD);
        head.yRot = flip * (Mth.clamp(yaw, -25, 25) * DEG_TO_RAD + 2.5F * churn * DEG_TO_RAD);
        head.z += 0.9F * coil - 1.35F * spit;

        float jawSpread = (36.0F * silkCoil - 14.0F * silkSpit + 48.0F * venomCoil - 20.0F * venomSpit + 4.0F * churn) * DEG_TO_RAD;
        left.zRot -= jawSpread + 0.045F * breath;
        right.zRot += jawSpread + 0.045F * breath;
        left.xRot += (-14.0F * coil + 18.0F * spit) * DEG_TO_RAD;
        right.xRot += (-14.0F * coil + 18.0F * spit) * DEG_TO_RAD;

        sac.xRot += 0.035F * breath + (14.0F * silkCoil - 10.0F * silkSpit + 24.0F * venomCoil - 22.0F * venomSpit + 3.5F * churn) * DEG_TO_RAD;
        float sacPulse = 0.025F * breath + 0.11F * silkCoil - 0.10F * silkSpit + 0.25F * venomCoil + 0.04F * churn - 0.16F * venomSpit;
        sac.xScale = sac.yScale = 1 + sacPulse;
        sac.zScale = 1 + 0.55F * sacPulse;

        float combatSuppress = Mth.clamp(coil + spit, 0, 1);
        for (int i = 0; i < 8; i++) {
            int side = i % 2 == 0 ? 1 : -1;
            int pair = i / 2;
            float beat = stride * 1.5F + (pair + i) % 2 * Mth.PI;
            float walkAmt = amount * (1 - hang) * (1 - 0.7F * combatSuppress);
            float lift = Math.max(0, Mth.sin(beat)) * walkAmt;

            // 前两对步足在蓄力时高举张开、吐射时向前猛扑；后两对步足同步屈膝蹬撑缓冲后坐力。
            float foreWeight = pair == 0 ? 1.0F : pair == 1 ? 0.55F : -0.35F;
            legs[i].yRot += Mth.cos(beat) * walkAmt * 0.36F
                    + side * (22.0F * coil * foreWeight - 18.0F * spit * foreWeight) * DEG_TO_RAD;
            legs[i].zRot -= side * (lift * 0.34F + (24.0F * coil * Math.max(0.2F, foreWeight) - 16.0F * spit * foreWeight) * DEG_TO_RAD);
            shins[i].zRot += side * (0.42F * lift + (30.0F * coil * Math.max(0.25F, foreWeight) - 22.0F * spit * foreWeight) * DEG_TO_RAD);
        }
    }
}
