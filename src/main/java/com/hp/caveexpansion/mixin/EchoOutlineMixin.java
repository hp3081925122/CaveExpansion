package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.EchoPulse;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Minecraft.class)
abstract class EchoOutlineMixin {
    @Inject(method = "shouldEntityAppearGlowing", at = @At("RETURN"), cancellable = true)
    private void caveexpansion$echoOutline(Entity entity, CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValue() && EchoPulse.visible(entity)) result.setReturnValue(true);
    }
}
