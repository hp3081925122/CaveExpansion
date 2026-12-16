package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.AetherAmber;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.EquipmentSlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LightTexture.class)
abstract class AmberLightMixin {
    // 只提升本地光照贴图的暗部，不改世界亮度或覆盖玩家已有的夜视效果。
    @ModifyExpressionValue(method = "updateLightTexture", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LightTexture;getBrightness(Lnet/minecraft/world/level/dimension/DimensionType;I)F"))
    private float caveexpansion$light(float light) {
        var player = Minecraft.getInstance().player;
        return player != null && player.getItemBySlot(EquipmentSlot.HEAD).is(AetherAmber.HELMET.get())
                ? light + 0.16F * (1 - light) * (1 - light) : light;
    }
}
