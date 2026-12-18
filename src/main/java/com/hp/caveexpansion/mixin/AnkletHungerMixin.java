package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.UnceasingAnkletItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class AnkletHungerMixin {
    // 仅放宽疾跑的饥饿门槛，不改变实际饱食度和消耗。
    @ModifyExpressionValue(method = "isSprintingPossible", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;hasEnoughFoodToDoExhaustiveManoeuvres()Z"))
    private boolean caveexpansion$ankletFood(boolean enough) {
        return enough || UnceasingAnkletItem.equipped((LocalPlayer)(Object)this);
    }
}
