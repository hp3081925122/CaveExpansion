package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GloamOwl;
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

final class GloamOwlModel extends EntityModel<GloamOwlModel.State> {
    static final class State extends LivingEntityRenderState {
        int entityId;
        float spread;
        float dive;
        float brake;
        float grounded = 1.0F;
        float glide;
        float bank;
        float flapPhase;
        float actionAge;
        float preenSide = 1.0F;
        byte action;
    }

    private static final float DEG = Mth.DEG_TO_RAD;
    private final ModelPart body, head, lids, beak;
    private final ModelPart[] tufts = new ModelPart[2], wings = new ModelPart[2], feathers = new ModelPart[2];
    private final ModelPart[] feet = new ModelPart[2], toes = new ModelPart[2], tails = new ModelPart[3];

    GloamOwlModel(ModelPart base) {
        super(base);
        body = base.getChild("body");
        head = body.getChild("head");
        lids = head.getChild("lids");
        beak = head.getChild("beak");
        for (int i = 0; i < 2; i++) {
            String side = i == 0 ? "l" : "r";
            tufts[i] = head.getChild("tuft_" + side);
            wings[i] = body.getChild("wing_" + side);
            feathers[i] = wings[i].getChild("flight_" + side);
            feet[i] = body.getChild("foot_" + side);
            toes[i] = feet[i].getChild("toes_" + side);
        }
        for (int i = 0; i < 3; i++) {
            tails[i] = body.getChild("tail_" + i);
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var body = root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -4, -3.5F, 8, 9, 7),
                PartPose.offsetAndRotation(0, 16.5F, 0, 0, 0, 0));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(32, 0)
                .addBox(-5, -4, -4, 10, 8, 8),
                PartPose.offsetAndRotation(0, -5.7F, -1.6F, 0, 0, 0));
        head.addOrReplaceChild("beak", CubeListBuilder.create().texOffs(70, 0)
                .addBox(-1, -0.8F, -1.3F, 2, 2, 2),
                PartPose.offsetAndRotation(0, 1.6F, -4.1F, 16 * DEG, 0, 0));
        head.addOrReplaceChild("lids", CubeListBuilder.create().texOffs(80, 0)
                .addBox(-4, -1, 0, 8, 3, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0, 0, -4.05F, 0, 0, 0));
        head.addOrReplaceChild("tuft_l", CubeListBuilder.create().texOffs(70, 6)
                .addBox(-2, -4, 0, 4, 5, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(3.3F, -3.25F, -2.7F, -14 * DEG, 0, 22 * DEG));
        var foot_l = body.addOrReplaceChild("foot_l", CubeListBuilder.create().texOffs(0, 19)
                .addBox(-1, 0, -1, 2, 3, 2),
                PartPose.offsetAndRotation(2, 4.4F, -0.4F, 0, 0, 0));
        foot_l.addOrReplaceChild("toes_l", CubeListBuilder.create().texOffs(9, 18)
                .addBox(-1.5F, 0, -2.4F, 3, 1, 4),
                PartPose.offsetAndRotation(0, 2.1F, 0, 0, 0, 0));
        var wing_l = body.addOrReplaceChild("wing_l", CubeListBuilder.create().texOffs(0, 26)
                .addBox(-1, 0, -3, 2, 8, 6),
                PartPose.offsetAndRotation(4.35F, -3.5F, 0.15F, 22 * DEG, 0, -5 * DEG));
        wing_l.addOrReplaceChild("flight_l", CubeListBuilder.create().texOffs(33, 18)
                .addBox(0, -0.3F, -2.9F, 0, 14, 7, EnumSet.of(Direction.WEST)),
                PartPose.offsetAndRotation(0, 7, 0, 62 * DEG, 0, 0));
        head.addOrReplaceChild("tuft_r", CubeListBuilder.create().texOffs(74, 6)
                .addBox(-2, -4, 0, 4, 5, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(-3.3F, -3.25F, -2.7F, -14 * DEG, 0, -22 * DEG));
        var foot_r = body.addOrReplaceChild("foot_r", CubeListBuilder.create().texOffs(0, 19)
                .addBox(-1, 0, -1, 2, 3, 2),
                PartPose.offsetAndRotation(-2, 4.4F, -0.4F, 0, 0, 0));
        foot_r.addOrReplaceChild("toes_r", CubeListBuilder.create().texOffs(9, 18)
                .addBox(-1.5F, 0, -2.4F, 3, 1, 4),
                PartPose.offsetAndRotation(0, 2.1F, 0, 0, 0, 0));
        var wing_r = body.addOrReplaceChild("wing_r", CubeListBuilder.create().texOffs(16, 26)
                .addBox(-1, 0, -3, 2, 8, 6),
                PartPose.offsetAndRotation(-4.35F, -3.5F, 0.15F, 22 * DEG, 0, 5 * DEG));
        wing_r.addOrReplaceChild("flight_r", CubeListBuilder.create().texOffs(48, 18)
                .addBox(0, -0.3F, -2.9F, 0, 14, 7, EnumSet.of(Direction.WEST)),
                PartPose.offsetAndRotation(0, 7, 0, 62 * DEG, 0, 0));
        body.addOrReplaceChild("tail_1", CubeListBuilder.create().texOffs(68, 20)
                .addBox(-1.5F, 0, 0, 3, 10, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0, 2.9F, 3.1F, 65 * DEG, 0, 0));
        body.addOrReplaceChild("tail_2", CubeListBuilder.create().texOffs(71, 20)
                .addBox(-1.5F, 0, 0, 3, 8, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(2.25F, 2.9F, 3.4F, 62 * DEG, 12 * DEG, 0));
        body.addOrReplaceChild("tail_0", CubeListBuilder.create().texOffs(65, 20)
                .addBox(-1.5F, 0, 0, 3, 8, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(-2.25F, 2.9F, 3.4F, 62 * DEG, -12 * DEG, 0));
        return LayerDefinition.create(mesh, 96, 48);
    }

    private static float smooth(float t) {
        float u = Mth.clamp(t, 0.0F, 1.0F);
        return u * u * (3.0F - 2.0F * u);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float age = state.ageInTicks, yaw = state.yRot, pitch = state.xRot;
        int id = state.entityId;
        byte action = state.action;
        float actionAge = state.actionAge;
        float spread = state.spread;
        float dive = state.dive;
        float brake = state.brake;
        float grounded = state.grounded;
        float glide = state.glide;
        float bank = state.bank;
        float flapPhase = state.flapPhase;
        float preenSide = state.preenSide;

        float air = 1.0F - grounded;
        float idleAge = age + Math.abs(id) * 13.7F;
        float breath = Mth.sin(idleAge * 0.105F);

        float escapeUrg = action == GloamOwl.ESCAPE ? 1.0F - smooth((actionAge - 34.0F) / 22.0F) : 0.0F;
        float guideBurst = action == GloamOwl.GUIDE ? 1.0F - smooth(actionAge / 16.0F) : 0.0F;
        float hover = action == GloamOwl.CALL ? smooth(Math.min(1.0F, actionAge / 8.0F)) : 0.0F;

        // 俯冲期收半翼不拍动；逃生、起飞与悬停连续拍翼；巡航途中间歇滑翔，飞羽滞后主翼约 66 度柔性换向。
        float powerOverride = Math.max(escapeUrg, Math.max(guideBurst, hover));
        float flapEnv = spread * (1.0F - 0.92F * dive) * (1.0F - 0.86F * glide * (1.0F - powerOverride));
        float strokeAmp = 34.0F + 12.0F * escapeUrg + 7.0F * guideBurst - 4.0F * hover;
        float wingFlap = Mth.sin(flapPhase) * flapEnv;
        float tipLag = Mth.sin(flapPhase - 1.15F) * flapEnv;

        float flightPitch = Mth.lerp(hover, 27.0F, 12.0F) * spread * (1.0F - 0.58F * brake);
        float bodyPitch = Mth.lerp(dive, flightPitch, 62.0F) + 1.2F * breath * grounded - 14.0F * brake * (1.0F - dive);
        float bodyRoll = -14.0F * bank * spread * (1.0F - 0.5F * dive);
        float bodyYaw = 5.0F * bank * spread;
        float bodyY = 0.18F * breath * grounded - (0.38F + 0.25F * escapeUrg) * wingFlap * air;
        float bodyZ = 0.0F;

        float lookX = Mth.clamp(pitch, -65.0F, 50.0F) - bodyPitch * Mth.lerp(dive, 0.82F, 0.78F);
        float lookY = Mth.clamp(yaw, -80.0F, 80.0F) - 0.5F * bodyYaw;
        float idleCock = 12.5F * Math.max(0.0F, Mth.sin(idleAge * 0.057F) * 3.0F - 2.0F) * grounded;
        float headX = lookX - 1.0F * breath * grounded;
        float headY = lookY;
        float headZ = 3.0F * breath * grounded + idleCock - 0.65F * bodyRoll;

        float beakOpen = 8.0F * dive;
        int blinkCycle = 79 + (Math.abs(id) & 7) * 5;
        boolean closedEyes = grounded > 0.6F && (idleAge % blinkCycle) < 3.2F;
        float tuftPitch = -8.0F * spread - 14.0F * dive - 14.0F * escapeUrg;
        float tuftFlare = 4.0F * brake + 8.0F * escapeUrg;
        float preenWingLift = 0.0F;

        if (action == GloamOwl.LISTEN) {
            float crouch = smooth(actionAge / 6.0F) * (1.0F - smooth((actionAge - 28.0F) / 8.0F));
            float listenTilt = smooth((actionAge - 4.0F) / 6.0F) * (1.0F - smooth((actionAge - 27.0F) / 7.0F));
            float perk = smooth((actionAge - 27.0F) / 8.0F);
            float micro = Mth.sin(Math.max(0.0F, actionAge - 6.0F) * 0.36F) * listenTilt;

            bodyPitch += 6.5F * crouch - 3.5F * perk;
            bodyY += 0.65F * crouch - 0.20F * perk;
            headX = Mth.lerp(Math.max(crouch, perk), headX, 9.0F * crouch - 11.0F * perk + 2.5F * micro);
            headY = Mth.lerp(listenTilt, headY, 15.0F + 4.0F * micro);
            headZ = 22.0F * listenTilt + 3.0F * micro;
            tuftPitch += 9.0F * (crouch + perk);
            tuftFlare -= 11.0F * (crouch + 0.6F * perk);
            closedEyes = actionAge < 28.5F;
        } else if (action == GloamOwl.SHAKE) {
            float u = Mth.clamp(actionAge / 26.0F, 0.0F, 1.0F);
            float decay = (1.0F - u) * (1.0F - 0.35F * u);
            float wave = Mth.sin(u * 4.0F * Mth.PI) * decay;
            float env = Mth.sin(Mth.clamp(actionAge / 28.0F, 0.0F, 1.0F) * Mth.PI);
            float hoot = actionAge < 9.0F ? Mth.sin((actionAge / 9.0F) * Mth.PI) : 0.0F;

            headY += 34.0F * wave;
            headZ += -9.0F * wave;
            headX += 7.0F * env;
            beakOpen += 11.0F * hoot;
            tuftFlare += 14.0F * env;
            tuftPitch -= 5.0F * env;
        } else if (action == GloamOwl.GUIDE) {
            float chirp = actionAge < 8.0F ? Mth.sin((actionAge / 8.0F) * Mth.PI) : 0.0F;
            beakOpen += 15.0F * chirp;
            tuftPitch += 6.0F * chirp;
        } else if (action == GloamOwl.CALL) {
            float mod = actionAge % 30.0F;
            float chirp = mod < 9.5F ? Mth.sin((mod / 9.5F) * Mth.PI) : 0.0F;
            bodyPitch -= 8.0F * chirp;
            bodyY -= 0.45F * chirp;
            headX -= 5.0F * chirp;
            beakOpen += 19.0F * chirp;
            tuftPitch += 9.0F * chirp;
            tuftFlare -= 6.0F * chirp;
        } else if (action == GloamOwl.ESCAPE) {
            float alarm = 0.0F;
            for (float st : new float[]{0.0F, 12.0F, 24.0F}) {
                float dt = actionAge - st;
                if (dt >= 0.0F && dt < 7.5F) {
                    alarm = Math.max(alarm, Mth.sin((dt / 7.5F) * Mth.PI));
                }
            }
            beakOpen += 22.0F * alarm;
            headX -= 6.0F * alarm;
            tuftFlare += 6.0F * alarm;
        } else if (action == GloamOwl.PREEN) {
            float preenEnv = smooth(actionAge / 7.5F) * (1.0F - smooth((actionAge - 32.0F) / 8.0F));
            float peck = 0.0F;
            if (actionAge > 9.0F && actionAge < 31.0F) {
                float pu = (actionAge - 9.0F) / 22.0F;
                peck = Math.max(0.0F, Mth.sin(pu * 3.0F * Mth.PI));
            }
            bodyPitch += 4.5F * preenEnv;
            bodyRoll += 4.0F * preenSide * preenEnv;
            headY = Mth.lerp(preenEnv, headY, -preenSide * (74.0F - 4.0F * peck));
            headX = Mth.lerp(preenEnv, headX, 23.0F + 11.0F * peck);
            headZ = Mth.lerp(preenEnv, headZ, -preenSide * (16.0F + 4.0F * peck));
            beakOpen += 10.0F * peck * preenEnv;
            preenWingLift = 14.0F * preenEnv + 8.5F * peck;
            tuftFlare += 5.0F * preenEnv;
            if (preenEnv > 0.25F) closedEyes = true;
        }

        // 地面栖息俯仰时同步补偿躯干高度与前后偏移，确保爪底锁死在枝叶表面。
        if (grounded > 0.001F) {
            float pRad = bodyPitch * DEG * grounded;
            bodyY += 4.4F * (1.0F - Mth.cos(pRad));
            bodyZ += -4.4F * Mth.sin(pRad);
        }

        body.xRot += bodyPitch * DEG;
        body.yRot += bodyYaw * DEG;
        body.zRot += bodyRoll * DEG;
        body.y += bodyY;
        body.z += bodyZ;

        head.xRot = headX * DEG;
        head.yRot = headY * DEG;
        head.zRot = headZ * DEG;
        lids.visible = closedEyes;
        beak.xRot += beakOpen * DEG;

        float escKick = (action == GloamOwl.ESCAPE && actionAge < 7.0F) ? 1.0F - smooth(actionAge / 7.0F) : 0.0F;
        for (int i = 0; i < 2; i++) {
            float side = i == 0 ? 1.0F : -1.0F;
            tufts[i].xRot += tuftPitch * DEG;
            tufts[i].zRot += side * (tuftFlare + 2.0F * breath * grounded) * DEG;

            float thisPreen = (action == GloamOwl.PREEN && side == preenSide) ? preenWingLift : 0.0F;
            float glideDihedral = 4.0F * glide * spread * (1.0F - dive);
            float cruiseWz = (85.0F + glideDihedral + strokeAmp * wingFlap) * spread;
            wings[i].zRot -= side * (Mth.lerp(dive, cruiseWz, 57.0F) + 1.4F * breath * grounded + thisPreen) * DEG;
            wings[i].xRot += (Mth.lerp(dive, (-22.0F - 7.0F * wingFlap) * spread, 8.0F) - 0.65F * thisPreen) * DEG;
            wings[i].yRot += side * (-5.0F * wingFlap * spread) * DEG;

            feathers[i].xRot += (Mth.lerp(dive, -59.0F * spread, -44.0F) - 0.75F * thisPreen) * DEG;
            float cruiseFz = (tipLag * 16.0F + 7.0F + 4.0F * glide) * spread;
            feathers[i].zRot += side * Mth.lerp(dive, cruiseFz, 12.0F) * DEG;

            float airFootX = Mth.lerp(dive, Mth.lerp(hover, 40.0F * spread, 14.0F) - 56.0F * brake + 18.0F * escKick, -84.0F);
            float landReach = -28.0F * spread * grounded;
            feet[i].xRot = Mth.lerp(grounded, airFootX, -bodyPitch + landReach) * DEG;
            feet[i].zRot = Mth.lerp(grounded, -side * (9.0F * dive + 6.0F * brake), -bodyRoll) * DEG;

            float airToeX = Mth.lerp(dive, 18.0F * spread - 34.0F * brake, 18.0F);
            toes[i].xRot = Mth.lerp(grounded, airToeX, -14.0F * spread) * DEG;
        }

        float tailPitch = (-12.0F * spread * (1.0F - dive) - 22.0F * brake + 8.0F * dive
                - 4.5F * wingFlap * spread + 1.6F * breath * grounded - 6.0F * hover) * DEG;
        float tailFan = (8.0F * spread * (1.0F - 0.65F * dive) + 14.0F * brake
                + 6.0F * Math.abs(bank) * spread + 6.0F * hover) * DEG;
        float tailRoll = -8.0F * bank * spread * DEG;
        tails[1].xRot += tailPitch;
        tails[1].zRot += tailRoll;
        tails[2].xRot += tailPitch;
        tails[2].yRot += tailFan;
        tails[2].zRot += tailRoll;
        tails[0].xRot += tailPitch;
        tails[0].yRot -= tailFan;
        tails[0].zRot += tailRoll;
    }
}
