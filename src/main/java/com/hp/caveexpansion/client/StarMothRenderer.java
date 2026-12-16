package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.StarMoth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class StarMothRenderer extends MobRenderer<StarMoth, StarMothModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/star_moth.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/star_moth_glowmask.png");

    StarMothRenderer(EntityRendererProvider.Context context) {
        super(context, new StarMothModel(context.bakeLayer(ForestRenderers.STAR_MOTH)), 0.12F);
        addLayer(new LanternLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(StarMoth moth) {
        return BODY;
    }

    @Override
    protected int getBlockLightLevel(StarMoth moth, BlockPos pos) {
        return Math.max(8, super.getBlockLightLevel(moth, pos));
    }

    @Override
    protected void scale(StarMoth moth, PoseStack stack, float partialTick) {
        stack.scale(0.5F, 0.5F, 0.5F);
    }

    private static final class LanternLayer extends RenderLayer<StarMoth, StarMothModel> {
        private LanternLayer(StarMothRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, StarMoth moth, float stride,
                           float amount, float partialTick, float age, float yaw, float pitch) {
            if (moth.isInvisible()) return;
            float phase = (age + moth.getId() * 0.73F) * 0.1122F;
            int opacity = moth.scattering() ? 255 : 181 - (int) (70 * Mth.cos(phase));
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(GLOW)),
                    LightTexture.FULL_BRIGHT, getOverlayCoords(moth, 0), FastColor.ARGB32.color(opacity, 255, 255, 255));
        }
    }
}
