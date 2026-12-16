package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LanternLoach;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class LanternLoachRenderer extends MobRenderer<LanternLoach, LanternLoachModel> {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_loach.png");
    private static final ResourceLocation LURES = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/lantern_loach_glowmask.png");

    LanternLoachRenderer(EntityRendererProvider.Context context) {
        super(context, new LanternLoachModel(context.bakeLayer(ForestRenderers.LANTERN_LOACH)), 0.2F);
        addLayer(new LureLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(LanternLoach fish) {
        return SKIN;
    }

    @Override
    protected void scale(LanternLoach fish, PoseStack pose, float partialTick) {
        pose.scale(0.56F, 0.56F, 0.56F);
    }

    @Override
    protected void setupRotations(LanternLoach fish, PoseStack pose, float age, float yaw, float partialTick, float scale) {
        super.setupRotations(fish, pose, age, yaw, partialTick, scale);
        if (!fish.isInWater()) {
            pose.translate(0.16F, 0.15F, 0);
            pose.mulPose(Axis.ZP.rotationDegrees(90));
        }
    }

    private static final class LureLayer extends RenderLayer<LanternLoach, LanternLoachModel> {
        private LureLayer(LanternLoachRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, LanternLoach fish, float stride,
                           float amount, float partialTick, float age, float yaw, float pitch) {
            if (fish.isInvisible()) return;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(LURES)),
                    LightTexture.FULL_BRIGHT, getOverlayCoords(fish, 0));
        }
    }
}
