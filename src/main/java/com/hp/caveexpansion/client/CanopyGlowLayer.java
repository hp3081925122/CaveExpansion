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
    private final RenderType pass;
    private final int color;

    CanopyGlowLayer(RenderLayerParent<T, M> parent, ResourceLocation mask) {
        this(parent, RenderType.entityTranslucent(mask), -1);
    }

    private CanopyGlowLayer(RenderLayerParent<T, M> parent, RenderType pass, int color) {
        super(parent);
        this.pass = pass;
        this.color = color;
    }

    static <T extends LivingEntity, M extends EntityModel<T>> CanopyGlowLayer<T, M> lamp(
            RenderLayerParent<T, M> parent, ResourceLocation mask) {
        // 灯芯不随朝向变暗。叠加约六成亮度，保留暖色灯圈和浅色灯芯的差别。
        return new CanopyGlowLayer<>(parent, RenderType.eyes(mask), 0xFF999999);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T mob, float stride,
                       float amount, float partial, float age, float yaw, float pitch) {
        if (mob.isInvisible()) return;
        float r = ((color >> 16) & 0xFF) / 255.0F;
        float g = ((color >> 8) & 0xFF) / 255.0F;
        float b = (color & 0xFF) / 255.0F;
        float a = ((color >>> 24) & 0xFF) / 255.0F;
        getParentModel().renderToBuffer(pose, buffers.getBuffer(pass),
                LightTexture.FULL_BRIGHT, LivingEntityRenderer.getOverlayCoords(mob, 0), r, g, b, a);
    }
}
