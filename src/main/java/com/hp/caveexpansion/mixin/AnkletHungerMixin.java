package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.UnceasingAnkletItem;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
abstract class AnkletHungerMixin {
    // 仅放宽疾跑的饥饿门槛，不改变实际饱食度和消耗。
    @Inject(method = "hasEnoughFoodToStartSprinting", at = @At("RETURN"), cancellable = true)
    private void caveexpansion$ankletFood(CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValue() && UnceasingAnkletItem.equipped((LocalPlayer)(Object)this)) {
            result.setReturnValue(true);
        }
    }
}
