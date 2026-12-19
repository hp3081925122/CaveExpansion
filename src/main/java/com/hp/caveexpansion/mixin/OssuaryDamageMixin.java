package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.TideEquipment;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// Forge 的伤害事件早于扣血。等吸收和所有伤害修正结算、实际写回生命值后再触发装备效果。
@Mixin(Player.class)
abstract class OssuaryDamageMixin {
    @Inject(method = "actuallyHurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/player/Player;setHealth(F)V", shift = At.Shift.AFTER))
    private void caveexpansion$afterDamage(DamageSource source, float amount, CallbackInfo ci) {
        if ((Object) this instanceof ServerPlayer player && amount > 0) TideEquipment.afterDamage(player, source);
    }
}
