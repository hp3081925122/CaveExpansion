package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.HollowDepths;
import com.hp.caveexpansion.Caveexpansion;
import com.hp.caveexpansion.ForestBiomeGuard;
import com.mojang.logging.LogUtils;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.ConcurrentHolderGetter;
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
        // 26.1.2 的 RegistryDataLoader 并行解码群系与多噪声参数表，此时 biomes 为 ConcurrentHolderGetter，
        // 即使倒悬森林尚未完成解码也可线程安全地预取占位 Holder 并在加载结束时统一绑定。
        // 仅跳过原版 Bootstrap 自检的未绑定占位表，以及数据包显式移除该群系的情况。
        boolean loading = biomes instanceof ConcurrentHolderGetter<?>;
        if (!HollowDepths.overworldEnabled()) {
            caveexpansion$skipped = true;
            ForestBiomeGuard.enterSkip();
            LogUtils.getLogger().info("[Cave Expansion] Overworld inverted forest disabled by configuration");
        } else if (!loading && biomes.get(Biomes.PLAINS).filter(Holder::isBound).isEmpty()) {
            caveexpansion$skipped = true;
            ForestBiomeGuard.enterSkip();
            LogUtils.getLogger().debug("[Cave Expansion] Skipping unbound overworld bootstrap parameters");
        } else if ((loading ? biomes.get(Caveexpansion.FOREST) : biomes.get(Caveexpansion.FOREST).filter(Holder::isBound)).isEmpty()) {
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
