package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LanternTreant;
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

final class LanternTreantModel extends EntityModel<LanternTreantModel.State> {
    static final class State extends LivingEntityRenderState {
        byte action;
        float elapsed;
        float vineLength;
        boolean vital;
        float aim;
    }

    private static final float DEG = Mth.DEG_TO_RAD;
    private final ModelPart trunk, head, beard, lantern, knot, vine, twist, hook;
    private final ModelPart[] arms = new ModelPart[2], fists = new ModelPart[2], plates = new ModelPart[2];
    private final ModelPart[] legs = new ModelPart[2], feet = new ModelPart[2], roots = new ModelPart[2];

    LanternTreantModel(ModelPart base) {
        super(base);
        trunk = base.getChild("trunk");
        head = trunk.getChild("head");
        beard = head.getChild("chin").getChild("beard");
        lantern = head.getChild("branch").getChild("lantern");
        knot = trunk.getChild("knot");
        vine = base.getChild("vine");
        twist = base.getChild("twist");
        hook = base.getChild("hook");
        for (int i = 0; i < 2; i++) {
            String side = i == 0 ? "l" : "r";
            arms[i] = trunk.getChild("arm_" + side);
            fists[i] = arms[i].getChild("fist_" + side);
            legs[i] = base.getChild("leg_" + side);
            feet[i] = legs[i].getChild("foot_" + side);
            roots[i] = feet[i].getChild("root_" + side);
            plates[i] = trunk.getChild("plate_" + side);
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var base = mesh.getRoot();
        var paper = EnumSet.of(Direction.NORTH);
        var trunk = base.addOrReplaceChild("trunk", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-10, -21, -6, 20, 22, 12), PartPose.offset(0, 10, 0));
        var head = trunk.addOrReplaceChild("head", CubeListBuilder.create().texOffs(65, 0)
                .addBox(-8, -14, -7, 16, 15, 14), PartPose.offset(0, -19, -1.5F));
        head.addOrReplaceChild("brow", CubeListBuilder.create().texOffs(126, 0)
                .addBox(-9, -2, -2, 18, 4, 4), PartPose.offsetAndRotation(0, -10, -6.5F, -6 * DEG, 0, 0));
        var chin = head.addOrReplaceChild("chin", CubeListBuilder.create().texOffs(171, 0)
                .addBox(-6, -1, -2, 12, 5, 4), PartPose.offsetAndRotation(0, -3, -6.4F, -7 * DEG, 0, 0));
        chin.addOrReplaceChild("beard", CubeListBuilder.create().texOffs(204, 0)
                .addBox(-7, 0, 0, 14, 7, 0, paper), PartPose.offsetAndRotation(0, 3, -1.45F, -9 * DEG, 0, 0));
        head.addOrReplaceChild("crest", CubeListBuilder.create().texOffs(0, 35)
                .addBox(-9, -3, -7, 17, 5, 14), PartPose.offsetAndRotation(0, -13, -1, 0, 5 * DEG, -5 * DEG));
        head.addOrReplaceChild("cap", CubeListBuilder.create().texOffs(63, 35)
                .addBox(-5, -4, -4, 11, 5, 10), PartPose.offsetAndRotation(-3.8F, -15, 1, -5 * DEG, -8 * DEG, 5 * DEG));
        head.addOrReplaceChild("leaf_fringe", CubeListBuilder.create().texOffs(106, 35)
                .addBox(-7, 0, 0, 14, 4, 0, paper), PartPose.offsetAndRotation(-2, -12, -8.25F, -7 * DEG, 5 * DEG, -5 * DEG));
        var branch = head.addOrReplaceChild("branch", CubeListBuilder.create().texOffs(121, 35)
                .addBox(0, -2, -2, 18, 4, 4), PartPose.offsetAndRotation(5, -12, 0, 0, 7 * DEG, -31 * DEG));
        var twig = branch.addOrReplaceChild("twig", CubeListBuilder.create().texOffs(166, 35)
                .addBox(-1.5F, -8, -1.5F, 3, 8, 3), PartPose.offsetAndRotation(10, 0, 0, 5 * DEG, 0, 21 * DEG));
        var bough = branch.addOrReplaceChild("bough", CubeListBuilder.create().texOffs(179, 35)
                .addBox(-5, -3, -4, 10, 4, 8), PartPose.offsetAndRotation(17, -1, 0, 0, -7 * DEG, 22 * DEG));
        twig.addOrReplaceChild("sprout", CubeListBuilder.create().texOffs(216, 35)
                .addBox(-3.5F, -3, -3, 7, 4, 6), PartPose.offsetAndRotation(0, -5.6F, 0, 0, 7 * DEG, 2 * DEG));
        bough.addOrReplaceChild("sprig", CubeListBuilder.create().texOffs(243, 35)
                .addBox(-4, 0, 0, 9, 6, 0, paper), PartPose.offsetAndRotation(0, 0, -3.9F, 0, 3 * DEG, 12 * DEG));
        var lantern = branch.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(0, 55)
                .addBox(-1, 0, -1, 2, 7, 2), PartPose.offsetAndRotation(17, 1, -1.2F, 0, 0, 31 * DEG));
        lantern.addOrReplaceChild("fruit", CubeListBuilder.create().texOffs(9, 55)
                .addBox(-2, 0, -2, 4, 5, 4), PartPose.offsetAndRotation(0, 6, 0, 0, 20 * DEG, 0));
        var snag = head.addOrReplaceChild("snag", CubeListBuilder.create().texOffs(26, 55)
                .addBox(-2, -12, -2, 4, 12, 4), PartPose.offsetAndRotation(-5, -11, 2, 8 * DEG, 0, -30 * DEG));
        snag.addOrReplaceChild("fork", CubeListBuilder.create().texOffs(43, 55)
                .addBox(-9, -1.5F, -1.5F, 9, 3, 3), PartPose.offsetAndRotation(-1, -7, 0, 0, 10 * DEG, 66 * DEG));
        var spray = snag.addOrReplaceChild("spray", CubeListBuilder.create().texOffs(68, 55)
                .addBox(-8, -3, -4, 11, 5, 9), PartPose.offsetAndRotation(0, -8, -1, 4 * DEG, 7 * DEG, 14 * DEG));
        spray.addOrReplaceChild("trail", CubeListBuilder.create().texOffs(109, 55)
                .addBox(-6, 0, 0, 11, 10, 0, paper), PartPose.offsetAndRotation(-4, 1, -3.8F, 0, 0, 19 * DEG));
        var back = trunk.addOrReplaceChild("back", CubeListBuilder.create().texOffs(121, 55)
                .addBox(-10, -3, -2, 20, 6, 6), PartPose.offsetAndRotation(0, -18, 5, -10 * DEG, -3 * DEG, 1 * DEG));
        back.addOrReplaceChild("back_trail", CubeListBuilder.create().texOffs(174, 55)
                .addBox(-10, 0, 0, 20, 13, 0, paper), PartPose.offsetAndRotation(0, 2, 3.85F, 4 * DEG, 0, 0));
        trunk.addOrReplaceChild("knot", CubeListBuilder.create().texOffs(195, 55)
                .addBox(-4, -4, -1.5F, 8, 9, 2), PartPose.offset(0, -11, -6));
        for (int s : new int[]{1, -1}) {
            boolean left = s > 0;
            String side = left ? "l" : "r";
            trunk.addOrReplaceChild("plate_" + side, CubeListBuilder.create().texOffs(left ? 216 : 124, left ? 55 : 97)
                    .addBox(left ? -7 : 0, -7, -2, 7, 14, 3), PartPose.offsetAndRotation(8 * s, -11, -6.2F, 0, 3 * s * DEG, -4 * s * DEG));
            var leg = base.addOrReplaceChild("leg_" + side, CubeListBuilder.create().texOffs(0, 73)
                    .addBox(-4.5F, -1, -4.5F, 9, 12, 9), PartPose.offsetAndRotation(5.6F * s, 10, 0, 0, -5 * s * DEG, 0));
            var foot = leg.addOrReplaceChild("foot_" + side, CubeListBuilder.create().texOffs(37, 73)
                    .addBox(-5, 0, -7, 10, 5, 12), PartPose.offset(0, 9, -0.5F));
            foot.addOrReplaceChild("toe_" + side, CubeListBuilder.create().texOffs(82, 73)
                    .addBox(-2, 0, -4, 4, 3, 5), PartPose.offsetAndRotation(3 * s, 2, -5.5F, 0, -16 * s * DEG, 0));
            var arm = trunk.addOrReplaceChild("arm_" + side, CubeListBuilder.create().texOffs(101, 73)
                    .addBox(-4, -3.5F, -4, 8, 15, 8), PartPose.offsetAndRotation(12.2F * s, -17, 0, 4 * DEG, 0, -9 * s * DEG));
            var shoulder = arm.addOrReplaceChild("shoulder_" + side, CubeListBuilder.create().texOffs(134, 73)
                    .addBox(-6, -4, -6, 12, 7, 12), PartPose.offsetAndRotation(0, -2, 0, 0, 0, 4 * s * DEG));
            shoulder.addOrReplaceChild("moss_" + side, CubeListBuilder.create().texOffs(183, 73)
                    .addBox(-6.6F, -3, -6.5F, 13, 4, 13), PartPose.offsetAndRotation(0, -2, 0, 0, 0, -4 * s * DEG));
            shoulder.addOrReplaceChild("drape_" + side, CubeListBuilder.create().texOffs(left ? 236 : 145, left ? 73 : 97)
                    .addBox(-6, 0, 0, 12, left ? 7 : 10, 0, paper), PartPose.offsetAndRotation(0, -2, -6.55F, -5 * DEG, 0, 0));
            var fist = arm.addOrReplaceChild("fist_" + side, CubeListBuilder.create().texOffs(0, 97)
                    .addBox(-5, -1, -5.5F, 10, 14, 11), PartPose.offsetAndRotation(0, 10, 0, -15 * DEG, 0, 7 * s * DEG));
            fist.addOrReplaceChild("thumb_" + side, CubeListBuilder.create().texOffs(43, 97)
                    .addBox(-2, 0, -2, 4, 7, 4), PartPose.offsetAndRotation(-4.4F * s, 5, -2.5F, -21 * DEG, 0, 13 * s * DEG));
            fist.addOrReplaceChild("knuckle_" + side, CubeListBuilder.create().texOffs(60, 97)
                    .addBox(-4, 0, -4.6F, 8, 5, 8), PartPose.offsetAndRotation(0, 11, 0, -9 * DEG, 0, 0));
            fist.addOrReplaceChild("burr_" + side, CubeListBuilder.create().texOffs(93, 97)
                    .addBox(-3, -3, -1, 6, 6, 2), PartPose.offsetAndRotation(0, 6, -5.4F, 0, 0, 9 * s * DEG));
            foot.addOrReplaceChild("root_" + side, CubeListBuilder.create().texOffs(left ? 110 : 158, 97)
                    .addBox(left ? 0 : -13, -3, 0, 13, 6, 0, paper), PartPose.offsetAndRotation(4 * s, 2, 0, 0, -15 * s * DEG, 0));
        }
        var rightShoulder = trunk.getChild("arm_r").getChild("shoulder_r");
        rightShoulder.addOrReplaceChild("fungus", CubeListBuilder.create().texOffs(172, 97)
                .addBox(-4, -3, -3.5F, 8, 4, 7), PartPose.offsetAndRotation(-4, -5.25F, -1, 0, 16 * DEG, -12 * DEG));
        rightShoulder.addOrReplaceChild("bud", CubeListBuilder.create().texOffs(203, 97)
                .addBox(-2.5F, -2, -2.5F, 5, 3, 5), PartPose.offsetAndRotation(1.4F, -4.5F, -3, 0, 6 * DEG, 9 * DEG));
        head.addOrReplaceChild("ear", CubeListBuilder.create().texOffs(224, 97)
                .addBox(-4, -1, -3, 5, 2, 6), PartPose.offsetAndRotation(-7.2F, -6, 0, 0, 10 * DEG, -7 * DEG));
        trunk.addOrReplaceChild("mushroom", CubeListBuilder.create().texOffs(0, 123)
                .addBox(-1, -1.5F, -4, 6, 3, 7), PartPose.offsetAndRotation(8, -3, 2, 0, 7 * DEG, -11 * DEG));
        base.addOrReplaceChild("vine", CubeListBuilder.create().texOffs(27, 123)
                .addBox(0, -4, 0, 128, 8, 0, paper), PartPose.offsetAndRotation(0, 4, 0, 0, 90 * DEG, 0));
        base.addOrReplaceChild("twist", CubeListBuilder.create().texOffs(0, 134)
                .addBox(0, -4, 0, 128, 8, 0, paper), PartPose.offsetAndRotation(0, 4, 0, 0, 90 * DEG, 90 * DEG));
        var hook = base.addOrReplaceChild("hook", CubeListBuilder.create().texOffs(129, 134)
                .addBox(-4, -4, 0, 8, 8, 0, paper), PartPose.offset(0, 4, -1));
        hook.addOrReplaceChild("hook_barb", CubeListBuilder.create().texOffs(138, 134)
                .addBox(-6, -4, 0, 7, 8, 0, paper), PartPose.offsetAndRotation(0, 0, 0, 0, 90 * DEG, 0));
        hook.addOrReplaceChild("hook_fork", CubeListBuilder.create().texOffs(138, 134)
                .addBox(-6, -4, 0, 7, 8, 0, paper), PartPose.offsetAndRotation(0, 0, 0, 0, 90 * DEG, 90 * DEG));
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float quadOut(float t) {
        float r = 1 - Mth.clamp(t, 0, 1);
        return 1 - r * r;
    }

    private static float snapOut(float t) {
        float r = 1 - Mth.clamp(t, 0, 1);
        return 1 - r * r * r;
    }

    private static float slamIn(float t) {
        float u = Mth.clamp(t, 0, 1);
        return u * u * (2.25F - 1.25F * u);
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
        float t = state.elapsed;
        float breath = Mth.sin(age * Mth.PI / 28);
        float sleep = action == LanternTreant.DORMANT ? 1 : action == LanternTreant.WAKING ? 1 - ease(t / 22) : 0;
        breath *= 1 - 0.8F * sleep;
        float walkAmt = action == LanternTreant.IDLE ? Math.min(1.0F, amount * 1.75F) : 0.0F;
        float walkPhase = stride * 0.55F;
        float walk = Mth.sin(walkPhase) * walkAmt;
        float walkCos = Mth.cos(walkPhase) * walkAmt;

        float lift = 0, strike = 0, hookCoil = 0, hookShoot = 0, hookYank = 0, rooted = 0, stun = 0;
        switch (action) {
            case LanternTreant.SLAM -> {
                // 9.5 刻拔身蓄势 -> 2.5 刻重力加速轰砸触地 -> 3.5 刻震地顿帧 -> 8.5 刻沉稳撑起。
                float down = slamIn((t - (LanternTreant.IMPACT - 2.5F)) / 2.5F);
                lift = quadOut(t / 9.5F) * (1 - down);
                if (t >= LanternTreant.IMPACT - 2.5F) {
                    strike = t < LanternTreant.IMPACT ? down
                            : t < LanternTreant.IMPACT + 3.5F ? 1.0F - 0.06F * ((t - LanternTreant.IMPACT) / 3.5F)
                            : 0.94F * (1 - ease((t - (LanternTreant.IMPACT + 3.5F)) / 8.5F));
                }
            }
            case LanternTreant.HOOK -> {
                // 11 刻裂胸仰身蓄压 -> 2 刻猛挺胸膛喷射钩藤 -> 回收期后仰拽拉回扯。
                float burst = snapOut((t - (LanternTreant.CAST - 2.0F)) / 2.0F);
                hookCoil = quadOut(t / 11.0F) * (1 - burst);
                if (t >= LanternTreant.CAST - 2.0F && t < LanternTreant.RETRACT + 1.0F) {
                    hookShoot = burst * (1 - ease((t - (LanternTreant.RETRACT - 1.5F)) / 2.5F));
                }
                if (t >= LanternTreant.RETRACT - 1.0F) {
                    hookYank = Mth.sin(Mth.clamp((t - (LanternTreant.RETRACT - 1.0F)) / 9.0F, 0, 1) * Mth.PI);
                }
            }
            case LanternTreant.ROOT -> rooted = ease(t / 13) * (1 - ease((t - 43) / 8));
            case LanternTreant.STAGGER -> stun = snapOut(t / 2.5F) * (1 - ease((t - 21) / 9));
        }

        float hipDrop = 0.9F * lift + 2.5F * strike + 1.2F * hookCoil + 1.8F * hookShoot + 1.4F * hookYank
                + 2.5F * rooted + 2.0F * stun + 2.4F * sleep;
        float hipZ = 0.8F * lift - 2.4F * strike + 1.1F * hookCoil - 2.3F * hookShoot + 1.5F * hookYank;
        // 双腿大跨步分叉时沉胯下压（+Y），单腿直立越顶时微抬（-Y），树干与支撑腿同步沉降避免腰胯脱节。
        float stepSink = (walk * walk - 0.25F * walkAmt) * 1.30F;
        float trunkWalkYaw = 5.2F * walk;
        float trunkWalkRoll = 2.8F * walkCos;

        trunk.xRot = (3 + breath * 1.3F * (1 - 0.5F * walkAmt) + 2.2F * walkAmt + 1.6F * walk * walk
                - 18 * lift + 48 * strike - 14 * hookCoil + 19 * hookShoot - 11 * hookYank
                + 9 * rooted + 24 * stun + 10 * sleep) * DEG;
        trunk.yRot = (trunkWalkYaw - 5 * lift + 4 * strike) * DEG;
        trunk.zRot = (trunkWalkRoll + 4 * stun - 2.5F * lift + 2.0F * strike) * DEG;
        trunk.y += 0.34F * breath * (1 - 0.4F * walkAmt) + hipDrop + stepSink;
        trunk.z += hipZ;

        head.xRot = (-4 + breath * 1.6F * (1 - 0.5F * walkAmt) - 1.4F * walkAmt - 0.8F * walk * walk
                + 8 * lift - 24 * strike + 7 * hookCoil - 14 * hookShoot + 6 * hookYank
                - 15 * rooted + 15 * stun + 21 * sleep) * DEG;
        head.yRot = -0.82F * trunk.yRot;
        head.zRot = -0.55F * trunkWalkRoll * DEG;
        if (action == LanternTreant.IDLE) {
            head.yRot += Mth.clamp(yaw, -27, 27) * DEG;
            head.xRot += Mth.clamp(pitch, -15, 16) * DEG * 0.65F;
        }

        float sway = Mth.sin(age * Mth.PI / 14);
        float lanternBounce = strike > 0 && t >= LanternTreant.IMPACT
                ? Mth.sin((t - LanternTreant.IMPACT) * 1.35F) * 10 * strike : 0;
        lantern.xRot = (6 * sway * (1 - 0.35F * walkAmt) - 7.5F * walkCos - 3.5F * walkAmt
                + 18 * lift - 38 * strike + lanternBounce + 14 * hookCoil - 24 * hookShoot + 12 * hookYank + 10 * rooted) * DEG;
        lantern.zRot = (31 + 5 * sway * (1 - 0.3F * walkAmt) + 11.0F * walk - 5.5F * walkCos + 8 * strike) * DEG;
        beard.xRot = (-9 + 4 * breath + 3.0F * walk * walk + 10 * lift - 18 * strike + 8 * hookCoil - 22 * hookShoot + 10 * hookYank) * DEG;
        beard.zRot = 2.8F * walk * DEG;

        float chestOpen = hookCoil + hookShoot + 0.45F * hookYank;
        float pulse = Math.max(0, Mth.cos((t - 22) * Mth.PI / 5));
        knot.xScale = knot.yScale = 1 + 0.17F * rooted * pulse * pulse * pulse + 0.14F * hookShoot;
        knot.zScale = 1 + 0.5F * rooted + 0.42F * chestOpen;
        knot.z -= 0.9F * rooted + 0.85F * hookShoot;

        for (int i = 0; i < 2; i++) {
            int s = i == 0 ? 1 : -1;
            float swingAir = Math.max(0.0F, -s * walkCos);
            float footLift = swingAir * swingAir * (3.0F - 2.0F * swingAir) * 2.35F;
            // 重砸略带左右先后错位，钩藤蓄力与射出时双臂外张敞开胸腔甲片、回收时后拽。
            arms[i].xRot = (4 - s * walk * 27 + 2.0F * walkAmt + 2 * breath - (145 - 4 * s) * lift - (84 + 3 * s) * strike
                    - 42 * hookCoil - 78 * hookShoot - 28 * hookYank - 7 * rooted - 14 * stun) * DEG;
            arms[i].yRot = s * (-3.5F * walk - 8 * lift + 10 * strike - 22 * hookCoil - 14 * hookShoot - 14 * hookYank) * DEG;
            arms[i].zRot = s * (-9 - 3 * breath - 2.2F * swingAir + 36 * lift + 6 * strike - 28 * hookCoil - 14 * hookShoot
                    - 20 * hookYank - 11 * rooted + 8 * stun) * DEG;
            fists[i].xRot = (-15 + 6.5F * s * walk - 4.0F * Math.max(0.0F, s * walk) - 22 * lift + 14 * strike - 18 * hookCoil - 12 * hookShoot
                    - 26 * hookYank + 6 * rooted) * DEG;
            fists[i].zRot = s * (7 + 12 * hookShoot - 10 * rooted) * DEG;

            // 前摆腾空期平滑提足并微垂树趾，支撑期脚掌反向找平紧咬地面。
            float stepPitch = s * (12 * lift - 20 * strike - 10 * hookCoil + 16 * hookShoot - 14 * hookYank);
            legs[i].xRot = (s * walk * 25 + stepPitch - 5 * rooted - 8 * stun) * DEG;
            legs[i].yRot = -s * (5 + 4 * strike + 4 * hookShoot + 5 * rooted) * DEG;
            legs[i].zRot = (-0.35F * trunkWalkRoll - s * (4 * strike + 6 * (hookCoil + hookShoot))) * DEG;
            feet[i].xRot = (-s * walk * 13.5F + 9.5F * swingAir - stepPitch + 5 * rooted + 8 * stun) * DEG;
            feet[i].zRot = -legs[i].zRot;
            legs[i].y += hipDrop + stepSink - footLift;
            legs[i].z += hipZ - s * walk * 0.45F - s * (0.9F * lift - 1.6F * strike + 1.2F * hookShoot - 1.1F * hookYank);

            plates[i].yRot = s * (3 - 43 * rooted - 38 * hookCoil - 42 * hookShoot - 20 * hookYank - 12 * stun) * DEG;
            plates[i].zRot = -s * (4 + 11 * rooted + 8 * chestOpen) * DEG;
            plates[i].x += s * (2.6F * rooted + 2.45F * chestOpen);
            plates[i].z -= 0.9F * rooted + 0.8F * hookShoot;
            roots[i].visible = rooted > 0.01F;
            roots[i].xScale = roots[i].yScale = rooted;
        }
        // 藤身只延伸到倒钩尾端，避免薄片在同一平面上重复绘制。
        float length = state.vineLength * 16;
        vine.visible = twist.visible = hook.visible = length > 6;
        if (hook.visible) {
            vine.xScale = twist.xScale = (length - 6) / 128;
            hook.z = -length;
        }
    }
}
