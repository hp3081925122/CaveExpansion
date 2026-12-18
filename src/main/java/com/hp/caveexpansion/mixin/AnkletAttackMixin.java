package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.UnceasingAnkletItem;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(Player.class)
abstract class AnkletAttackMixin {
    // 客户端和服务端都保留攻击者原有的疾跑状态，仍照常结算击退和攻击后的惯性减速。
    @ModifyArg(method = "causeExtraKnockback", index = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/player/Player;setSprinting(Z)V"))
    private boolean caveexpansion$keepSprintAfterAttack(boolean sprinting) {
        Player player = (Player)(Object)this;
        return sprinting || (player.isSprinting() && UnceasingAnkletItem.equipped(player));
    }
}
