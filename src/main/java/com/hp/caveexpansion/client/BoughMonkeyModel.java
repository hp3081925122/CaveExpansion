package com.hp.caveexpansion.client;

import java.util.EnumSet;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class BoughMonkeyModel extends EntityModel<BoughMonkeyModel.State> {
    static final class State extends LivingEntityRenderState implements ForagedItemLayer.Holder {
        float hanging;
        float leaping;
        float nibbling;
        boolean mainHandEmpty = true;
        final ItemStackRenderState foragedItem = new ItemStackRenderState();

        @Override
        public ItemStackRenderState foragedItem() {
            return foragedItem;
        }
    }

    private static final float DEG = Mth.DEG_TO_RAD;
    private final ModelPart body, head, bib, snack, tail, rise, curl, hook, tip;
    private final Side left, right;

    private record Side(ModelPart fan, ModelPart arm, ModelPart forearm, ModelPart hand,
                        ModelPart thigh, ModelPart shin, ModelPart foot) {
        static Side read(ModelPart body, ModelPart head, String suffix) {
            var arm = body.getChild("arm_" + suffix);
            var forearm = arm.getChild("forearm_" + suffix);
            var thigh = body.getChild("thigh_" + suffix);
            var shin = thigh.getChild("shin_" + suffix);
            return new Side(head.getChild("fan_" + suffix), arm, forearm, forearm.getChild("hand_" + suffix),
                    thigh, shin, shin.getChild("foot_" + suffix));
        }

        void pose(int sign, float step, float hang, float jump, float food, float chew, float breath, float sway) {
            float stride = sign * step;
            float reach = hang * (1 - food);
            fan.zRot += sign * (2 * breath + 6 * jump) * DEG;
            arm.xRot += (stride * 13 - jump * 47 - food * 17 - reach * (85 + 6 * breath)) * DEG;
            arm.zRot += sign * (9 * food - 9 * jump) * DEG;
            arm.yRot -= sign * reach * 28 * DEG;
            forearm.xRot -= (19 * Math.max(0, stride) + jump * 6 + food * 61 + 3 * chew + reach * (19 + 5 * sway)) * DEG;
            hand.xRot += (-stride * 16 - jump * 24 + food * 27 - reach * 25) * DEG;
            thigh.xRot += (-stride * 12 + jump * 82) * DEG;
            shin.xRot += (-jump * 79 + 15 * Math.max(0, -stride)) * DEG;
            foot.xRot += (stride * 16 + jump * 50) * DEG;
        }
    }

    BoughMonkeyModel(ModelPart base) {
        super(base);
        body = base.getChild("body");
        head = body.getChild("head");
        bib = body.getChild("bib");
        snack = body.getChild("snack");
        tail = body.getChild("tail");
        rise = tail.getChild("rise");
        curl = rise.getChild("curl");
        hook = curl.getChild("hook");
        tip = hook.getChild("tip");
        left = Side.read(body, head, "l");
        right = Side.read(body, head, "r");
    }

    static LayerDefinition layer() {
        var mesh = new MeshDefinition();
        var base = mesh.getRoot();
        var paper = EnumSet.of(Direction.NORTH);
        var body = base.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3, -3, -5, 6, 6, 11),
                PartPose.offsetAndRotation(0, 14.55F, 0, -27 * DEG, 0, 0));
        var head = body.addOrReplaceChild("head", CubeListBuilder.create().texOffs(34, 0)
                .addBox(-4, -4, -4.4F, 8, 7, 7),
                PartPose.offsetAndRotation(0, -2.85F, -5.8F, 27 * DEG, 0, 0));
        head.addOrReplaceChild("snout", CubeListBuilder.create().texOffs(0, 18)
                .addBox(-2, -1, -1.9F, 4, 2, 2),
                PartPose.offset(0, 1.56F, -4.24F));
        body.addOrReplaceChild("bib", CubeListBuilder.create().texOffs(12, 18)
                .addBox(-3, 0, 0, 6, 6, 0, paper),
                PartPose.offsetAndRotation(0, -1.85F, -5.67F, -2 * DEG, 0, 0));
        body.addOrReplaceChild("snack", CubeListBuilder.create().texOffs(18, 18)
                .addBox(-1.5F, -1.5F, -1.5F, 3, 3, 3),
                PartPose.offset(0, 0, 0));
        for (int s : new int[]{1, -1}) {
            boolean left = s > 0;
            String side = left ? "l" : "r";
            head.addOrReplaceChild("ear_" + side, CubeListBuilder.create().texOffs(30, 18)
                    .addBox(left ? -0.2F : -2.8F, -2, -0.98F, 3, 4, 2),
                    PartPose.offsetAndRotation(3.8F * s, -0.45F, -0.6F, 0, -13 * s * DEG, -7 * s * DEG));
            head.addOrReplaceChild("fan_" + side, CubeListBuilder.create().texOffs(left ? 40 : 46, 18)
                    .addBox(left ? -0.5F : -4.5F, -4, 0, 5, 8, 0, paper),
                    PartPose.offsetAndRotation(3.79F * s, -0.42F, -2.19F, 0, -28 * s * DEG, -10 * s * DEG));
            head.addOrReplaceChild("ruff_" + side, CubeListBuilder.create().texOffs(left ? 52 : 58, 18)
                    .addBox(left ? -0.3F : -4.7F, -1, 0, 5, 4, 0, paper),
                    PartPose.offsetAndRotation(3.2F * s, 1.2F, -3.36F, 0, -42 * s * DEG, 6 * s * DEG));
            var arm = body.addOrReplaceChild("arm_" + side, CubeListBuilder.create().texOffs(0, 27)
                    .addBox(-1.5F, -0.8F, -1.5F, 3, 6, 3),
                    PartPose.offsetAndRotation(2.97F * s, 0.12F, -3.96F, 21 * DEG, 0, -3 * s * DEG));
            var forearm = arm.addOrReplaceChild("forearm_" + side, CubeListBuilder.create().texOffs(12, 27)
                    .addBox(-1.42F, -0.6F, -1.49F, 3, 6, 3),
                    PartPose.offsetAndRotation(0, 5.05F, 0, -22 * DEG, 0, 7 * s * DEG));
            forearm.addOrReplaceChild("hand_" + side, CubeListBuilder.create().texOffs(24, 27)
                    .addBox(-1.5F, -0.32F, -1.85F, 3, 2, 3),
                    PartPose.offsetAndRotation(0, 5.15F, 0, 28 * DEG, 0, -4 * s * DEG));
            var thigh = body.addOrReplaceChild("thigh_" + side, CubeListBuilder.create().texOffs(36, 27)
                    .addBox(-1.9F, -1.35F, -2, 4, 7, 4),
                    PartPose.offsetAndRotation(2.32F * s, -0.52F, 4.72F, -16 * DEG, 0, -6 * s * DEG));
            var shin = thigh.addOrReplaceChild("shin_" + side, CubeListBuilder.create().texOffs(52, 27)
                    .addBox(-1.5F, -1, -1.5F, 3, 5, 3),
                    PartPose.offsetAndRotation(0, 5.05F, 0, 89 * DEG, 0, 5 * s * DEG));
            shin.addOrReplaceChild("foot_" + side, CubeListBuilder.create().texOffs(0, 39)
                    .addBox(-1.5F, -0.63F, -3, 3, 2, 4),
                    PartPose.offsetAndRotation(0, 4, 0, -46 * DEG, 0, 1 * s * DEG));
        }
        var tail = body.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(14, 39)
                .addBox(-1, -1, -0.5F, 2, 2, 5),
                PartPose.offsetAndRotation(0, -1.5F, 5.45F, 43 * DEG, 17 * DEG, 21 * DEG));
        var rise = tail.addOrReplaceChild("rise", CubeListBuilder.create().texOffs(28, 39)
                .addBox(-1, -1, -0.35F, 2, 2, 6),
                PartPose.offsetAndRotation(0, 0, 4.26F, 49 * DEG, 3 * DEG, 0));
        var curl = rise.addOrReplaceChild("curl", CubeListBuilder.create().texOffs(44, 39)
                .addBox(-1, -1, -0.5F, 2, 2, 6),
                PartPose.offsetAndRotation(0, 0, 5.26F, 55 * DEG, -3 * DEG, 0));
        var hook = curl.addOrReplaceChild("hook", CubeListBuilder.create().texOffs(0, 48)
                .addBox(-1, -1, -0.4F, 2, 2, 5),
                PartPose.offsetAndRotation(0, 0, 5.37F, -62 * DEG, 2 * DEG, 0));
        hook.addOrReplaceChild("tip", CubeListBuilder.create().texOffs(14, 48)
                .addBox(-1, -1, -0.27F, 2, 2, 5),
                PartPose.offsetAndRotation(0, 0, 4.75F, -74 * DEG, -4 * DEG, 0));
        return LayerDefinition.create(mesh, 64, 64);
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
        float jump = state.leaping;
        float food = state.nibbling;
        float breath = Mth.sin(age * Mth.PI / 24);
        float sway = Mth.sin(age * Mth.PI / 12);
        float chew = Mth.sin(age * 0.56F) * food;
        float step = Mth.sin(stride * 0.85F) * Math.min(1, amount * 1.7F) * (1 - jump) * (1 - hang) * (1 - food);
        float lift = Math.abs(step);
        // 绕躯干翻转，倒挂时脚底对齐实体上沿。
        body.zRot = Mth.PI * hang;
        body.y += 0.15F * hang - 0.4F * lift;
        head.xRot += (2 * breath + food * 12 + 3 * chew - 6 * jump + Mth.clamp(pitch, -18, 18) * (1 - food)) * DEG;
        head.yRot += (breath * 8 + Mth.clamp(yaw, -24, 24) * (1 - 2 * hang)) * (1 - food) * DEG;
        head.zRot += (4 * sway * (1 - food) + hang * 3 * breath) * DEG;
        bib.xRot += 2 * breath * DEG;
        left.pose(1, step, hang, jump, food, chew, breath, sway);
        right.pose(-1, step, hang, jump, food, chew, breath, sway);
        tail.xRot += (3 * breath - 23 * jump + 6 * lift) * DEG;
        tail.yRot += (5 * breath - 42 * hang) * DEG;
        tail.zRot += (6 * sway - 36 * hang) * DEG;
        rise.xRot += (5 * sway - 23 * jump) * DEG;
        curl.xRot += (6 * breath - 24 * jump) * DEG;
        hook.xRot += (8 * sway + 12 * jump) * DEG;
        tip.xRot += (10 * breath + 30 * jump) * DEG;
        snack.visible = food > 0 && state.mainHandEmpty;
        snack.xScale = snack.yScale = snack.zScale = food;
        snack.y = (5.1F - 0.4F * chew) * food;
        snack.z = -9.5F * food;
    }
}
