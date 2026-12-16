package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.MosskinWarrior;
import com.hp.caveexpansion.entity.WarriorSpear;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class MosskinWarriorRenderer extends MobRenderer<MosskinWarrior, MosskinWarriorModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_warrior.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/mosskin_warrior_glowmask.png");

    MosskinWarriorRenderer(EntityRendererProvider.Context context) {
        super(context, new MosskinWarriorModel(context.bakeLayer(ForestRenderers.WARRIOR)), 0.43F);
        addLayer(CanopyGlowLayer.lamp(this, GLOW));
    }

    @Override public ResourceLocation getTextureLocation(MosskinWarrior mob) { return BODY; }

    static final class Flying extends EntityRenderer<WarriorSpear> {
        private final ModelPart spear;

        Flying(EntityRendererProvider.Context context) {
            super(context);
            spear = context.bakeLayer(ForestRenderers.WARRIOR).getChild("body").getChild("right_arm").getChild("spear");
            spear.x = spear.y = spear.z = spear.xRot = spear.yRot = spear.zRot = 0;
        }

        @Override public ResourceLocation getTextureLocation(WarriorSpear entity) { return BODY; }

        @Override
        public void render(WarriorSpear entity, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(Mth.rotLerp(partial, entity.yRotO, entity.getYRot())));
            pose.mulPose(Axis.XP.rotationDegrees(-90 - Mth.lerp(partial, entity.xRotO, entity.getXRot())));
            pose.translate(0, 1.38, 0);
            spear.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(BODY)), light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
            super.render(entity, yaw, partial, pose, buffers, light);
        }
    }
}
