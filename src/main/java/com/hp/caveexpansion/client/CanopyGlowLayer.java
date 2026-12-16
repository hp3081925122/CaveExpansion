package com.hp.caveexpansion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;

final class CanopyGlowLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private final ResourceLocation mask;

    CanopyGlowLayer(RenderLayerParent<T, M> parent, ResourceLocation mask) {
        super(parent);
        this.mask = mask;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float stride,
                       float amount, float partial, float age, float yaw, float pitch) {
        if (mob.isInvisible()) return;
        getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(mask)),
                LightTexture.FULL_BRIGHT, LivingEntityRenderer.getOverlayCoords(mob, 0));
    }
}
