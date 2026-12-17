package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.AetherweaveKnotItem;
import com.hp.caveexpansion.entity.VenomSpearItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class VenomSpearSprintMixin {
    // 只跳过使用物品导致的减速和疾跑限制，保留潜行、饥饿和状态效果等判断。
    @ModifyExpressionValue(method = {"aiStep", "canStartSprinting"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean caveexpansion$applyUseSlowdown(boolean using) {
        if (!using) return false;
        var player = (LocalPlayer)(Object)this;
        var weapon = player.getUseItem();
        return !(weapon.getItem() instanceof VenomSpearItem) && !AetherweaveKnotItem.allowsFullSpeed(player, weapon);
    }
}
