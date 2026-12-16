package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.VenomSpearItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LocalPlayer.class)
abstract class VenomSpearSprintMixin {
    // 举矛时保留疾跑和正常移动输入，其他物品仍按原有规则减速。
    @ModifyExpressionValue(method = {"aiStep", "canStartSprinting"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;isUsingItem()Z"))
    private boolean caveexpansion$allowSpearSprint(boolean using) {
        return using && !(((LocalPlayer)(Object)this).getUseItem().getItem() instanceof VenomSpearItem);
    }
}
