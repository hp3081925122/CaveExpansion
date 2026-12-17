package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.RotwoodBeetle;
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

final class RotwoodBeetleModel extends EntityModel<RotwoodBeetleModel.State> {
    static final class State extends LivingEntityRenderState {
        byte action;
        float animationTime;
        float biteTime;
    }

    private static final float RAD = Mth.DEG_TO_RAD;
    private static final float[] LEG_ANGLES = {42.0F, 4.0F, -39.0F};
    private static final float[] WALK_AMP = {11.5F, 10.0F, 11.5F};
    private static final float[] WALK_LIFT = {19.0F, 17.5F, 18.5F};
    private final ModelPart body, collar, head;
    private final ModelPart[] jaws = new ModelPart[2], shells = new ModelPart[2], feelers = new ModelPart[2];
    private final ModelPart[] legs = new ModelPart[6], shins = new ModelPart[6];

    RotwoodBeetleModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        collar = body.getChild("collar");
        head = collar.getChild("head");
        for (int side = 0; side < 2; side++) {
            String suffix = side == 0 ? "_l" : "_r";
            jaws[side] = head.getChild("jaw" + suffix);
            shells[side] = body.getChild("shell" + suffix);
            feelers[side] = head.getChild("feeler" + suffix);
            for (int i = 0; i < 3; i++) {
                int index = side * 3 + i;
                legs[index] = body.getChild("leg_" + i + suffix);
                shins[index] = legs[index].getChild("shin_" + i + suffix);
            }
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var body = mesh.getRoot().addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-9, -4, -6, 18, 8, 20), PartPose.offset(0, 15.75F, 0));
        var collar = body.addOrReplaceChild("collar", CubeListBuilder.create()
                .texOffs(0, 29).addBox(-10, -6, -6, 20, 10, 8),
                PartPose.offsetAndRotation(0, -1, -3, -5 * RAD, 0, 0));
        var head = collar.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(57, 29).addBox(-7, -4, -7, 14, 8, 7), PartPose.offset(0, 0, -5));
        float[] depths = {-5.6F, 1, 8.8F};
        float[] angles = {42, 4, -39};
        var front = EnumSet.of(Direction.NORTH);
        for (int s : new int[]{1, -1}) {
            boolean left = s > 0;
            String suffix = left ? "_l" : "_r";
            var shell = body.addOrReplaceChild("shell" + suffix, CubeListBuilder.create()
                    .texOffs(left ? 0 : 55, 48).addBox(left ? 0.24F : -10.24F, -4, -1, 10, 9, 17),
                    PartPose.offsetAndRotation(0, -4, -1, 4 * RAD, 0, s * 11 * RAD));
            shell.addOrReplaceChild("sprig" + suffix, CubeListBuilder.create()
                    .texOffs(left ? 107 : 114, 30).addBox(-3, -4, 0, 6, 5, 0, front),
                    PartPose.offsetAndRotation(5 * s, -4, left ? 9 : 4, -17 * RAD, s * 22 * RAD, s * 8 * RAD));
            head.addOrReplaceChild("jaw" + suffix, CubeListBuilder.create()
                    .texOffs(0, 76).addBox(left ? -1.6F : -1.4F, -1.7F, -6, 3, 4, 6)
                    .texOffs(19, 76).addBox(left ? -4 : -1, -1.2F, -7.6F, 5, 3, 3)
                    .texOffs(left ? 33 : 46, 76).addBox(left ? -4.6F : 0.6F, 0.4F, -5, 4, 0, 5, EnumSet.of(Direction.DOWN)),
                    PartPose.offsetAndRotation(4.6F * s, 2.6F, -6, 0, -s * 10 * RAD, 0));
            head.addOrReplaceChild("feeler" + suffix, CubeListBuilder.create()
                    .texOffs(left ? 100 : 108, 36).addBox(left ? -1 : -5, -8, 0, 6, 9, 0, front),
                    PartPose.offsetAndRotation(5 * s, -3, -6, 18 * RAD, -s * 16 * RAD, s * 7 * RAD));
            for (int i = 0; i < 3; i++) {
                String joint = i + suffix;
                var leg = body.addOrReplaceChild("leg_" + joint, CubeListBuilder.create()
                        .texOffs(0, 87).addBox(left ? -1 : -7, -1.5F, -2, 8, 3, 4),
                        PartPose.offsetAndRotation(s * 7, 0, depths[i], 0, s * angles[i] * RAD, -s * 15 * RAD));
                leg.addOrReplaceChild("shin_" + joint, CubeListBuilder.create()
                        .texOffs(25, 87).addBox(-1.5F, -1, -1.5F, 3, 11, 3),
                        PartPose.offsetAndRotation(6 * s, 0, 0, 0, 0, -s * 13 * RAD));
            }
        }
        return LayerDefinition.create(mesh, 128, 128);
    }

    private static float ease(float x) {
        float t = Mth.clamp(x, 0, 1);
        return t * t * (3 - 2 * t);
    }

    static float spinDegrees(float time) {
        float release = ease((time - RotwoodBeetle.WHIRL + 4) / 9);
        return -48 * ease(time / 13) + 421 * release - 13 * ease((time - 25) / 10);
    }

    private void special(byte action, float time) {
        float bend, open, snap, spread, recoil, turn = 0;
        if (action == RotwoodBeetle.CLAMP) {
            float cut = ease((time - RotwoodBeetle.SNAP + 3) / 3);
            open = ease(time / 9) * (1 - cut);
            snap = cut * (1 - ease((time - 18) / 11));
            recoil = ease((time - 16) / 4) * (1 - ease((time - 20) / 8));
            spread = 0.45F * open + 0.38F * recoil;
            bend = 1.9F * open - 1.6F * snap + 1.3F * recoil;
            body.z += 4 * open - 9 * snap + 2.8F * recoil;
            body.xRot += (7 * open - 11 * snap + 5 * recoil) * RAD;
            collar.xRot += (6 * open - 12 * snap) * RAD;
            head.xRot += (-5 * open - 6 * snap + 5 * recoil) * RAD;
            turn = 10 * open - 9 * snap;
            body.yRot += turn * RAD;
            head.yRot -= turn * RAD;
        } else if (action == RotwoodBeetle.SPIN) {
            float launch = ease((time - RotwoodBeetle.WHIRL + 5) / 5);
            open = ease(time / 12) * (1 - launch);
            snap = launch * (1 - ease((time - 22) / 5));
            recoil = ease((time - 23) / 4) * (1 - ease((time - 27) / 10));
            spread = ease(time / 13) * (1 - ease((time - 25) / 12));
            bend = 2.2F * open - 2.8F * snap + 1.6F * recoil;
            body.yRot += spinDegrees(time) * RAD;
            body.zRot += (11 * open - 8 * snap + 5 * recoil) * RAD;
            head.yRot += (18 * open - 14 * snap) * RAD;
            collar.xRot += (9 * open - 6 * snap + 7 * recoil) * RAD;
        } else {
            float slam = ease((time - RotwoodBeetle.SPLIT + 4) / 4);
            open = ease((time - 3) / 13) * (1 - slam);
            snap = slam * (1 - ease((time - 26) / 11));
            recoil = ease((time - 24) / 5) * (1 - ease((time - 29) / 9));
            spread = open + 0.45F * recoil;
            bend = 1.5F * ease(time / 4) * (1 - ease((time - 4) / 7)) - 4 * open + 2.1F * snap - recoil;
            body.z += 3.8F * open - 5.5F * snap + 2 * recoil;
            body.xRot += (-22 * open + 9 * snap - 5 * recoil) * RAD;
            collar.xRot += (-14 * open + 7 * snap) * RAD;
            head.xRot += (-11 * open + 3 * snap + 3 * recoil) * RAD;
        }
        body.y += bend;
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            shells[side].yRot += s * (action == RotwoodBeetle.SPIN ? 54 : 23) * spread * RAD;
            shells[side].zRot -= s * (action == RotwoodBeetle.SPIN ? 38 : 19) * spread * RAD;
            shells[side].xRot += (24 * spread + 9 * snap - 5 * recoil) * RAD;
            jaws[side].yRot += s * ((action == RotwoodBeetle.CLAMP ? -49 : -22) * open
                    + (action == RotwoodBeetle.SPIN ? -35 : 14) * snap - 7 * recoil) * RAD;
            jaws[side].zRot += s * (13 * open - 5 * snap) * RAD;
            feelers[side].xRot -= (39 * open + 54 * snap - 15 * recoil) * RAD;
            feelers[side].zRot += s * (22 * spread + 9 * snap) * RAD;
            for (int i = 0; i < 3; i++) {
                int j = side * 3 + i;
                float reach = (i == 0 ? 1 : i == 1 ? -0.35F : -0.72F) * (snap * 24 - open * 19);
                float tuck = action == RotwoodBeetle.SPIN ? snap * 28 : 0;
                legs[j].yRot += (s * reach - turn + tuck) * RAD;
                legs[j].zRot -= s * (bend * 4.5F + tuck + (i == 0 ? 9 * open : 0)) * RAD;
                shins[j].zRot += s * (bend * 2 + 12 * spread - tuck) * RAD;
            }
        }
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos;
        float amount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        byte action = state.action;
        float time = state.animationTime;
        if (action == RotwoodBeetle.CLAMP || action == RotwoodBeetle.SPIN || action == RotwoodBeetle.ROOT) {
            special(action, time);
            return;
        }
        boolean rush = action == RotwoodBeetle.RUSH;
        boolean idle = action == RotwoodBeetle.IDLE;
        float walk = rush ? 1.45F : idle ? Math.min(1, amount * 2) : 0;
        float beat = rush ? time * Mth.PI / 4 : stride * 0.86F;
        float surge = rush ? Mth.sin(beat * 2) : 0;
        float launch = rush ? Math.max(0, 1 - time / 3.0F) : 0;
        float chew = action == RotwoodBeetle.GNAW ? (1 - Mth.cos(time * Mth.PI / 8)) / 2 : 0;

        float brace = 0, tremor = 0;
        if (action == RotwoodBeetle.BRACE) {
            float u = Math.min(1, time / 14.0F);
            brace = u * u * (3 - 2 * u);
            if (time > 14) tremor = Mth.sin((time - 14) * 2.6F) * Math.min(1, (time - 14) / 3.0F);
        }

        float stun = action == RotwoodBeetle.STUN ? Mth.clamp((RotwoodBeetle.STAGGER - time) / 8.0F, 0, 1) : 0;
        float recoil = stun * Math.max(0, 1 - time / 7.0F);

        float toss = 0, plant = 0;
        if (action == RotwoodBeetle.REST) {
            if (time < 3.0F) {
                float rev = 1 - time / 3.0F;
                toss = 1 - rev * rev * rev;
            } else if (time < 5.5F) {
                toss = 1.0F;
            } else {
                float u = Math.min(1, (time - 5.5F) / 8.5F);
                toss = 1 - u * u * (3 - 2 * u);
                plant = Mth.sin(u * Mth.PI) * 0.55F;
            }
        }

        float bite = idle ? state.biteTime : 0;
        float wind = 0, lunge = 0, thud = 0;
        if (bite > 0 && bite < RotwoodBeetle.BITE_TICKS) {
            if (bite < 4.0F) {
                float rev = 1 - bite / 4.0F;
                wind = 1 - rev * rev;
            } else if (bite < 6.0F) {
                float rev = 1 - (bite - 4.0F) / 2.0F;
                lunge = 1 - rev * rev * rev;
                wind = 1 - lunge;
            } else if (bite < 9.0F) {
                lunge = 1.0F - 0.08F * ((bite - 6.0F) / 3.0F);
            } else {
                float u = (bite - 9.0F) / 4.0F;
                lunge = 0.92F * (1 - u * u * (3 - 2 * u));
                thud = Mth.sin(u * Mth.PI) * 0.45F;
            }
        }
        float biteBlend = Math.min(1, wind + lunge + thud);
        walk *= 1 - 0.78F * biteBlend;
        float gait = Math.min(1.0F, walk);
        float walkOnly = rush ? 0.0F : gait;
        float stepPulse = Mth.sin(beat * 2.0F) * gait;
        float sway = Mth.cos(beat) * gait;
        float breath = idle ? Mth.sin(age * Mth.PI / 30) * (1 - gait) * (1 - biteBlend) : 0;

        body.y += 0.28F * walkOnly + 0.36F * stepPulse * (rush ? 0.0F : 1.0F)
                + 2.1F * brace + 0.18F * tremor + (rush ? 1.15F + 0.55F * surge : 0)
                - 1.3F * toss + 0.9F * plant - 0.8F * recoil + 1.75F * stun
                + 1.35F * wind - 1.1F * lunge + 0.6F * thud;
        body.z += -0.25F * stepPulse * (rush ? 0.0F : 1.0F)
                + 4.2F * brace + (rush ? Mth.lerp(1 - launch, 3.2F, -3.6F) : 0)
                - 4.6F * toss + 1.4F * plant + 5.4F * recoil + 1.0F * stun
                + 3.1F * wind - 5.2F * lunge;
        body.yRot += ((rush ? 2.8F : 2.2F) * sway + 9 * wind - 8 * lunge + 4 * thud) * RAD;
        body.zRot += ((rush ? 2.4F : 1.8F) * sway + 4 * wind - 5 * lunge + 3 * plant) * RAD;
        body.xRot += (1.2F * walkOnly + 1.3F * stepPulse * (rush ? 0.0F : 1.0F)
                + 8.5F * brace + 0.9F * tremor + (rush ? 6.5F + 2.5F * surge : 0)
                - 13.0F * toss + 3.5F * plant - 11.0F * recoil + 4.5F * stun
                + 7.5F * wind - 11.5F * lunge + 2.0F * thud) * RAD;

        collar.xRot += (0.9F * stepPulse * (rush ? 0.0F : 1.0F)
                + breath * 1.4F + chew * 4 + 10.0F * brace + 1.2F * tremor
                + (rush ? 7.0F - 1.8F * surge : 0) - 16.0F * toss + 4.0F * plant
                - 8.0F * recoil + 7.0F * stun + 10.5F * wind - 14.0F * lunge + 2.5F * thud) * RAD;

        head.xRot = (idle ? Mth.clamp(pitch, -16, 16) * 0.45F * (1 - biteBlend)
                - 0.8F * walkOnly - 1.0F * stepPulse
                + 12.0F * wind - 19.0F * lunge + 3.0F * thud
                : action == RotwoodBeetle.GNAW ? 5 + chew * 12
                : 4.0F * brace - 1.0F * tremor + (rush ? -5.0F - 2.0F * surge : 0)
                - 22.0F * toss + 5.0F * plant + 16.0F * stun - 42.0F * recoil) * RAD;
        head.yRot = (idle ? Mth.clamp(yaw, -22, 22) * 0.6F * (1 - 0.5F * biteBlend) - 1.4F * sway
                : rush ? -1.4F * sway : stun * Mth.sin(time * 1.25F) * 9) * RAD;
        head.zRot = ((idle || rush) ? -0.9F * sway : stun * Mth.cos(time * 0.9F) * 6) * RAD;

        float heave = lunge + toss;
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            float walkJaw = walkOnly * (-2.5F + 2.8F * Mth.sin(beat * 2.0F + 0.5F)) * (1 - biteBlend);
            float jaw = action == RotwoodBeetle.GNAW ? -12 + 25 * chew
                    : walkJaw - 28.0F * brace + 2.5F * tremor + (rush ? -18.0F + 4.0F * surge : 0)
                    + 22.0F * toss - 4.0F * plant - (18.0F * stun + 2.0F * recoil)
                    - 30.0F * wind + 22.0F * lunge;
            jaws[side].yRot += s * jaw * RAD;
            feelers[side].xRot += (7 * breath - 4.0F * walkOnly + 6.5F * Mth.sin(beat * 2.0F + side * 0.9F) * walkOnly
                    - 8 * chew - 48.0F * brace - (rush ? 58.0F : 0)
                    - 46.0F * toss - 32.0F * stun - 30.0F * wind - 44.0F * lunge) * RAD;
            feelers[side].yRot += s * (breath * 4 + (rush ? 3.0F : 4.5F) * sway) * RAD;
            feelers[side].zRot += s * (2.5F * walkOnly + 12.0F * brace + (rush ? 14.0F : 0) + 16.0F * toss
                    + 20.0F * stun + 10.0F * wind + 14.0F * lunge) * RAD;
            shells[side].yRot += s * (11 * wind + 7 * lunge + 15 * recoil + 10 * toss) * RAD;
            shells[side].xRot += (-1.3F * breath + 0.8F * Math.abs(stepPulse) * (rush ? 0.0F : 1.0F)
                    + (9.5F * brace + 1.8F * Math.abs(tremor))
                    + (rush ? 8.0F + 2.5F * Math.abs(surge) : 0) + 13.0F * toss + 2.5F * plant
                    + 8.0F * stun + 14.0F * recoil + 5.0F * wind + 10.5F * lunge + 3.0F * thud) * RAD;
            shells[side].zRot += (0.7F * Math.abs(stepPulse) * (rush ? 0.0F : 1.0F)
                    + 6.5F * brace + 1.2F * Math.abs(tremor) + (rush ? 5.5F : 0)
                    + 8.5F * toss + 10.0F * stun + 6.0F * recoil + 3.5F * wind + 7.5F * lunge) * s * RAD;

            // 交替三角步态配合非对称占空比与竖直径向分解：腾空期快速提膝前摆，支撑期沉稳抓地后蹬且无桶滚侧撇。
            for (int i = 0; i < 3; i++) {
                int index = side * 3 + i;
                float phi = beat + ((side + i) % 2 == 0 ? 0.0F : Mth.PI);
                float quick = phi - 0.24F * Mth.cos(phi);
                float swing = -Mth.cos(quick) * walk;
                float air = Math.max(0.0F, Mth.sin(quick));
                float lift = air * air * (3.0F - 2.0F * air) * gait;
                float stance = Math.max(0.0F, -Mth.sin(quick)) * gait;

                float bias = i == 2 ? -1.5F : 0.0F;
                float yawRad = s * (LEG_ANGLES[i] + bias * gait + swing * WALK_AMP[i]) * RAD;
                float elevRad = -s * (15.0F + lift * WALK_LIFT[i] - stance * 2.0F) * RAD;
                float sy = Mth.sin(yawRad), cy = Mth.cos(yawRad);
                float sz = Mth.sin(elevRad), cz = Mth.cos(elevRad);
                float rx = (float) Math.atan2(sy * sz, cy);
                float ry = (float) Math.asin(Mth.clamp(sy * cz, -1.0F, 1.0F));
                float rz = (float) Math.atan2(sz, cy * cz);

                float restY = s * LEG_ANGLES[i] * RAD;
                float restZ = -15.0F * s * RAD;
                float legForward = 0;
                float legRoll = -10 * stun;
                float shinRoll = lift * 13.5F - swing * 4.2F + stance * 2.0F;
                if (i == 0) {
                    legForward = -18 * brace - 14 * wind + 18 * lunge + 20 * toss;
                    legRoll += -12 * brace - 9 * wind + 12 * lunge + 14 * toss - 5 * plant;
                    shinRoll += -4 * brace + 8 * heave;
                } else if (i == 1) {
                    legForward = -10 * lunge - 12 * toss;
                    legRoll += -11 * brace - 8 * wind - 4 * lunge - 5 * toss - 3 * (plant + thud);
                    shinRoll += -3 * brace;
                } else {
                    legForward = 14 * brace + 8 * wind - 14 * lunge - 15 * toss;
                    legRoll += -7 * brace - 7 * wind - 10 * lunge - 11 * toss - 4 * (plant + thud);
                }
                legs[index].xRot += rx * gait;
                legs[index].yRot += (ry - restY) * gait + s * legForward * RAD;
                legs[index].zRot += (rz - restZ) * gait + s * legRoll * RAD;
                shins[index].zRot += s * shinRoll * RAD;
            }
        }
    }
}
