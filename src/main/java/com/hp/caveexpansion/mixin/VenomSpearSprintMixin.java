package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.AetherweaveKnotItem;
import com.hp.caveexpansion.entity.VenomSpearItem;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class VenomSpearSprintMixin {
    // 只跳过使用物品导致的疾跑限制和移速减速，保留潜行、饥饿和状态效果等判断。
    @ModifyReturnValue(method = "isSlowDueToUsingItem", at = @At("RETURN"))
    private boolean caveexpansion$allowSprint(boolean slow) {
        if (!slow) return false;
        var player = (LocalPlayer) (Object) this;
        var weapon = player.getUseItem();
        return !(weapon.getItem() instanceof VenomSpearItem) && !AetherweaveKnotItem.allowsFullSpeed(player, weapon);
    }

    @ModifyReturnValue(method = "itemUseSpeedMultiplier", at = @At("RETURN"))
    private float caveexpansion$fullUseSpeed(float multiplier) {
        if (multiplier >= 1.0F) return multiplier;
        var player = (LocalPlayer) (Object) this;
        if (!player.isUsingItem()) return multiplier;
        var weapon = player.getUseItem();
        if (weapon.getItem() instanceof VenomSpearItem || AetherweaveKnotItem.allowsFullSpeed(player, weapon)) {
            return 1.0F;
        }
        return multiplier;
    }
}
