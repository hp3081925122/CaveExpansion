package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.AetherAmber;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.dimension.DimensionType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(LightTexture.class)
abstract class AmberLightMixin {
    // 只提升本地光照贴图的暗部，不改世界亮度或覆盖玩家已有的夜视效果。
    @Redirect(method = "updateLightTexture", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/LightTexture;getBrightness(Lnet/minecraft/world/level/dimension/DimensionType;I)F"))
    private float caveexpansion$light(DimensionType dimension, int level) {
        float light = LightTexture.getBrightness(dimension, level);
        var player = Minecraft.getInstance().player;
        return player != null && player.getItemBySlot(EquipmentSlot.HEAD).is(AetherAmber.HELMET.get())
                ? light + 0.16F * (1 - light) * (1 - light) : light;
    }
}
