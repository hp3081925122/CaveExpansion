package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestBroodmother;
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

final class ForestBroodmotherModel extends EntityModel<ForestBroodmotherModel.State> {
    static final class State extends LivingEntityRenderState {
        byte action;
        float elapsed;
        int phase = 1;
    }

    private static final float RAD = Mth.DEG_TO_RAD;
    private static final float[] WALK_LEG_BIAS = {-6.5F, -3.5F, -1.0F, -5.5F};
    private static final float[] WALK_LEG_AMP = {4.8F, 5.0F, 5.0F, 4.6F};
    private static final float[] WALK_LEG_LIFT = {8.0F, 8.0F, 7.0F, 6.0F};
    private final ModelPart body, head, abdomen, crown;
    private final ModelPart[] fangs = new ModelPart[2], fans = new ModelPart[2], claws = new ModelPart[2];
    private final ModelPart[] hips = new ModelPart[8], shins = new ModelPart[8];
    private final ModelPart[] silk = new ModelPart[8], petals = new ModelPart[8];

    ForestBroodmotherModel(ModelPart root) {
        super(root);
        body = root.getChild("mantis");
        head = body.getChild("mask");
        crown = head.getChild("crown");
        abdomen = body.getChild("lantern");
        for (int i = 0; i < silk.length; i++) {
            silk[i] = root.getChild("silk_" + i);
            petals[i] = silk[i].getChild("petal_" + i);
        }
        for (int side = 0; side < 2; side++) {
            String k = side == 0 ? "l" : "r";
            fangs[side] = head.getChild("fang_" + k);
            fans[side] = body.getChild("fan_" + k);
            claws[side] = body.getChild("blade_" + k);
            for (int i = 0; i < 4; i++) {
                int j = side * 4 + i;
                hips[j] = body.getChild("hip_" + k + i);
                shins[j] = hips[j].getChild("tibia_" + k + i);
            }
        }
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var base = mesh.getRoot();
        var paper = EnumSet.of(Direction.NORTH);
        var mantis = base.addOrReplaceChild("mantis", CubeListBuilder.create()
                .texOffs(142, 0).addBox(-11, -8, -10, 22, 14, 20), PartPose.offset(0, 6, 0));
        mantis.addOrReplaceChild("lantern", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-14, -14, 0, 28, 24, 24)
                .texOffs(172, 49).addBox(-9, -7, 23, 18, 15, 5),
                PartPose.offsetAndRotation(0, -2, 6, 20 * RAD, 0, 0));
        var mask = mantis.addOrReplaceChild("mask", CubeListBuilder.create()
                .texOffs(54, 49).addBox(-10, -8, -13, 20, 14, 13)
                .texOffs(72, 82).addBox(-3, -10, -14, 6, 7, 4), PartPose.offset(0, -3, -8));
        var crest = mask.addOrReplaceChild("crown", CubeListBuilder.create()
                .texOffs(219, 49).addBox(-4.5F, -11, 0, 9, 13, 0, paper),
                PartPose.offsetAndRotation(0, -7, -8.9F, -19 * RAD, 0, 0));
        float[] depths = {-7.5F, -2.5F, 3, 8.5F};
        float[] angles = {55, 19, -18, -54};
        for (int s : new int[]{1, -1}) {
            boolean left = s > 0;
            String k = left ? "l" : "r";
            // 冠翼从额心两侧向后包住头甲，随原冠饰一起俯仰。
            crest.addOrReplaceChild("crest_" + k, CubeListBuilder.create()
                    .texOffs(left ? 228 : 240, 49).addBox(left ? 0 : -11, -9, 0, 11, 11, 0, paper),
                    PartPose.offsetAndRotation(2.5F * s, 0, 0.1F, 0, -38 * s * RAD, 0));
            mask.addOrReplaceChild("fang_" + k, CubeListBuilder.create()
                    .texOffs(0, 82).addBox(left ? -2 : -3, -2, -5, 5, 9, 6)
                    .texOffs(left ? 138 : 148, 82).addBox(left ? -6 : -3, 4, -4.5F, 9, 9, 0, paper),
                    PartPose.offsetAndRotation(s * 6, 4, -11, 12 * RAD, -14 * s * RAD, 6 * s * RAD));
            mantis.addOrReplaceChild("fan_" + k, CubeListBuilder.create()
                    .texOffs(left ? 0 : 27, 49).addBox(left ? -1 : -25, -18, 0, 26, 32, 0, paper),
                    PartPose.offsetAndRotation(9 * s, -5, 0, 0, -49 * s * RAD, -8 * s * RAD));
            mantis.addOrReplaceChild("blade_" + k, CubeListBuilder.create()
                    .texOffs(121, 49).addBox(left ? -1 : -4, -3, -19, 5, 6, 20)
                    .texOffs(left ? 23 : 35, 82).addBox(left ? -4.5F : -6.5F, -1, -18.5F, 11, 14, 0, paper),
                    PartPose.offsetAndRotation(9 * s, -1, -8, 3 * RAD, -17 * s * RAD, 0));
            for (int i = 0; i < 4; i++) {
                var hip = mantis.addOrReplaceChild("hip_" + k + i, CubeListBuilder.create()
                        .texOffs(93, 82).addBox(left ? -1 : -16, -2.5F, -2.5F, 17, 5, 5),
                        PartPose.offsetAndRotation(8 * s, 0, depths[i], 0, angles[i] * s * RAD, -32 * s * RAD));
                hip.addOrReplaceChild("tibia_" + k + i, CubeListBuilder.create()
                        .texOffs(227, 0).addBox(-2, -1.45F, -2, 4, 29, 4)
                        .texOffs(47, 82).addBox(-3, -2.6F, -3, 6, 6, 6),
                        PartPose.offsetAndRotation(15 * s, 0, 0, 0, 0, 8 * s * RAD));
            }
        }
        for (int i = 0; i < 8; i++) {
            var silk = base.addOrReplaceChild("silk_" + i, CubeListBuilder.create()
                    .texOffs(105, 0).addBox(-7, -25, -16.9F, 14, 25, 0, paper),
                    PartPose.offsetAndRotation(0, 24, 0, 0, 45 * i * RAD, 0));
            silk.addOrReplaceChild("petal_" + i, CubeListBuilder.create()
                    .texOffs(120, 0).addBox(-7, -23, 0, 14, 23, 0, paper),
                    PartPose.offsetAndRotation(0, -25, -16.9F, -47.25F * RAD, 0, 0));
        }
        return LayerDefinition.create(mesh, 256, 256);
    }

    private static float ease(float value) {
        float t = Mth.clamp(value, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static float snapOut(float value) {
        float rev = 1 - Mth.clamp(value, 0, 1);
        return 1 - rev * rev * rev;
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
        float open = 0, lift = 0, slash = 0, spread = 0;
        float brace = 0, twist = 0, heave = 0, rake = 0, clawCross = 0, clawThrust = 0;
        float walk = action == ForestBroodmother.IDLE ? Math.min(1, amount * 2.4F) : 0;
        float beat = stride * 0.78F;

        for (int i = 0; i < silk.length; i++) {
            var leaf = silk[i];
            leaf.visible = action == ForestBroodmother.EMERGE && t < 35 + 2 * (i % 3);
            if (leaf.visible) {
                float tear = snapOut((t - 14 - (i % 3) * 2) / 18.0F);
                leaf.xRot = 32 * tear * RAD;
                petals[i].xRot += 98 * tear * RAD;
                leaf.xScale = 1 + tear * 0.28F;
                leaf.yScale = 1 - tear;
                leaf.zScale = 1 + tear * 0.34F;
            }
        }

        switch (action) {
            case ForestBroodmother.EMERGE -> {
                float pulse = t < 14 ? Mth.sin(t * 1.7F) * 0.04F * (t / 14.0F) : 0;
                float wake = snapOut((t - 12) / 22.0F);
                float scale = 0.38F + 0.62F * wake + pulse;
                float roar = ease((t - 30) / 8.0F) * (1 - ease((t - 54) / 16.0F));
                float tremor = roar * Mth.sin(t * 2.6F);
                open = spread = 1.25F * roar;
                lift = 1.15F * roar;
                heave = 0.55F * roar;
                clawThrust = 0.6F * roar;
                body.xScale = body.yScale = body.zScale = scale;
                body.y += 18 * (1 - scale) - roar * 5.0F;
                body.xRot += (-18 * roar + 1.8F * tremor) * RAD;
                head.xRot = (20 * (1 - wake) - 24 * roar + 2.5F * tremor) * RAD;
                abdomen.xRot += (-15 * (1 - wake) + 22 * roar) * RAD;
                crown.xRot += (18 * (1 - wake) - 20 * roar) * RAD;
            }
            case ForestBroodmother.SWEEP -> {
                float wind = ease(t / 7.0F);
                float cut = snapOut((t - 7.0F) / 2.0F);
                float rec = ease((t - 12.0F) / 8.0F);
                float charge = wind * (1 - cut);
                float strike = cut * (1 - rec);
                open = 1.05F * charge + 0.65F * strike;
                spread = 1.15F * charge + 0.55F * strike;
                lift = 1.25F * charge + 0.38F * strike;
                slash = -0.65F * charge + 1.38F * strike;
                twist = 34.0F * charge - 38.0F * strike;
                rake = 1.1F * charge - 0.85F * strike;
                brace = 0.85F * charge + 1.1F * strike;
                clawCross = strike;
                clawThrust = 0.35F * charge + 1.15F * strike;
                body.z += 4.5F * charge - 10.5F * strike;
                body.y += -2.5F * charge + 3.8F * strike;
                body.xRot += (-14.0F * charge + 10.0F * strike) * RAD;
                body.zRot += twist * 0.32F * RAD;
                head.xRot = (-16.0F * charge + 8.0F * strike) * RAD;
                abdomen.xRot += (18.0F * charge + 16.0F * strike) * RAD;
                crown.xRot += (-14.0F * charge + 10.0F * strike) * RAD;
            }
            case ForestBroodmother.QUAKE -> {
                float crouch = ease(t / 4.0F) * (1 - ease((t - 4.0F) / 4.0F));
                float rear = ease((t - 3.0F) / 9.0F);
                float down = snapOut((t - 13.0F) / 2.0F);
                float rec = ease((t - 19.0F) / 15.0F);
                heave = rear * (1 - down);
                float crush = down * (1 - rec);
                float tremor = heave > 0.85F ? Mth.sin(t * 3.0F) * (heave - 0.85F) * 6.0F : 0;
                float shock = (t >= 15 && t < 21) ? Mth.sin((t - 15) * 2.1F) * (1 - (t - 15) / 6.0F) : 0;
                brace = crouch + 0.6F * heave + 1.45F * crush;
                lift = 1.72F * heave - 0.55F * crush;
                slash = -0.35F * heave + 0.65F * crush;
                spread = 1.2F * heave + 0.9F * crush;
                open = 1.35F * heave + 0.65F * crush;
                clawThrust = 0.5F * heave + 0.9F * crush;
                body.y += 3.5F * crouch - 8.5F * heave + 8.5F * crush + 1.2F * shock;
                body.z += 4.5F * heave - 7.5F * crush;
                body.xRot += (-28.0F * heave + 15.0F * crush + 2.0F * tremor) * RAD;
                head.xRot = (-14.0F * heave + 14.0F * crush) * RAD;
                abdomen.xRot += (32.0F * heave + 18.0F * crush + 5.0F * shock) * RAD;
                crown.xRot += (-24.0F * heave + 18.0F * crush) * RAD;
            }
            case ForestBroodmother.RAZOR -> {
                float charge = ease(t / 10.0F);
                float burst = snapOut((t - 11.0F) / 2.0F);
                float rec = ease((t - 17.0F) / 14.0F);
                float coil = charge * (1 - burst);
                float snap = burst * (1 - rec);
                float tremor = coil > 0.75F ? Mth.sin(t * 3.2F) * (coil - 0.75F) * 4.0F : 0;
                brace = 1.1F * coil + 0.95F * snap;
                spread = 0.4F * coil + 1.35F * snap;
                open = 0.35F * coil + 1.45F * snap;
                lift = 0.72F * coil + 0.85F * snap;
                slash = 1.45F * coil - 1.45F * snap;
                clawCross = coil;
                clawThrust = 0.85F * coil + 1.1F * snap;
                body.z += 6.0F * coil - 9.5F * snap;
                body.y += 4.5F * coil - 3.0F * snap;
                body.xRot += (10.0F * coil - 12.0F * snap + 1.5F * tremor) * RAD;
                head.xRot = (14.0F * coil - 18.0F * snap) * RAD;
                abdomen.xRot += (28.0F * coil - 12.0F * snap) * RAD;
                crown.xRot += (12.0F * coil - 20.0F * snap) * RAD;
            }
            case ForestBroodmother.FALL -> {
                float aimUp = ease(t / 13.0F);
                float pull = snapOut((t - 18.0F) / 3.0F);
                float rec = ease((t - 24.0F) / 8.0F);
                heave = aimUp * (1 - pull);
                float yank = pull * (1 - rec);
                float pulse = heave * Mth.sin(t * 1.4F) * 0.15F;
                lift = 1.75F * heave - 0.55F * yank;
                brace = 0.7F * heave + 1.35F * yank;
                spread = 1.15F * heave + 0.85F * yank;
                slash = -0.3F * heave + 0.85F * yank;
                open = 1.3F * heave + 0.6F * yank + pulse;
                clawThrust = 0.45F * heave + 0.85F * yank;
                body.y += -5.5F * heave + 7.0F * yank;
                body.z += 3.0F * heave - 5.5F * yank;
                body.xRot += (-18.0F * heave + 14.0F * yank) * RAD;
                head.xRot = (-26.0F * heave + 16.0F * yank) * RAD;
                abdomen.xRot += (36.0F * heave + 10.0F * yank) * RAD;
                crown.xRot += (-26.0F * heave + 18.0F * yank) * RAD;
            }
            case ForestBroodmother.WEAVE -> {
                float coil = ease(t / 9.0F);
                float fire = snapOut((t - 10.0F) / 2.0F);
                float rec = ease((t - 15.0F) / 7.0F);
                float draw = coil * (1 - fire);
                float spit = fire * (1 - rec);
                brace = 0.9F * draw + 1.1F * spit;
                spread = 0.95F * draw + 1.2F * spit;
                open = 0.9F * draw + 0.65F * spit;
                lift = 0.85F * draw - 0.45F * spit;
                slash = -0.4F * draw + 0.45F * spit;
                clawThrust = 0.5F * spit;
                body.z += 5.0F * draw - 9.5F * spit;
                body.y += -2.0F * draw + 4.5F * spit;
                body.xRot += (-10.0F * draw + 14.0F * spit) * RAD;
                abdomen.xRot += (36.0F * draw - 26.0F * spit) * RAD;
                head.xRot = (-14.0F * draw + 26.0F * spit) * RAD;
            }
            case ForestBroodmother.MOLT, ForestBroodmother.CALL -> {
                float crouch = ease(t / 7.0F);
                float burst = snapOut((t - 8.0F) / 3.0F);
                float rec = ease((t - 20.0F) / 8.0F);
                float coil = crouch * (1 - burst);
                float roar = burst * (1 - rec);
                float fury = action == ForestBroodmother.MOLT ? 1.22F : 1.0F;
                float tremor = roar * Mth.sin(t * 2.9F) * fury;
                open = -0.2F * coil + 1.45F * roar * fury;
                spread = 0.2F * coil + 1.35F * roar * fury;
                lift = -0.15F * coil + 1.25F * roar * fury;
                slash = 0.95F * coil - 0.75F * roar * fury;
                heave = 0.65F * roar * fury;
                brace = coil + 0.6F * roar;
                clawThrust = 0.5F * coil + 0.7F * roar;
                body.y += 4.5F * coil - 5.5F * roar * fury;
                body.z += 2.5F * coil - 3.5F * roar;
                body.xRot += (10.0F * coil - 18.0F * roar * fury + 2.0F * tremor) * RAD;
                head.xRot = (14.0F * coil - 24.0F * roar * fury + 3.0F * tremor) * RAD;
                abdomen.xRot += (-8.0F * coil + 28.0F * roar * fury) * RAD;
                crown.xRot += (12.0F * coil - 26.0F * roar * fury) * RAD;
            }
            default -> {
                float breath = Mth.sin(age * Mth.PI / 28);
                float pulse2 = Mth.sin(beat * 2) * walk;
                float sway = Mth.cos(beat) * walk;
                open = (0.08F + 0.08F * breath) * (1 - walk) + (0.355F + 0.04F * pulse2) * walk + 0.18F * (state.phase - 1);
                lift = 0.04F * breath * (1 - walk);
                spread = (0.1F + 0.08F * breath) * (1 - walk) + 0.15F * walk;
                body.y += 0.4F * pulse2;
                body.xRot += 1.2F * pulse2 * RAD;
                body.yRot += 1.5F * sway * RAD;
                body.zRot += 1.2F * sway * RAD;
                head.yRot = Mth.clamp(yaw, -28, 28) * RAD - 1.0F * sway * RAD;
                head.xRot = (Mth.clamp(pitch, -15, 18) * 0.5F - 1.5F * breath * (1 - walk) - 1.2F * pulse2) * RAD;
                abdomen.xRot += (breath * 2.2F * (1 - walk) + 2.4F * Mth.sin(beat * 2 - 0.6F) * walk) * RAD;
                crown.xRot += 1.5F * pulse2 * RAD;
            }
        }
        body.yRot += twist * RAD;
        head.yRot -= twist * 0.52F * RAD;
        float compression = action == ForestBroodmother.EMERGE ? 0 : (body.y - 6) * 0.9F;
        for (int side = 0; side < 2; side++) {
            int s = side == 0 ? 1 : -1;
            fans[side].yRot += open * s * 38 * RAD;
            fans[side].zRot -= (open * 10 - 5.5F * walk) * s * RAD;
            float clawBob = Mth.sin(beat + (side == 0 ? 0 : Mth.PI)) * walk;
            claws[side].x += s * 2.2F * clawThrust;
            claws[side].z -= 5.5F * clawThrust + 2.2F * walk;
            claws[side].xRot += (-lift * 44 + slash * 9 + s * rake * 12 + s * clawCross * 7
                    + 9.0F * walk + 2.5F * clawBob) * RAD;
            claws[side].yRot += (s * (-lift * 22 + slash * 28 + heave * 22 + 12.0F * walk + 2.0F * clawBob) - rake * 16) * RAD;
            claws[side].zRot += s * (lift * 8 - 3.0F * walk) * RAD;
            fangs[side].xRot -= spread * 13 * RAD;
            fangs[side].yRot -= s * spread * 20 * RAD;
            for (int i = 0; i < 4; i++) {
                int j = side * 4 + i;
                float legPhase = beat - i * 1.55F + (side == 0 ? 0 : Mth.PI);
                float swing = -Mth.cos(legPhase) * walk;
                float step = Math.max(0, Mth.sin(legPhase)) * walk;
                hips[j].yRot += (s * (WALK_LEG_BIAS[i] * walk + swing * WALK_LEG_AMP[i] + (1.5F - i) * brace * 5.0F)
                        - twist * 0.65F) * RAD;
                hips[j].zRot += (s * (-step * WALK_LEG_LIFT[i] + heave * (i < 2 ? 26 : 9) - compression)
                        - twist * 0.22F) * RAD;
                shins[j].zRot -= s * (step * 6.0F - swing * 2.0F + heave * 14 - brace * 4.5F) * RAD;
            }
        }
    }
}
