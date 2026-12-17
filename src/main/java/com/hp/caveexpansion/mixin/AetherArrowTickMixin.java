package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.AetherBow;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractArrow.class)
abstract class AetherArrowTickMixin {
    // 1.20.1 无非生物实体通用 Tick 事件，在箭矢自身 tick 末尾执行悬珀箭 200 刻超时回收。
    @Inject(method = "tick", at = @At("TAIL"))
    private void caveexpansion$expireAetherArrow(CallbackInfo ci) {
        AetherBow.tickArrow((AbstractArrow) (Object) this);
    }
}
