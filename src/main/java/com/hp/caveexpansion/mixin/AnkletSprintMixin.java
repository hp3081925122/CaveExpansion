package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.UnceasingAnkletItem;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
abstract class AnkletSprintMixin {
    // 用本地移动输入区分主动停步和撞墙。继续走原版同步，不拦截服务端收到的停跑包。
    @Inject(method = "setSprinting", at = @At("HEAD"), cancellable = true)
    private void caveexpansion$guardSprint(boolean sprinting, CallbackInfo ci) {
        if (!((Object)this instanceof LocalPlayer player) || player.input == null || player.isPassenger()
                || player.getAbilities().flying || !player.isAlive() || player.isSleeping()) return;
        boolean moving = player.input.forwardImpulse != 0 || player.input.leftImpulse != 0;
        boolean running = moving && !player.isShiftKeyDown();
        if (sprinting != running && (sprinting || player.isSprinting()) && UnceasingAnkletItem.equipped(player)) {
            ci.cancel();
        }
    }
}
