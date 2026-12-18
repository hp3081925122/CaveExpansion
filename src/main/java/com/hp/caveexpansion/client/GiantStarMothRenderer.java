package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GiantStarMoth;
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

final class GiantStarMothRenderer extends MobRenderer<GiantStarMoth, GiantStarMothModel> {
    private static final ResourceLocation BODY = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/giant_star_moth.png");
    private static final ResourceLocation GLOW = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/giant_star_moth_glowmask.png");

    GiantStarMothRenderer(EntityRendererProvider.Context context) {
        super(context, new GiantStarMothModel(context.bakeLayer(ForestRenderers.GIANT_STAR_MOTH)), 0.7F);
        addLayer(new LanternLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(GiantStarMoth moth) {
        return BODY;
    }

    @Override
    protected int getBlockLightLevel(GiantStarMoth moth, BlockPos pos) {
        return Math.max(8, super.getBlockLightLevel(moth, pos));
    }

    private static final class LanternLayer extends RenderLayer<GiantStarMoth, GiantStarMothModel> {
        private LanternLayer(GiantStarMothRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, GiantStarMoth moth, float stride,
                           float amount, float partialTick, float age, float yaw, float pitch) {
            if (moth.isInvisible()) return;
            float phase = (age + moth.getId() * 0.73F) * Mth.PI / 30;
            int baseOpacity = 75 + (int) (moth.staminaFraction() * (140 + 36 * Mth.sin(phase)));
            int opacity = Mth.clamp(Math.round(Mth.lerp(moth.glowBoost(partialTick), baseOpacity, 252.0F)), 0, 255);
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(GLOW)),
                    LightTexture.FULL_BRIGHT, getOverlayCoords(moth, 0), FastColor.ARGB32.color(opacity, 255, 255, 255));
        }
    }
}
