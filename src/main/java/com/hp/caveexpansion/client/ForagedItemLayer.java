package com.hp.caveexpansion.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;

final class ForagedItemLayer<S extends LivingEntityRenderState & ForagedItemLayer.Holder, M extends EntityModel<? super S>>
        extends RenderLayer<S, M> {
    interface Holder {
        ItemStackRenderState foragedItem();
    }

    private final ModelPart[] chain;
    private final float offsetY;
    private final float offsetZ;
    private final float size;

    ForagedItemLayer(RenderLayerParent<S, M> parent, ModelPart body, float offsetY, float offsetZ, float size, String... path) {
        super(parent);
        this.offsetY = offsetY;
        this.offsetZ = offsetZ;
        this.size = size;
        chain = new ModelPart[path.length + 1];
        chain[0] = body;
        for (int i = 0; i < path.length; i++) chain[i + 1] = chain[i].getChild(path[i]);
    }

    @Override
    public void submit(PoseStack pose, SubmitNodeCollector collector, int light, S state, float yaw, float pitch) {
        ItemStackRenderState item = state.foragedItem();
        if (state.isInvisible || item.isEmpty()) return;
        if (chain[chain.length - 1].xScale <= 0) return;
        pose.pushPose();
        for (var part : chain) part.translateAndRotate(pose);
        if (offsetY != 0 || offsetZ != 0) pose.translate(0, offsetY, offsetZ);
        pose.scale(size, -size, -size);
        item.submit(pose, collector, light, OverlayTexture.NO_OVERLAY, state.outlineColor);
        pose.popPose();
    }
}
