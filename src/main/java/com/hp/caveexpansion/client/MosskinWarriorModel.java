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

import static com.hp.caveexpansion.entity.MosskinWarrior.*;
import static net.minecraft.util.Mth.DEG_TO_RAD;

final class MosskinWarriorModel extends EntityModel<MosskinWarriorModel.State> {
    static final class State extends LivingEntityRenderState {
        int entityId;
        int action;
        float elapsed;
        boolean defeated;
    }

    private final ModelPart body, head, plume, leftEar, rightEar, tail, sash;
    private final ModelPart right, left, shield, spear, ribbon, leftLeg, rightLeg;

    MosskinWarriorModel(ModelPart root) {
        super(root);
        body = root.getChild("body");
        tail = body.getChild("tail");
        sash = body.getChild("sash");
        head = body.getChild("head");
        plume = head.getChild("plume");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        right = body.getChild("right_arm");
        left = body.getChild("left_arm");
        spear = right.getChild("spear");
        ribbon = spear.getChild("ribbon");
        shield = left.getChild("shield");
        leftLeg = root.getChild("left_leg");
        rightLeg = root.getChild("right_leg");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var root = mesh.getRoot();
        var front = EnumSet.of(Direction.NORTH);
        var side = EnumSet.of(Direction.WEST);
        var body = root.addOrReplaceChild("body", CubeListBuilder.create()
                .texOffs(64, 0).addBox(-5, 0, -3, 10, 11, 6)
                .texOffs(0, 28).addBox(-5.5F, 0.1F, -3.55F, 11, 2, 7)
                .texOffs(38, 48).addBox(-4, 1.8F, 2.7F, 8, 8, 2), PartPose.offset(0, 5, 0));
        body.addOrReplaceChild("tail", CubeListBuilder.create()
                .texOffs(40, 28).addBox(-1.5F, 0, 0, 3, 3, 4), PartPose.offsetAndRotation(0, 10.2F, 2.85F, -15 * DEG_TO_RAD, 0, 0));
        body.addOrReplaceChild("sash", CubeListBuilder.create()
                .texOffs(0, 53).addBox(-2, 0, 0, 4, 9, 0, front), PartPose.offsetAndRotation(-2.6F, 1.85F, -3.61F, -8 * DEG_TO_RAD, 0, 11 * DEG_TO_RAD));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-5, -7.5F, -4.5F, 10, 8, 8)
                .texOffs(42, 41).addBox(-2, -2.38F, -5.8F, 4, 2, 2)
                .texOffs(0, 16).addBox(-5.5F, -8.8F, -5, 11, 3, 9)
                .texOffs(17, 52).addBox(-6, -6.38F, -5.65F, 12, 1, 3)
                .texOffs(86, 18).addBox(-1.5F, -7.9F, -6.37F, 3, 3, 2), PartPose.offset(0, 0, -0.15F));
        head.addOrReplaceChild("plume", CubeListBuilder.create()
                .texOffs(6, 53).addBox(-5, -6.5F, 0, 10, 8, 0, front), PartPose.offsetAndRotation(0, -8.3F, 0, -24 * DEG_TO_RAD, 0, -10 * DEG_TO_RAD));
        head.addOrReplaceChild("left_ear", CubeListBuilder.create()
                .texOffs(54, 16).addBox(0, -5.5F, 0, 6, 8, 0, front), PartPose.offsetAndRotation(4.8F, -3.5F, -1.45F, 0, -15 * DEG_TO_RAD, 6 * DEG_TO_RAD));
        var left_arm = body.addOrReplaceChild("left_arm", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-2, -1, -2, 4, 9, 4)
                .texOffs(64, 18).addBox(-2.5F, -1.85F, -3, 5, 4, 6), PartPose.offsetAndRotation(7, 2, 0, -34 * DEG_TO_RAD, 0, -5 * DEG_TO_RAD));
        root.addOrReplaceChild("left_leg", CubeListBuilder.create()
                .texOffs(16, 38).addBox(-2, 0, -2.9F, 4, 8, 5), PartPose.offset(2.42F, 16, 0));
        head.addOrReplaceChild("right_ear", CubeListBuilder.create()
                .texOffs(54, 24).addBox(-6, -5.5F, 0, 6, 8, 0, front), PartPose.offsetAndRotation(-4.8F, -3.5F, -1.45F, 0, 15 * DEG_TO_RAD, -6 * DEG_TO_RAD));
        var right_arm = body.addOrReplaceChild("right_arm", CubeListBuilder.create()
                .texOffs(0, 38).addBox(-2, -1, -2, 4, 9, 4)
                .texOffs(64, 18).addBox(-2.5F, -1.85F, -3, 5, 4, 6), PartPose.offsetAndRotation(-7, 2, 0, -26 * DEG_TO_RAD, 0, 5 * DEG_TO_RAD));
        root.addOrReplaceChild("right_leg", CubeListBuilder.create()
                .texOffs(16, 38).addBox(-2, 0, -2.9F, 4, 8, 5), PartPose.offset(-2.42F, 16, 0));
        left_arm.addOrReplaceChild("shield", CubeListBuilder.create()
                .texOffs(64, 30).addBox(-5.5F, -6.5F, -1.4F, 11, 13, 2)
                .texOffs(92, 30).addBox(-1.5F, -1.5F, -2.24F, 3, 3, 1), PartPose.offsetAndRotation(0, 6.25F, -2.91F, 34 * DEG_TO_RAD, -12 * DEG_TO_RAD, 0));
        var spear = right_arm.addOrReplaceChild("spear", CubeListBuilder.create()
                .texOffs(96, 0).addBox(-0.5F, -14, -0.5F, 1, 23, 1)
                .texOffs(100, 0).addBox(-1, -15, -1, 2, 3, 2)
                .texOffs(101, 6).addBox(-3.5F, -23, 0, 7, 9, 0, front)
                .texOffs(109, 21).addBox(0, -23, -3.5F, 0, 9, 7, side), PartPose.offsetAndRotation(0, 6.15F, -1.8F, 39 * DEG_TO_RAD, 0, -10 * DEG_TO_RAD));
        spear.addOrReplaceChild("ribbon", CubeListBuilder.create()
                .texOffs(102, 18).addBox(-6, 0, 0, 7, 7, 0, front), PartPose.offsetAndRotation(0, -13, 0, 0, 0, -15 * DEG_TO_RAD));
        return LayerDefinition.create(mesh, 128, 96);
    }

    private static float smooth(float t) {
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

    // 躯干枢轴位于颈肩高度（y=5），腰腹连接点在下方 11 像素（y=16），俯仰时同步补偿位移以严密咬合双腿髋部。
    private void applyTorsoPitch(float pitchDeg, float hipDrop, float hipZ) {
        float alpha = pitchDeg * DEG_TO_RAD;
        body.xRot += alpha;
        body.y += hipDrop + 11.0F * (1.0F - Mth.cos(alpha));
        body.z += hipZ - 11.0F * Mth.sin(alpha);
    }

    private static float meleeWind(float t) {
        if (t < 5.0F) return quadOut(t / 5.0F);
        if (t < 7.0F) return 1.0F - snapOut((t - 5.0F) / 2.0F);
        return 0.0F;
    }

    private static float meleeStrike(float t) {
        if (t < 5.0F) return 0.0F;
        if (t < 7.0F) return snapOut((t - 5.0F) / 2.0F);
        if (t < 10.0F) return 1.0F - 0.05F * ((t - 7.0F) / 3.0F);
        if (t < 17.0F) return 0.95F * (1.0F - smooth((t - 10.0F) / 7.0F));
        return 0.0F;
    }

    @Override
    public void setupAnim(State renderState) {
        super.setupAnim(renderState);
        float stride = renderState.walkAnimationPos;
        float amount = renderState.walkAnimationSpeed;
        float age = renderState.ageInTicks;
        float yaw = renderState.yRot;
        float pitch = renderState.xRot;
        float t = renderState.elapsed;
        float walk = Mth.cos(stride * 0.82F) * amount;
        float breath = Mth.sin(age * 0.095F + renderState.entityId);
        int state = renderState.action;

        float lookYaw = Mth.clamp(yaw, -46, 46) * DEG_TO_RAD;
        float lookPitch = Mth.clamp(pitch, -25, 23) * DEG_TO_RAD;
        head.yRot += lookYaw;
        head.xRot += lookPitch;
        spear.visible = !renderState.defeated;

        if (renderState.defeated) {
            float bow = state == BOW ? Mth.sin(Mth.PI * Mth.clamp(t / 30.0F, 0, 1)) : 0;
            applyTorsoPitch(22.0F * bow, 0, 0);
            head.xRot += 18.0F * bow * DEG_TO_RAD;
            right.xRot -= 52.0F * bow * DEG_TO_RAD;
            right.yRot -= 46.0F * bow * DEG_TO_RAD;
            left.xRot += 25.0F * DEG_TO_RAD * (1 - 0.35F * Math.abs(walk));
            shield.x += 2.0F;
            shield.z += 2.6F;
            shield.xRot -= 25.0F * DEG_TO_RAD;
            shield.yRot -= 59.0F * DEG_TO_RAD;
            applyLocomotion(stride, amount, breath, 0);
            return;
        }

        if (state == SLASH) {
            float wind = meleeWind(t);
            float strike = meleeStrike(t);
            float blend = Math.min(1.0F, wind + strike);
            float hipDrop = 0.75F * wind + 1.25F * strike;
            float hipZ = 0.45F * wind - 0.35F * strike;
            applyTorsoPitch(-10.0F * wind + 19.0F * strike, hipDrop, hipZ);
            body.yRot += (38.0F * wind - 44.0F * strike) * DEG_TO_RAD;
            body.zRot += (-4.0F * wind + 5.0F * strike) * DEG_TO_RAD;

            head.xRot += (8.0F * wind - 14.0F * strike) * DEG_TO_RAD;
            head.yRot += (-32.0F * wind + 37.0F * strike) * DEG_TO_RAD;
            head.zRot += (3.0F * wind - 4.0F * strike) * DEG_TO_RAD;

            leftLeg.y += hipDrop;
            leftLeg.z += -0.5F * wind - 2.1F * strike;
            leftLeg.xRot += (-12.0F * wind - 26.0F * strike) * DEG_TO_RAD;
            rightLeg.y += hipDrop;
            rightLeg.z += 1.4F * wind + 1.4F * strike;
            rightLeg.xRot += (22.0F * wind + 28.0F * strike) * DEG_TO_RAD;

            left.xRot += (-18.0F * wind + 28.0F * strike) * DEG_TO_RAD;
            left.yRot += (26.0F * wind - 28.0F * strike) * DEG_TO_RAD;
            left.zRot += (8.0F * wind - 22.0F * strike) * DEG_TO_RAD;
            shield.xRot += (14.0F * wind - 18.0F * strike) * DEG_TO_RAD;
            shield.yRot += (-16.0F * wind + 10.0F * strike) * DEG_TO_RAD;
            shield.zRot += (-12.0F * wind + 8.0F * strike) * DEG_TO_RAD;

            right.xRot += (-72.0F * wind - 42.0F * strike) * DEG_TO_RAD;
            right.yRot += (16.0F * wind - 38.0F * strike) * DEG_TO_RAD;
            right.zRot += (44.0F * wind + 10.0F * strike) * DEG_TO_RAD;
            spear.xRot += (44.0F * wind + 102.0F * strike) * DEG_TO_RAD;
            spear.yRot += (-14.0F * strike) * DEG_TO_RAD;
            spear.zRot += (-16.0F * wind + 14.0F * strike) * DEG_TO_RAD;

            applySecondaryInertia(wind, strike, 1.0F);
            applyLocomotion(stride, amount, breath, blend);
        } else if (state == THRUST) {
            float wind = meleeWind(t);
            float strike = meleeStrike(t);
            float blend = Math.min(1.0F, wind + strike);
            float hipDrop = 1.05F * wind + 1.40F * strike;
            float hipZ = 0.80F * wind - 1.60F * strike;
            applyTorsoPitch(8.0F * wind + 22.0F * strike, hipDrop, hipZ);
            body.yRot += (42.0F * wind - 44.0F * strike) * DEG_TO_RAD;
            body.zRot += (-3.0F * wind + 4.0F * strike) * DEG_TO_RAD;

            head.xRot += (-6.0F * wind - 17.0F * strike) * DEG_TO_RAD;
            head.yRot += (-38.0F * wind + 40.0F * strike) * DEG_TO_RAD;
            head.zRot += (-3.0F * strike) * DEG_TO_RAD;

            leftLeg.y += hipDrop;
            leftLeg.z += -0.5F * wind - 2.45F * strike;
            leftLeg.xRot += (-16.0F * wind - 28.0F * strike) * DEG_TO_RAD;
            rightLeg.y += hipDrop;
            rightLeg.z += 2.0F * wind + 1.1F * strike;
            rightLeg.xRot += (28.0F * wind + 32.0F * strike) * DEG_TO_RAD;

            left.xRot += (-26.0F * wind + 34.0F * strike) * DEG_TO_RAD;
            left.yRot += (34.0F * wind - 24.0F * strike) * DEG_TO_RAD;
            left.zRot += (6.0F * wind - 22.0F * strike) * DEG_TO_RAD;
            shield.xRot += (24.0F * wind - 20.0F * strike) * DEG_TO_RAD;
            shield.yRot += (-24.0F * wind + 8.0F * strike) * DEG_TO_RAD;
            shield.zRot += (-14.0F * wind + 6.0F * strike) * DEG_TO_RAD;

            right.xRot += (50.0F * wind - 62.0F * strike) * DEG_TO_RAD;
            right.yRot += (-24.0F * wind + 38.0F * strike) * DEG_TO_RAD;
            right.zRot += (12.0F * wind - 4.0F * strike) * DEG_TO_RAD;
            spear.xRot += (27.0F * wind + 141.0F * strike) * DEG_TO_RAD;
            spear.zRot += (10.0F * wind + 10.0F * strike) * DEG_TO_RAD;

            applySecondaryInertia(wind, strike * 1.12F, 1.0F);
            applyLocomotion(stride, amount, breath, blend);
        } else if (state == THROW) {
            float aim = t < 9.0F ? quadOut(t / 9.0F) : t < 11.0F ? 1.0F - snapOut((t - 9.0F) / 2.0F) : 0.0F;
            float hurl = t < 9.0F ? 0.0F : t < 11.0F ? snapOut((t - 9.0F) / 2.0F)
                    : t < 14.0F ? 1.0F - 0.1F * ((t - 11.0F) / 3.0F)
                    : t < 18.0F ? 0.9F * (1.0F - smooth((t - 14.0F) / 4.0F)) : 0.0F;
            float draw = t < 14.0F ? 0.0F : t < 18.0F ? smooth((t - 14.0F) / 4.0F)
                    : t < 24.0F ? 1.0F - smooth((t - 18.0F) / 6.0F) : 0.0F;
            float blend = Math.min(1.0F, aim + hurl + draw);

            float hipDrop = 0.95F * aim + 1.20F * hurl + 0.40F * draw;
            float hipZ = 0.50F * aim - 1.40F * hurl - 0.15F * draw;
            applyTorsoPitch(-14.0F * aim + 20.0F * hurl - 3.0F * draw, hipDrop, hipZ);
            body.yRot += (38.0F * aim - 38.0F * hurl + 16.0F * draw) * DEG_TO_RAD;
            body.zRot += (-5.0F * aim + 5.0F * hurl - 2.0F * draw) * DEG_TO_RAD;

            head.xRot += (10.0F * aim - 15.0F * hurl + 2.0F * draw) * DEG_TO_RAD;
            head.yRot += (-34.0F * aim + 34.0F * hurl - 12.0F * draw) * DEG_TO_RAD;
            head.zRot += (4.0F * aim - 4.0F * hurl + 1.0F * draw) * DEG_TO_RAD;

            leftLeg.y += hipDrop;
            leftLeg.z += -1.2F * aim - 2.1F * hurl - 0.5F * draw;
            leftLeg.xRot += (-18.0F * aim - 24.0F * hurl - 8.0F * draw) * DEG_TO_RAD;
            rightLeg.y += hipDrop;
            rightLeg.z += 1.8F * aim + 1.2F * hurl + 0.6F * draw;
            rightLeg.xRot += (24.0F * aim + 28.0F * hurl + 10.0F * draw) * DEG_TO_RAD;

            left.xRot += (-32.0F * aim + 30.0F * hurl - 6.0F * draw) * DEG_TO_RAD;
            left.yRot += (22.0F * aim - 22.0F * hurl + 6.0F * draw) * DEG_TO_RAD;
            left.zRot += (-14.0F * aim - 20.0F * hurl) * DEG_TO_RAD;
            shield.xRot += (20.0F * aim - 18.0F * hurl) * DEG_TO_RAD;
            shield.yRot += (-14.0F * aim + 10.0F * hurl) * DEG_TO_RAD;
            shield.zRot += (-8.0F * aim + 6.0F * hurl) * DEG_TO_RAD;

            // 掷矛瞬间手臂顺势下压，矛身沿抛射轨迹自然压头，随后探手向背甲抽出新矛。
            float follow = t >= 11.0F && t < 18.0F ? Mth.sin(Mth.PI * ((t - 11.0F) / 7.0F)) : 0.0F;
            right.xRot += (-122.0F * aim - 42.0F * hurl + 34.0F * follow + 38.0F * draw) * DEG_TO_RAD;
            right.yRot += (10.0F * aim + 24.0F * hurl - 36.0F * follow + 14.0F * draw) * DEG_TO_RAD;
            right.zRot += (34.0F * aim + 8.0F * hurl - 12.0F * follow + 14.0F * draw) * DEG_TO_RAD;

            spear.visible = t < RELEASE_AT || t >= 18.0F;
            spear.xRot += (185.0F * aim + 127.0F * hurl - 24.0F * draw) * DEG_TO_RAD;
            spear.yRot += (6.0F * aim) * DEG_TO_RAD;
            spear.zRot += (12.0F * aim + 10.0F * hurl) * DEG_TO_RAD;

            applySecondaryInertia(aim, hurl, 1.0F);
            ribbon.zRot += 18.0F * draw * DEG_TO_RAD;
            applyLocomotion(stride, amount, breath, blend);
        } else if (state == BLOCK || state == PARRY) {
            boolean parry = state == PARRY;
            float guard;
            float bash = 0.0F;
            if (!parry) {
                guard = smooth((t + 0.5F) / 3.0F) * (1.0F - smooth((t - 18.0F) / 4.0F));
            } else {
                if (t < 2.0F) {
                    bash = snapOut(t / 2.0F);
                    guard = 1.0F - bash;
                } else if (t < 5.0F) {
                    bash = 1.0F - 0.06F * ((t - 2.0F) / 3.0F);
                    guard = 0.0F;
                } else {
                    bash = 0.94F * (1.0F - smooth((t - 5.0F) / 6.0F));
                    guard = 0.0F;
                }
            }
            float blend = Math.min(1.0F, guard + bash);
            float hipDrop = 0.98F * guard + 1.35F * bash;
            float hipZ = 0.0F * guard - 1.15F * bash;
            applyTorsoPitch(10.5F * guard + 18.0F * bash, hipDrop, hipZ);
            body.yRot += (24.5F * guard + 34.0F * bash) * DEG_TO_RAD;
            body.zRot += (-4.0F * bash) * DEG_TO_RAD;

            head.xRot += (-8.5F * guard - 14.0F * bash) * DEG_TO_RAD;
            head.yRot += (-22.5F * guard - 31.0F * bash) * DEG_TO_RAD;
            head.zRot += (3.0F * bash) * DEG_TO_RAD;

            leftLeg.y += hipDrop;
            leftLeg.z += -1.52F * guard - 2.4F * bash;
            leftLeg.xRot += (-18.5F * guard - 26.0F * bash) * DEG_TO_RAD;
            rightLeg.y += hipDrop;
            rightLeg.z += 1.42F * guard + 1.4F * bash;
            rightLeg.xRot += (20.5F * guard + 28.0F * bash) * DEG_TO_RAD;

            // 以沉腰弓步与前臂旋转架起方盾，弹反时用阔面盾脐向前上方猛振，不脱出肩窝。
            left.xRot += (-29.0F * guard - 38.0F * bash) * DEG_TO_RAD;
            left.yRot += (38.5F * guard + 22.0F * bash) * DEG_TO_RAD;
            left.zRot += (10.0F * guard - 16.0F * bash) * DEG_TO_RAD;
            shield.x += 1.1F * guard + 0.6F * bash;
            shield.y += -2.25F * guard - 0.7F * bash;
            shield.z += -0.52F * guard - 1.6F * bash;
            shield.xRot += (27.0F * guard + 26.0F * bash) * DEG_TO_RAD;
            shield.yRot += (-52.5F * guard - 48.0F * bash) * DEG_TO_RAD;
            shield.zRot += (-8.0F * guard + 8.0F * bash) * DEG_TO_RAD;

            right.xRot += (21.0F * guard + 38.0F * bash) * DEG_TO_RAD;
            right.yRot += (-10.5F * guard + 14.0F * bash) * DEG_TO_RAD;
            right.zRot += (14.5F * guard + 24.0F * bash) * DEG_TO_RAD;
            spear.xRot += (33.0F * guard + 44.0F * bash) * DEG_TO_RAD;
            spear.zRot += (6.0F * guard + 10.0F * bash) * DEG_TO_RAD;

            applySecondaryInertia(0.0F, bash, -1.0F);
            applyLocomotion(stride, amount, breath, blend);
        } else {
            applyLocomotion(stride, amount, breath, 0.0F);
        }
    }

    private void applySecondaryInertia(float wind, float strike, float dir) {
        plume.xRot += (-12.0F * wind + 19.0F * strike) * DEG_TO_RAD;
        plume.zRot += (8.0F * wind - 12.0F * strike) * dir * DEG_TO_RAD;
        leftEar.yRot += (8.0F * wind - 15.0F * strike) * dir * DEG_TO_RAD;
        leftEar.zRot += (-10.0F * wind + 17.0F * strike) * DEG_TO_RAD;
        rightEar.yRot += (-8.0F * wind + 15.0F * strike) * dir * DEG_TO_RAD;
        rightEar.zRot += (-12.0F * wind + 16.0F * strike) * DEG_TO_RAD;
        sash.xRot += (-10.0F * wind + 23.0F * strike) * DEG_TO_RAD;
        sash.zRot += (-8.0F * wind + 12.0F * strike) * dir * DEG_TO_RAD;
        tail.xRot += (10.0F * wind - 23.0F * strike) * DEG_TO_RAD;
        tail.yRot += (-12.0F * wind + 15.0F * strike) * dir * DEG_TO_RAD;
        ribbon.zRot += (22.0F * wind - 34.0F * strike) * DEG_TO_RAD;
    }

    private void applyLocomotion(float stride, float amount, float breath, float combatBlend) {
        float free = 1.0F - combatBlend;
        float phase = stride * 0.82F;
        float walk = Mth.cos(phase) * amount;
        float gait = Math.min(1.0F, amount * 1.75F) * free;
        float walkCos = Mth.cos(phase) * gait;
        float walkSin = Mth.sin(phase) * gait;
        float stepSink = (walkCos * walkCos - 0.30F * gait) * 0.62F;
        float marchPitchDeg = 2.6F * gait + 1.4F * walkCos * walkCos;
        float marchRoll = 2.0F * walkSin * DEG_TO_RAD;
        float marchYaw = 0.10F * walk * free;
        float stepPulse = Mth.sin(phase * 2.0F - 0.5F) * gait;

        applyTorsoPitch(marchPitchDeg, stepSink, 0.0F);
        body.y -= breath * 0.11F;
        body.x += 11.0F * Mth.sin(marchRoll);
        body.yRot += marchYaw;
        body.zRot += marchRoll;

        head.xRot -= 0.65F * marchPitchDeg * DEG_TO_RAD;
        head.yRot -= 0.70F * marchYaw;
        head.zRot -= 0.70F * marchRoll;

        leftEar.zRot += breath * 0.045F + 0.08F * stepPulse;
        rightEar.zRot -= breath * 0.045F + 0.08F * stepPulse;
        plume.xRot += breath * 0.04F - 0.14F * stepPulse - 0.10F * gait;

        float leftAir = Math.max(0.0F, -walkSin);
        float rightAir = Math.max(0.0F, walkSin);
        leftLeg.y += stepSink - 0.95F * leftAir * leftAir * (3.0F - 2.0F * leftAir);
        rightLeg.y += stepSink - 0.95F * rightAir * rightAir * (3.0F - 2.0F * rightAir);
        leftLeg.xRot += -1.05F * walk * free;
        rightLeg.xRot += 1.05F * walk * free;

        tail.xRot += 0.16F * stepPulse + 0.08F * breath;
        tail.yRot += -0.22F * walkSin;
        sash.xRot -= 0.14F * gait + 0.22F * Math.abs(walkSin);
        sash.zRot += -0.10F * walkSin;
        right.xRot += (-0.36F * walk + 0.03F * breath) * free;
        left.xRot += (0.30F * walk - 0.03F * breath) * free;
        ribbon.zRot += breath * 0.12F + walk * 0.32F * free;
    }
}
