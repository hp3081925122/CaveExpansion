package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.CaveSpearItem;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
abstract class VenomSpearInputMixin {
    // 持矛时只响应按下，避免瞄准方块长按时挖掘事件反复发出突刺。
    @Inject(method = "continueAttack", at = @At("HEAD"), cancellable = true)
    private void caveexpansion$skipHeldAttack(boolean down, CallbackInfo ci) {
        var player = ((Minecraft)(Object)this).player;
        if (down && player != null && !player.isSpectator()
                && player.getMainHandItem().getItem() instanceof CaveSpearItem) ci.cancel();
    }
}
