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

import static net.minecraft.util.Mth.DEG_TO_RAD;

final class TuftailModel extends EntityModel<TuftailModel.State> {
    static final class State extends LivingEntityRenderState implements ForagedItemLayer.Holder {
        int entityId;
        float hide;
        float sifting;
        boolean fleeing;
        boolean chewing;
        boolean carrying;
        final ItemStackRenderState foragedItem = new ItemStackRenderState();

        @Override
        public ItemStackRenderState foragedItem() {
            return foragedItem;
        }
    }

    private final ModelPart chest, head, snack, leftEar, rightEar;
    private final ModelPart leftFore, rightFore, leftHind, rightHind, base, plume, tip;

    TuftailModel(ModelPart root) {
        super(root);
        chest = root.getChild("chest");
        head = chest.getChild("head");
        snack = head.getChild("snack");
        leftEar = head.getChild("left_ear");
        rightEar = head.getChild("right_ear");
        leftFore = chest.getChild("left_fore");
        rightFore = chest.getChild("right_fore");
        leftHind = chest.getChild("left_hind");
        rightHind = chest.getChild("right_hind");
        base = chest.getChild("tail_base");
        plume = base.getChild("plume");
        tip = plume.getChild("tail_tip");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var flat = EnumSet.of(Direction.NORTH);
        var chest = mesh.getRoot().addOrReplaceChild("chest", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-4, -3.5F, -5, 8, 7, 11), PartPose.offset(0, 17.5F, 0));
        var head = chest.addOrReplaceChild("head", CubeListBuilder.create()
                .texOffs(0, 19).addBox(-5, -5, -6, 10, 8, 7)
                .texOffs(40, 0).addBox(-2, -0.25F, -7.75F, 4, 3, 2)
                .texOffs(39, 14).addBox(-8, -2, -3.6F, 16, 4, 0, flat), PartPose.offset(0, -0.6875F, -4));
        head.addOrReplaceChild("snack", CubeListBuilder.create().texOffs(16, 54)
                .addBox(-1.5F, -0.1F, -1.75F, 3, 3, 3)
                .texOffs(54, 9).addBox(-2.5F, -0.8F, -1.05F, 5, 2, 0, flat),
                PartPose.offsetAndRotation(0, 2, -7.25F, -8 * DEG_TO_RAD, -16 * DEG_TO_RAD, -9 * DEG_TO_RAD));
        for (int side : new int[]{-1, 1}) {
            String name = side > 0 ? "left_" : "right_";
            head.addOrReplaceChild(name + "ear", CubeListBuilder.create().texOffs(side > 0 ? 46 : 39, 6)
                    .addBox(side > 0 ? -2.5F : -3.5F, -6.5F, 0, 6, 7, 0, flat),
                    PartPose.offsetAndRotation(3 * side, -3.75F, -2, -9 * DEG_TO_RAD,
                            -side * 10 * DEG_TO_RAD, side * 17 * DEG_TO_RAD));
            chest.addOrReplaceChild(name + "fore", CubeListBuilder.create().texOffs(53, 0)
                    .addBox(-1, -0.4F, -1.5F, 2, 4, 3), PartPose.offset(2.5F * side, 2.9F, -3.1F));
            chest.addOrReplaceChild(name + "hind", CubeListBuilder.create().texOffs(0, 48)
                    .addBox(-1.5F, -0.8F, -2, 3, 5, 4), PartPose.offset(2.75F * side, 2.3F, 3.5F));
        }
        var base = chest.addOrReplaceChild("tail_base", CubeListBuilder.create().texOffs(0, 35)
                .addBox(-2.5F, -2.5F, -0.5F, 5, 5, 6), PartPose.offset(0, 0.5F, 5));
        var plume = base.addOrReplaceChild("plume", CubeListBuilder.create().texOffs(23, 35)
                .addBox(-4.5F, -4, -1, 9, 8, 9), PartPose.offset(0, 0, 5));
        plume.addOrReplaceChild("tail_tip", CubeListBuilder.create().texOffs(36, 19)
                .addBox(-3.5F, -3.5F, -1, 7, 7, 6), PartPose.offset(0, 0, 7));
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
        float time = age + state.entityId * 1.63F;
        float hide = state.hide;
        float dig = state.sifting;
        float step = stride * 0.92F;
        float run = state.fleeing ? 1 : 0;
        float walk = Mth.cos(step) * Math.min(1, amount * 1.7F) * (0.75F + run * 0.27F);
        float scratch = Mth.sin(time * 0.3927F);
        float munch = state.chewing ? 0.5F + 0.5F * Mth.sin(time * 1.2566F) : 0;
        float idle = Mth.sin(time * 0.0982F);
        chest.y = 17.5F - 0.12F * idle + 1.53F * hide - Math.abs(walk) * 0.28F;
        float relaxed = 1 - Math.max(hide, dig);
        float look = state.carrying ? Mth.clamp(pitch, -16, 8) - 7 : Mth.clamp(pitch, -25, 24);
        head.xRot = (look * DEG_TO_RAD - munch * 0.16F) * relaxed
                + (0.60F - 0.066F * Mth.cos(time * 0.7854F)) * dig + 0.16F * hide;
        head.yRot = Mth.clamp(yaw, -55, 55) * DEG_TO_RAD * (1 - hide) + scratch * 0.1F * dig;
        head.zRot = 0.045F * idle + 0.09F * munch + 0.04F * scratch * dig;
        float fold = (9 + 25 * dig + 54 * hide + 12 * run) * DEG_TO_RAD;
        leftEar.xRot = -fold - 0.24F * Math.max(0, Mth.sin(time * 0.25F) - 0.75F) * 4;
        rightEar.xRot = -fold - 0.22F * Math.max(0, Mth.sin(time * 0.29F + 2) - 0.75F) * 4;
        leftEar.zRot = (17 + 13 * dig + 19 * hide) * DEG_TO_RAD;
        rightEar.zRot = -leftEar.zRot;
        snack.visible = state.carrying;
        snack.xScale = snack.yScale = snack.zScale = 1 - 0.16F * munch;
        snack.y = 2 - 0.55F * munch - 0.4F * hide;
        leftFore.xRot = Mth.lerp(hide, Mth.lerp(dig, walk, -0.27F + 0.59F * scratch), -1.1345F);
        rightFore.xRot = Mth.lerp(hide, Mth.lerp(dig, -walk, -0.27F - 0.59F * scratch), -1.1345F);
        leftHind.xRot = Mth.lerp(hide, -walk, 1.1F);
        rightHind.xRot = Mth.lerp(hide, walk, 1.1F);
        leftFore.y = rightFore.y = 2.9F - 1.1F * hide;
        leftHind.y = rightHind.y = 2.3F - 1.21F * hide;
        // 尾根跟随步伐，尾尖稍后追上。钻进树洞时将尾巴卷在背上。
        base.xRot = (30 - run * 23 - amount * 10 + 3 * idle + 23 * hide + 5 * dig) * DEG_TO_RAD;
        base.yRot = 0.17F * idle + 0.13F * walk;
        base.zRot = 0.244F * hide;
        plume.xRot = (64 + 12 * hide - 6 * dig - run * 18 + 5 * Mth.sin(time * 0.0982F - 0.7F)
                + 7 * Mth.sin(step - 0.6F) * amount) * DEG_TO_RAD;
        tip.xRot = (48 + hide * 7 + 6 * Mth.sin(time * 0.0982F - 1.45F)
                + 11 * Mth.sin(step - 1.2F) * amount) * DEG_TO_RAD;
    }
}
