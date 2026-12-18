package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.HollowDepths;
import com.hp.caveexpansion.Caveexpansion;
import com.hp.caveexpansion.ForestBiomeGuard;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiNoiseBiomeSourceParameterList.class)
abstract class ForestParameterListMixin {
    @Unique
    private boolean caveexpansion$skipped;

    @Inject(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/MultiNoiseBiomeSourceParameterList$Preset$SourceProvider;"
                    + "apply(Ljava/util/function/Function;)Lnet/minecraft/world/level/biome/Climate$ParameterList;"))
    private void caveexpansion$beforeBuild(MultiNoiseBiomeSourceParameterList.Preset preset,
                                           HolderGetter<Biome> biomes, CallbackInfo ci) {
        if (preset != MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD) return;
        // 原版自检阶段占位引用尚未绑定，此时查询自定义键会创建无法回收的悬空引用；加载期若数据包移除该群系也安全跳过。
        if (!HollowDepths.overworldEnabled()) {
            caveexpansion$skipped = true;
            ForestBiomeGuard.enterSkip();
            LogUtils.getLogger().info("[Cave Expansion] Overworld inverted forest disabled by configuration");
        } else if (biomes.get(Biomes.PLAINS).filter(Holder::isBound).isEmpty()) {
            caveexpansion$skipped = true;
            ForestBiomeGuard.enterSkip();
            LogUtils.getLogger().debug("[Cave Expansion] Skipping unbound overworld bootstrap parameters");
        } else if (biomes.get(Caveexpansion.FOREST).filter(Holder::isBound).isEmpty()) {
            caveexpansion$skipped = true;
            ForestBiomeGuard.enterSkip();
            LogUtils.getLogger().warn("[Cave Expansion] Inverted forest is absent from the loaded biome registry");
        }
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/level/biome/MultiNoiseBiomeSourceParameterList$Preset$SourceProvider;"
                    + "apply(Ljava/util/function/Function;)Lnet/minecraft/world/level/biome/Climate$ParameterList;"))
    private void caveexpansion$afterBuild(MultiNoiseBiomeSourceParameterList.Preset preset,
                                          HolderGetter<Biome> biomes, CallbackInfo ci) {
        if (caveexpansion$skipped) {
            caveexpansion$skipped = false;
            ForestBiomeGuard.exitSkip();
        } else if (preset == MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD) {
            LogUtils.getLogger().info("[Cave Expansion] Added inverted forest via OverworldBiomeBuilder");
        }
    }
}
