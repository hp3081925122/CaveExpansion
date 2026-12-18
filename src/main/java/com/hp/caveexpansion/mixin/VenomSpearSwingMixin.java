package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.CaveSpearItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class VenomSpearSwingMixin {
    // 只替换主手持矛时的基础时长，保留急迫、挖掘疲劳等对挥动时长的修正。
    @Inject(method = "getCurrentSwingDuration", at = @At("RETURN"), cancellable = true)
    private void caveexpansion$jabDuration(CallbackInfoReturnable<Integer> result) {
        if ((Object)this instanceof Player player && player.swingingArm != InteractionHand.OFF_HAND
                && player.getMainHandItem().getItem() instanceof CaveSpearItem) {
            result.setReturnValue(Math.max(1, result.getReturnValue() - 6 + 21));
        }
    }
}
