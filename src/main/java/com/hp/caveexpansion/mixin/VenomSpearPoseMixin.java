package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.client.WeaponPoseState;
import com.hp.caveexpansion.entity.RotwoodMandibleItem;
import com.hp.caveexpansion.entity.CaveSpearItem;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.util.Ease;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.HumanoidArm;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
abstract class VenomSpearPoseMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/HumanoidRenderState;)V", at = @At("TAIL"))
    private void caveexpansion$aimSpear(HumanoidRenderState state, CallbackInfo ci) {
        var data = state.getRenderData(WeaponPoseState.KEY);
        if (data == null) return;
        var model = (HumanoidModel<?>) (Object) this;
        boolean right = state.mainArm == HumanoidArm.RIGHT;
        var arm = right ? model.rightArm : model.leftArm;
        var off = right ? model.leftArm : model.rightArm;
        if (data.mandibleCharging()) {
            int side = right ? 1 : -1;
            float time = data.mandibleUseTime();
            float u = Mth.clamp(time / RotwoodMandibleItem.WINDUP, 0, 1);
            float charge = u * u * (3 - 2 * u);
            float tremor = time >= RotwoodMandibleItem.WINDUP
                    ? Mth.sin((time - RotwoodMandibleItem.WINDUP) * 0.9F) * 0.035F : 0;
            // 第三人称平滑将重斧高举过肩蓄势，替代原版投矛倒翻动作。
            float targetX = Mth.clamp(model.head.xRot * 0.45F - 2.05F + tremor, -2.55F, -1.35F);
            arm.xRot = Mth.lerp(charge, arm.xRot, targetX);
            arm.yRot = Mth.lerp(charge, arm.yRot, -side * 0.18F + model.head.yRot * 0.35F);
            arm.zRot = Mth.lerp(charge, arm.zRot, side * 0.14F);
            if (data.offhandEmpty()) {
                off.xRot = Mth.lerp(charge, off.xRot, -0.92F);
                off.yRot = Mth.lerp(charge, off.yRot, side * 0.32F);
            }
            return;
        }
        if (!data.holdingSpear()) return;
        float use = data.spearUseTime();
        float jab = data.spearUsing() ? 0 : data.spearJab();
        float prepare = Ease.inOutSine(Mth.clamp(jab / 0.05F, 0, 1));
        float attack = Ease.inQuad(Mth.clamp((jab - 0.05F) / 0.15F, 0, 1));
        float retract = Ease.inOutExpo(Mth.clamp((jab - 0.4F) / 0.6F, 0, 1));
        float raised = Mth.clamp(use / CaveSpearItem.RAISE, 0, 1)
                * Mth.clamp((CaveSpearItem.END - use) / 10, 0, 1);
        arm.xRot = Mth.clamp(model.head.xRot - 0.77F - 0.52F * raised, -2.65F, 0.5F)
                + (90 * prepare - 120 * attack + 30 * retract) * (Mth.PI / 180);
        arm.yRot = Mth.clamp(model.head.yRot, -1, 1) + (right ? -0.1F : 0.1F);
        arm.zRot = 0;
    }
}
