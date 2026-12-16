package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.Tuftail;
import com.hp.caveexpansion.entity.Mosskin;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;

final class ForagedItemLayer<T extends LivingEntity, M extends EntityModel<T>> extends RenderLayer<T, M> {
    private final ModelPart[] chain;
    private final ItemInHandRenderer renderer;

    ForagedItemLayer(RenderLayerParent<T, M> parent, EntityRendererProvider.Context context, ModelPart body, String... path) {
        super(parent);
        renderer = context.getItemInHandRenderer();
        chain = new ModelPart[path.length + 1];
        chain[0] = body;
        for (int i = 0; i < path.length; i++) chain[i + 1] = chain[i].getChild(path[i]);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffer, int light, T mob, float stride,
                       float amount, float partial, float age, float yaw, float pitch) {
        var item = mob instanceof Mosskin keeper ? keeper.workItem() : mob.getMainHandItem();
        if (mob.isInvisible() || item.isEmpty() || mob instanceof Tuftail pet && !pet.hasParcel()) return;
        if (chain[chain.length - 1].xScale <= 0) return;
        pose.pushPose();
        for (var part : chain) part.translateAndRotate(pose);
        if (mob instanceof Tuftail) pose.translate(0, 0.08, -0.06);
        if (mob instanceof Mosskin) pose.translate(0, 0.46, -0.1);
        float size = mob instanceof Mosskin ? 0.86F : 0.58F;
        pose.scale(size, -size, -size);
        renderer.renderItem(mob, item, ItemDisplayContext.GROUND, false, pose, buffer, light);
        pose.popPose();
    }
}
