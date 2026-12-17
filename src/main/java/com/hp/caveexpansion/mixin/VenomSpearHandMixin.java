package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.client.WeaponPoseState;
import com.hp.caveexpansion.entity.VenomSpearItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.client.renderer.entity.state.ArmedEntityRenderState;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemInHandLayer.class)
abstract class VenomSpearHandMixin {
    // 手臂只负责指向目标。矛身在手掌处单独转平，避免跟随手腕竖直抬起。
    @Inject(method = "submitArmWithItem", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState;submit(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;III)V"))
    private void caveexpansion$tiltSpear(ArmedEntityRenderState state, ItemStackRenderState item, ItemStack stack,
                                         HumanoidArm arm, PoseStack pose, SubmitNodeCollector collector, int light,
                                         CallbackInfo ci) {
        if (!(stack.getItem() instanceof VenomSpearItem) || arm != state.mainArm) return;
        var data = state.getRenderData(WeaponPoseState.KEY);
        if (data == null) return;
        if (data.spearUsing()) {
            float time = data.spearUseTime();
            float raised = Mth.clamp(time / VenomSpearItem.RAISE, 0, 1)
                    * Mth.clamp((VenomSpearItem.END - time) / 10, 0, 1);
            pose.translate(0, 0, -0.38F * raised);
            pose.rotateAround(Axis.XN.rotationDegrees(70 * raised), 0, -0.03125F, 0.125F);
            pose.rotateAround(Axis.YP.rotationDegrees((arm == HumanoidArm.RIGHT ? 90 : -90) * raised), 0, 0, 0.125F);
        } else if (data.spearJab() != 0.0F) {
            float jab = data.spearJab();
            pose.rotateAround(Axis.XN.rotationDegrees(70 * jab), 0, -0.125F, 0.125F);
            pose.translate(0, 0.38F * jab, 0);
        }
    }
}
