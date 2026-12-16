package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.RotwoodMandibleItem;
import com.hp.caveexpansion.entity.VenomSpearItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
abstract class VenomSpearPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void caveexpansion$aimSpear(LivingEntity user, float stride, float amount, float age, float yaw,
                                        float pitch, CallbackInfo ci) {
        if (user.isUsingItem() && user.getUsedItemHand() == InteractionHand.MAIN_HAND
                && user.getUseItem().getItem() instanceof RotwoodMandibleItem) {
            var model = (HumanoidModel<?>)(Object)this;
            boolean right = user.getMainArm() == HumanoidArm.RIGHT;
            var arm = right ? model.rightArm : model.leftArm;
            var off = right ? model.leftArm : model.rightArm;
            int side = right ? 1 : -1;
            float time = user.getTicksUsingItem() + (age - user.tickCount);
            float u = Mth.clamp(time / RotwoodMandibleItem.WINDUP, 0, 1);
            float charge = u * u * (3 - 2 * u);
            float tremor = time >= RotwoodMandibleItem.WINDUP
                    ? Mth.sin((time - RotwoodMandibleItem.WINDUP) * 0.9F) * 0.035F : 0;
            // 第三人称平滑将重斧高举过肩蓄势，替代原版投矛倒翻动作。
            float targetX = Mth.clamp(model.head.xRot * 0.45F - 2.05F + tremor, -2.55F, -1.35F);
            arm.xRot = Mth.lerp(charge, arm.xRot, targetX);
            arm.yRot = Mth.lerp(charge, arm.yRot, -side * 0.18F + model.head.yRot * 0.35F);
            arm.zRot = Mth.lerp(charge, arm.zRot, side * 0.14F);
            if (user.getOffhandItem().isEmpty()) {
                off.xRot = Mth.lerp(charge, off.xRot, -0.92F);
                off.yRot = Mth.lerp(charge, off.yRot, side * 0.32F);
            }
            return;
        }
        if (!(user.getMainHandItem().getItem() instanceof VenomSpearItem)) return;
        var model = (HumanoidModel<?>)(Object)this;
        boolean right = user.getMainArm() == HumanoidArm.RIGHT;
        var arm = right ? model.rightArm : model.leftArm;
        float partial = age - user.tickCount;
        float use = user.isUsingItem() && user.getUsedItemHand() == InteractionHand.MAIN_HAND
                ? user.getTicksUsingItem() + partial : 0;
        float jab = user.swingingArm == InteractionHand.MAIN_HAND ? Mth.sin(user.getAttackAnim(partial) * Mth.PI) : 0;
        float raised = Mth.clamp(use / VenomSpearItem.RAISE, 0, 1)
                * Mth.clamp((VenomSpearItem.END - use) / 10, 0, 1);
        arm.xRot = Mth.clamp(model.head.xRot - 0.77F - 0.52F * Math.max(jab, raised), -2.65F, 0.5F);
        arm.yRot = Mth.clamp(model.head.yRot, -1, 1) + (right ? -0.1F : 0.1F);
        arm.zRot = 0;
    }
}
