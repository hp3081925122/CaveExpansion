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
    private Integer caveexpansion$previous;

    @Inject(method = "<init>", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/biome/MultiNoiseBiomeSourceParameterList$Preset$SourceProvider;"
                    + "apply(Ljava/util/function/Function;)Lnet/minecraft/world/level/biome/Climate$ParameterList;"))
    private void caveexpansion$beforeBuild(MultiNoiseBiomeSourceParameterList.Preset preset,
                                           HolderGetter<Biome> biomes, CallbackInfo ci) {
        if (preset != MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD) return;
        // 原版自检阶段占位引用尚未绑定，此时查询自定义键会创建无法回收的悬空引用；加载期若数据包移除该群系也安全跳过。
        boolean ready = HollowDepths.overworldEnabled() && biomes.get(Biomes.PLAINS).filter(Holder::isBound).isPresent();
        boolean forest = ready && biomes.get(Caveexpansion.FOREST).filter(Holder::isBound).isPresent();
        boolean sea = ready && HollowDepths.seaEnabled() && biomes.get(Caveexpansion.OSSUARY_SEA).filter(Holder::isBound).isPresent();
        caveexpansion$previous = ForestBiomeGuard.enter(forest, sea);
        LogUtils.getLogger().debug("[Cave Expansion] Underground biomes: inverted_forest={}, ossuary_sea={}", forest, sea);
    }

    @Inject(method = "<init>", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/world/level/biome/MultiNoiseBiomeSourceParameterList$Preset$SourceProvider;"
                    + "apply(Ljava/util/function/Function;)Lnet/minecraft/world/level/biome/Climate$ParameterList;"))
    private void caveexpansion$afterBuild(MultiNoiseBiomeSourceParameterList.Preset preset,
                                          HolderGetter<Biome> biomes, CallbackInfo ci) {
        if (preset == MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD) {
            ForestBiomeGuard.exit(caveexpansion$previous);
            caveexpansion$previous = null;
        }
    }
}
