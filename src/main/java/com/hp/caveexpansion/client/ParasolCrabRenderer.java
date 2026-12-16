package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ParasolCrab;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class ParasolCrabRenderer extends MobRenderer<ParasolCrab, ParasolCrabModel> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/parasol_crab.png");
    private static final ResourceLocation GILLS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/parasol_crab_glowmask.png");

    ParasolCrabRenderer(EntityRendererProvider.Context context) {
        super(context, new ParasolCrabModel(context.bakeLayer(ForestRenderers.PARASOL_CRAB)), 0.44F);
        addLayer(new GillLayer(this));
    }

    @Override
    public ResourceLocation getTextureLocation(ParasolCrab crab) {
        return TEXTURE;
    }

    @Override
    protected void scale(ParasolCrab crab, PoseStack pose, float partial) {
        pose.scale(0.81F, 0.81F, 0.81F);
    }

    private static final class GillLayer extends RenderLayer<ParasolCrab, ParasolCrabModel> {
        private GillLayer(ParasolCrabRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, ParasolCrab crab, float stride,
                           float amount, float partialTick, float age, float yaw, float pitch) {
            if (crab.isInvisible()) return;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(GILLS)),
                    LightTexture.FULL_BRIGHT, getOverlayCoords(crab, 0));
        }
    }
}
