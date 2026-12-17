package com.hp.caveexpansion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.util.LightCoordsUtil;
import org.hp.hpslib.render.vfx.HpsVfxRenderTypes;

final class CanopyGlowLayer<S extends LivingEntityRenderState, M extends EntityModel<? super S>> extends RenderLayer<S, M> {
    private final RenderType pass;
    private final int color;

    CanopyGlowLayer(RenderLayerParent<S, M> parent, Identifier mask) {
        this(parent, RenderTypes.entityTranslucent(mask), -1);
    }

    private CanopyGlowLayer(RenderLayerParent<S, M> parent, RenderType pass, int color) {
        super(parent);
        this.pass = pass;
        this.color = color;
    }

    static <S extends LivingEntityRenderState, M extends EntityModel<? super S>> CanopyGlowLayer<S, M> lamp(
            RenderLayerParent<S, M> parent, Identifier mask) {
        // 灯芯不随朝向变暗。叠加约六成亮度，保留暖色灯圈和浅色灯芯的差别。
        return new CanopyGlowLayer<>(parent, HpsVfxRenderTypes.legacyEyes(mask), 0xFF999999);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yaw, float pitch) {
        if (state.isInvisible) return;
        collector.order(1).submitModel(
                getParentModel(),
                state,
                pose,
                pass,
                LightCoordsUtil.FULL_BRIGHT,
                LivingEntityRenderer.getOverlayCoords(state, 0.0F),
                color,
                null,
                state.outlineColor,
                null
        );
    }
}
