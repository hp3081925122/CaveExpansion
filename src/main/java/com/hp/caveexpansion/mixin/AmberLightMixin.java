package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.AetherAmber;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightmapRenderStateExtractor;
import net.minecraft.client.renderer.state.LightmapRenderState;
import net.minecraft.world.entity.EquipmentSlot;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LightmapRenderStateExtractor.class)
abstract class AmberLightMixin {
    // 只提升本地光照贴图的暗部环境色，不改世界亮度或覆盖玩家已有的夜视效果。
    @Inject(method = "extract", at = @At("TAIL"))
    private void caveexpansion$light(LightmapRenderState renderState, float partialTicks, CallbackInfo ci) {
        if (!renderState.needsUpdate) return;
        var player = Minecraft.getInstance().player;
        if (player == null || !player.getItemBySlot(EquipmentSlot.HEAD).is(AetherAmber.HELMET.get())) return;
        var base = renderState.ambientColor;
        renderState.ambientColor = new Vector3f(lift(base.x()), lift(base.y()), lift(base.z()));
    }

    private static float lift(float channel) {
        float inv = 1.0F - channel;
        return channel + 0.16F * inv * inv;
    }
}
