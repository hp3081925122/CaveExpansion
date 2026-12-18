package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.client.VenomSpearClient;
import com.hp.caveexpansion.entity.CaveSpearItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class VenomSpearHandMixin {
    // 手臂只负责指向目标。矛身在手掌处单独转平，避免跟随手腕竖直抬起。
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void caveexpansion$tiltSpear(LivingEntity user, ItemStack stack, ItemDisplayContext display,
                                         HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo ci) {
        if (!(stack.getItem() instanceof CaveSpearItem) || arm != user.getMainArm()) return;
        float partial = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(!user.level().tickRateManager().isEntityFrozen(user));
        if (user.isUsingItem() && user.getUsedItemHand() == InteractionHand.MAIN_HAND) {
            float time = user.getTicksUsingItem() + partial;
            float raised = Mth.clamp(time / CaveSpearItem.RAISE, 0, 1)
                    * Mth.clamp((CaveSpearItem.END - time) / 10, 0, 1);
            pose.translate(0, 0, -0.38F * raised);
            pose.rotateAround(Axis.XN.rotationDegrees(70 * raised), 0, -0.03125F, 0.125F);
            pose.rotateAround(Axis.YP.rotationDegrees((arm == HumanoidArm.RIGHT ? 90 : -90) * raised), 0, 0, 0.125F);
        } else if (user.swingingArm == InteractionHand.MAIN_HAND) {
            float swing = user.getAttackAnim(partial);
            float jab = VenomSpearClient.thrust(swing) - VenomSpearClient.retract(swing);
            pose.rotateAround(Axis.XN.rotationDegrees(70 * jab), 0, -0.125F, 0.125F);
            pose.translate(0, 0.38F * jab, 0);
        }
    }
}
