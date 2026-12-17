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

final class MossAntlerDeerModel extends EntityModel<MossAntlerDeerModel.State> {
    static final class State extends LivingEntityRenderState {
        boolean mossy;
        boolean fleeing;
        float grazing;
        boolean alarmed;
    }

    private static final float DEG = Mth.DEG_TO_RAD;
    private final ModelPart body, neck, head, tail;
    private final ModelPart[] growth;
    private final Side left, right;

    private record Side(ModelPart ear, ModelPart antler, ModelPart fore, ModelPart cannon, ModelPart hoof,
                        ModelPart thigh, ModelPart hock, ModelPart hind) {
        static Side read(ModelPart body, ModelPart head, String side) {
            var fore = body.getChild("fore_" + side);
            var cannon = fore.getChild("cannon_" + side);
            var thigh = body.getChild("thigh_" + side);
            var hock = thigh.getChild("hock_" + side);
            return new Side(head.getChild("ear_" + side), head.getChild("antler_" + side), fore, cannon,
                    cannon.getChild("hoof_" + side), thigh, hock, hock.getChild("hind_" + side));
        }

        void pose(int sign, float step, float swing, float graze, float ears, boolean running, boolean baby) {
            antler.visible = !baby;
            ear.zRot += sign * ears * DEG;
            // 前后腿交错迈步，收腿时单独弯曲膝关节和跗关节，保留前后蹄间距。
            float stride = sign * step;
            float bend = Math.max(0, -sign * swing);
            float fold = Math.max(0, sign * swing);
            fore.xRot += (stride * (running ? 16 : 13) - sign * graze * 6 - bend * 12) * DEG;
            cannon.xRot += bend * (running ? 38 : 29) * DEG;
            hoof.xRot += (bend * 10 - 8 * stride + sign * graze * 6) * DEG;
            thigh.xRot -= stride * (running ? 17 : 13) * DEG;
            hock.xRot += fold * (running ? 25 : 16) * DEG;
            hind.xRot -= fold * (running ? 33 : 20) * DEG;
        }
    }

    MossAntlerDeerModel(ModelPart base) {
        super(base);
        body = base.getChild("body");
        neck = body.getChild("neck");
        head = neck.getChild("head");
        tail = body.getChild("tail");
        left = Side.read(body, head, "l");
        right = Side.read(body, head, "r");
        var l = left.antler.getChild("beam_l");
        var r = right.antler.getChild("beam_r");
        growth = new ModelPart[]{l.getChild("moss_l"), l.getChild("lichen_l"), r.getChild("moss_r"),
                r.getChild("lichen_r"), l.getChild("stem"), l.getChild("sprout")};
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var base = mesh.getRoot();
        var paper = EnumSet.of(Direction.NORTH);
        var body = base.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3.5F, -4, -9, 7, 8, 18),
                PartPose.offset(0, 6.4F, 0));
        var neck = body.addOrReplaceChild("neck", CubeListBuilder.create().texOffs(51, 0)
                .addBox(-2.5F, -14, -2.5F, 5, 15, 5),
                PartPose.offsetAndRotation(0, 2.4F, -7.4F, 17 * DEG, 0, 0));
        var head = neck.addOrReplaceChild("head", CubeListBuilder.create().texOffs(72, 0)
                .addBox(-3.5F, -3.3F, -3.55F, 7, 6, 6),
                PartPose.offsetAndRotation(0, -13.45F, -0.92F, -17 * DEG, 0, 0));
        var snout = head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(99, 0)
                .addBox(-1.5F, -1.5F, -5, 3, 3, 5),
                PartPose.offsetAndRotation(0, 1.55F, -3.13F, 7 * DEG, 0, 0));
        snout.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(116, 0)
                .addBox(-1, -0.53F, -0.86F, 2, 1, 1),
                PartPose.offset(0, -0.75F, -4.82F));
        body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(72, 14)
                .addBox(-1.5F, -1.6F, -0.5F, 3, 3, 4),
                PartPose.offsetAndRotation(0, -2.24F, 8.7F, 42 * DEG, 0, 0));
        for (int s : new int[]{1, -1}) {
            boolean left = s > 0;
            String side = left ? "l" : "r";
            head.addOrReplaceChild("ear_" + side, CubeListBuilder.create().texOffs(left ? 87 : 102, 14)
                    .addBox(left ? -0.3F : -5.7F, -1.5F, -0.64F, 6, 3, 1),
                    PartPose.offsetAndRotation(3 * s, -0.94F, 0.56F, 0, -37 * s * DEG, -12 * s * DEG));
            var antler = head.addOrReplaceChild("antler_" + side, CubeListBuilder.create().texOffs(0, 28)
                    .addBox(-1, -3, -1, 2, 4, 2),
                    PartPose.offsetAndRotation(2.25F * s, -2.7F, 0.45F, -10 * DEG, 0, 14 * s * DEG));
            var beam = antler.addOrReplaceChild("beam_" + side, CubeListBuilder.create().texOffs(left ? 0 : 31, 53)
                    .addBox(left ? -0.8F : -12.2F, -0.94F, -0.98F, 13, 2, 2),
                    PartPose.offsetAndRotation(0.1F * s, -2.24F, 0, 0, -37 * s * DEG, -31 * s * DEG));
            beam.addOrReplaceChild("moss_" + side, CubeListBuilder.create().texOffs(59, 28)
                    .addBox(-3, -1, -1.42F, 6, 1, 3),
                    PartPose.offset(2.58F * s, -0.87F, 0));
            beam.addOrReplaceChild("lichen_" + side, CubeListBuilder.create().texOffs(left ? 78 : 85, 28)
                    .addBox(-3, 0, 0, 6, 4, 0, paper),
                    PartPose.offset(2.58F * s, -1.63F, -1.45F));
            beam.addOrReplaceChild("outer_" + side, CubeListBuilder.create().texOffs(92, 28)
                    .addBox(-1, -3.67F, -0.96F, 2, 4, 2),
                    PartPose.offsetAndRotation(11.3F * s, -0.3F, 0, 0, 4 * s * DEG, 16 * s * DEG));
            var fork = beam.addOrReplaceChild("fork_" + side, CubeListBuilder.create().texOffs(101, 28)
                    .addBox(-1, -7.62F, -0.92F, 2, 8, 2),
                    PartPose.offsetAndRotation(7.25F * s, -0.65F, 0, -8 * DEG, 4 * s * DEG, 26 * s * DEG));
            var tine = fork.addOrReplaceChild("tine_" + side, CubeListBuilder.create().texOffs(110, 28)
                    .addBox(-1, -4.35F, -1, 2, 5, 2),
                    PartPose.offsetAndRotation(0, -3.24F, 0.075F, 0, 0, -98 * s * DEG));
            tine.addOrReplaceChild("prong_" + side, CubeListBuilder.create().texOffs(92, 28)
                    .addBox(-1, -3.58F, -0.944F, 2, 4, 2),
                    PartPose.offsetAndRotation(0, -3.42F, 0, 13 * DEG, 0, 66 * s * DEG));
            var fore = body.addOrReplaceChild("fore_" + side, CubeListBuilder.create().texOffs(0, 39)
                    .addBox(-1.5F, -1, -1.5F, 3, 9, 3),
                    PartPose.offsetAndRotation(2.27F * s, 1.1F, -6.48F, -4 * DEG, 0, 0));
            var cannon = fore.addOrReplaceChild("cannon_" + side, CubeListBuilder.create().texOffs(13, 39)
                    .addBox(-1, -0.49F, -1, 2, 8, 2),
                    PartPose.offsetAndRotation(0, 7.6F, 0, 2 * DEG, 0, 0));
            cannon.addOrReplaceChild("hoof_" + side, CubeListBuilder.create().texOffs(22, 39)
                    .addBox(-1, -0.12F, -1.57F, 2, 2, 3),
                    PartPose.offsetAndRotation(0.062F * s, 7.05F, 0, 2 * DEG, 0, 0));
            var thigh = body.addOrReplaceChild("thigh_" + side, CubeListBuilder.create().texOffs(33, 39)
                    .addBox(-1.5F, -1.3F, -2.46F, 3, 7, 5),
                    PartPose.offsetAndRotation(2.33F * s, 0.6F, 6.23F, -12 * DEG, 0, 0));
            var hock = thigh.addOrReplaceChild("hock_" + side, CubeListBuilder.create().texOffs(50, 39)
                    .addBox(-1.5F, -0.85F, -1.54F, 3, 6, 3),
                    PartPose.offsetAndRotation(0.073F * s, 4.76F, -0.1F, 50 * DEG, 0, 0));
            var hind = hock.addOrReplaceChild("hind_" + side, CubeListBuilder.create().texOffs(63, 39)
                    .addBox(-1, -0.52F, -1, 2, 8, 2),
                    PartPose.offsetAndRotation(0, 4.77F, 0, -46 * DEG, 0, 0));
            hind.addOrReplaceChild("rear_" + side, CubeListBuilder.create().texOffs(22, 39)
                    .addBox(-1, -0.1F, -1.55F, 2, 2, 3),
                    PartPose.offsetAndRotation(0.062F * s, 6.74F, 0, 8 * DEG, 0, 0));
        }
        var mossyBeam = head.getChild("antler_l").getChild("beam_l");
        var stem = mossyBeam.addOrReplaceChild("stem", CubeListBuilder.create().texOffs(73, 39)
                .addBox(-0.5F, -1.83F, -0.5F, 1, 2, 1),
                PartPose.offsetAndRotation(1.43F, -1.78F, -0.12F, 0, 0, 8 * DEG));
        stem.addOrReplaceChild("cap", CubeListBuilder.create().texOffs(78, 39)
                .addBox(-1.5F, -0.93F, -1, 3, 1, 2),
                PartPose.offsetAndRotation(0, -1.72F, 0, 0, 0, -5 * DEG));
        var sprout = mossyBeam.addOrReplaceChild("sprout", CubeListBuilder.create().texOffs(89, 39)
                .addBox(-0.5F, -0.96F, -0.5F, 1, 1, 1),
                PartPose.offsetAndRotation(4.55F, -1.8F, 0.32F, 0, 0, 15 * DEG));
        sprout.addOrReplaceChild("bud", CubeListBuilder.create().texOffs(94, 39)
                .addBox(-1, -1, -1, 2, 1, 2),
                PartPose.offsetAndRotation(0, -0.84F, 0, 0, 0, 4 * DEG));
        return LayerDefinition.create(mesh, 128, 64);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float stride = state.walkAnimationPos;
        float amount = state.walkAnimationSpeed;
        float age = state.ageInTicks;
        float yaw = state.yRot;
        float pitch = state.xRot;
        for (ModelPart part : growth) part.visible = state.mossy;
        boolean baby = state.isBaby;
        boolean running = state.fleeing;
        float graze = state.grazing;
        float guard = state.alarmed ? 1 : 0;
        float breath = Mth.sin(age * Mth.PI / 24);
        float twitch = Mth.sin(age * Mth.PI / 12);
        float speed = Math.min(1, amount * 1.65F) * (1 - graze);
        float phase = stride * 0.72F;
        float step = Mth.sin(phase) * speed;
        float swing = Mth.cos(phase) * speed;
        body.y -= (running ? 0.52F : -0.12F) * step * step;
        head.xScale = head.yScale = head.zScale = baby ? 1.15F : 1;
        // 幼鹿头大，俯颈幅度相应减小。低头时抵消寻路视线，口鼻贴近草面。
        float bow = baby ? 90 : 96;
        float look = Mth.clamp(pitch, -18, 20) * (1 - graze);
        neck.xRot += (1.3F * breath * (1 - graze) + bow * graze - 6 * guard + (running ? 14 : 0)) * DEG;
        head.xRot += (look - breath + graze * (59 - bow + 2 * Mth.sin(age * 0.55F) + breath)
                - 8 * guard - (running ? 14 : 0)) * DEG;
        head.yRot += (Mth.clamp(yaw, -34, 34) + 7 * breath) * (1 - graze) * DEG;
        tail.xRot += (4 * breath + 12 * guard + (running ? 28 : 0)) * DEG;
        tail.yRot += 10 * twitch * DEG;
        float ears = twitch * 4 + guard * 13;
        left.pose(1, step, swing, graze, ears, running, baby);
        right.pose(-1, step, swing, graze, ears, running, baby);
    }
}
