package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GloamMantleItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioRenderer;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class GloamMantleRenderer implements ICurioRenderer {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(MOD_ID, "textures/entity/gloam_owl.png");
    private final ModelPart[] folded = wings(false);
    private final ModelPart[] spread = wings(true);

    // 分开缓存两套姿势，延迟渲染时不同玩家之间不会互相覆盖。
    private static ModelPart[] wings(boolean open) {
        var body = GloamOwlModel.layer().bakeRoot().getChild("body");
        var wings = new ModelPart[]{body.getChild("wing_l"), body.getChild("wing_r")};
        for (int i = 0; i < wings.length; i++) {
            int sign = i == 0 ? 1 : -1;
            var wing = wings[i];
            wing.x = sign * 2.5F;
            wing.setRotation(open ? 0.1F : 0.16F, open ? 0 : sign * 1.47F, open ? -sign * 1.39F : -sign * 0.1F);
            wing.getChild(i == 0 ? "flight_l" : "flight_r").setRotation(open ? 0.05F : 0.08F, 0, sign * 0.08F);
        }
        return wings;
    }

    @Override
    public <S extends LivingEntityRenderState, M extends EntityModel<? super S>> void render(
            ItemStack stack, SlotContext slot, PoseStack pose, SubmitNodeCollector collector, int light, S state,
            RenderLayerParent<S, M> parent, EntityRendererProvider.Context context, float yaw, float pitch) {
        if (!(slot.entity() instanceof Player player) || player.isInvisible()) return;
        boolean open = !slot.cosmetic() && AmberEffects.spreadingMantle(player) && GloamMantleItem.equipped(player);
        pose.pushPose();
        if (state instanceof net.minecraft.client.renderer.entity.state.HumanoidRenderState human && human.isCrouching) {
            pose.translate(0, 3.2F / 16, 0);
            pose.mulPose(com.mojang.math.Axis.XP.rotationDegrees((float) Math.toDegrees(0.5)));
        }
        pose.translate(0, 0.27, open ? 0.36 : 0.29);
        if (!open) pose.scale(0.95F, 0.8F, 1);
        for (ModelPart wing : open ? spread : folded) {
            collector.submitModelPart(wing, pose, RenderTypes.entityCutout(TEXTURE), light, OverlayTexture.NO_OVERLAY, null);
        }
        pose.popPose();
    }
}
