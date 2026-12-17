package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.AetherweaveKnotItem;
import com.hp.caveexpansion.entity.VenomSpearItem;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LocalPlayer.class)
abstract class VenomSpearSprintMixin {
    // 只跳过使用物品导致的减速和疾跑限制，保留潜行、饥饿和状态效果等判断。
    @Redirect(method = {"aiStep", "canStartSprinting"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean caveexpansion$applyUseSlowdown(LocalPlayer player) {
        if (!player.isUsingItem()) return false;
        var weapon = player.getUseItem();
        return !(weapon.getItem() instanceof VenomSpearItem) && !AetherweaveKnotItem.allowsFullSpeed(player, weapon);
    }
}
