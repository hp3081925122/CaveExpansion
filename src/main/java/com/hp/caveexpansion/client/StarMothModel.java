package com.hp.caveexpansion.client;

import java.util.EnumSet;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;

final class StarMothModel extends EntityModel<StarMothModel.State> {
    static final class State extends LivingEntityRenderState {
        int entityId;
        float folded;
        boolean scattering;
    }

    private final ModelPart fluff, left, right, lantern, feelers;

    StarMothModel(ModelPart root) {
        super(root, RenderTypes::entityTranslucent);
        fluff = root.getChild("fluff");
        left = fluff.getChild("left_wing");
        right = fluff.getChild("right_wing");
        lantern = fluff.getChild("lantern");
        feelers = fluff.getChild("face").getChild("feelers");
    }

    static LayerDefinition layer() {
        MeshDefinition mesh = new MeshDefinition();
        var fluff = mesh.getRoot().addOrReplaceChild("fluff", CubeListBuilder.create().texOffs(0, 0)
                .addBox(-3, -3, -3, 6, 6, 6), PartPose.offset(0, 18, 0));
        var face = fluff.addOrReplaceChild("face", CubeListBuilder.create().texOffs(26, 0)
                .addBox(-3.5F, -2.75F, -3.75F, 7, 5, 4), PartPose.offset(0, 0, -3));
        face.addOrReplaceChild("feelers", CubeListBuilder.create().texOffs(26, 11)
                .addBox(-7, -6, 0, 14, 6, 0, EnumSet.of(Direction.NORTH)), PartPose.offset(0, -2, -2.75F));
        fluff.addOrReplaceChild("lantern", CubeListBuilder.create().texOffs(0, 13)
                .addBox(-2, -1.75F, 0, 4, 4, 7), PartPose.offset(0, 0, 2.5F));
        fluff.addOrReplaceChild("forefeet", CubeListBuilder.create().texOffs(42, 12)
                .addBox(-5, 0, 0, 10, 3, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0, 2.5F, -1.75F, -0.31416F, 0, 0));
        fluff.addOrReplaceChild("hindfeet", CubeListBuilder.create().texOffs(42, 12)
                .addBox(-5, 0, 0, 10, 3, 0, EnumSet.of(Direction.NORTH)),
                PartPose.offsetAndRotation(0, 2.5F, 1.6F, -0.54105F, 0, 0));
        // 模型坐标的负竖轴指向背部，薄翼只画一个面，避免半透明反面重复叠色。
        fluff.addOrReplaceChild("left_wing", CubeListBuilder.create().texOffs(0, 27)
                .addBox(0, 0, -7, 14, 0, 19, EnumSet.of(Direction.DOWN)), PartPose.offset(2, -1.6F, -1));
        fluff.addOrReplaceChild("right_wing", CubeListBuilder.create().texOffs(15, 27)
                .addBox(-14, 0, -7, 14, 0, 19, EnumSet.of(Direction.DOWN)), PartPose.offset(-2, -1.6F, -1));
        return LayerDefinition.create(mesh, 64, 64);
    }

    @Override
    public void setupAnim(State state) {
        super.setupAnim(state);
        float age = state.ageInTicks;
        float rest = state.folded;
        float t = age + state.entityId * 0.73F;
        float beat = state.scattering ? Mth.cos(t * 1.0472F) : Mth.sin(t * 0.4488F);
        float pulse = Mth.cos(t * 0.1122F);
        float spread = 0.297F + beat * (state.scattering ? 0.785F : 0.56F);
        left.zRot = -Mth.lerp(rest, spread, 1.021F - 0.044F * pulse);
        right.zRot = -left.zRot;
        fluff.zRot = rest * (float) Math.PI;
        fluff.xRot = (state.scattering ? -0.25F : 0.052F * beat) * (1 - rest);
        fluff.y = 18 + 0.46F * beat * (1 - rest);
        lantern.xRot = Mth.lerp(rest, -0.158F + 0.064F * beat, 0.105F - 0.052F * pulse);
        lantern.xScale = lantern.yScale = 1 - pulse * 0.04F;
        feelers.xRot = state.scattering ? -0.227F : 0.401F + 0.1F * Mth.lerp(rest, beat, pulse);
    }
}
