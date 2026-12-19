package com.hp.caveexpansion.mixin;

import org.spongepowered.asm.mixin.Unique;
import com.hp.caveexpansion.HollowDepths;
import com.hp.caveexpansion.Caveexpansion;
import com.hp.caveexpansion.ForestBiomeGuard;
import com.mojang.logging.LogUtils;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 1.20.1 的 Mixin 0.8.5 不允许在构造器内使用 @At("INVOKE")，改为拦截静态方法 Preset#generateOverworldBiomes。
@Mixin(MultiNoiseBiomeSourceParameterList.Preset.class)
abstract class ForestParameterListMixin {
    @Inject(method = "generateOverworldBiomes", at = @At("HEAD"))
    private static <T> void caveexpansion$beforeBuild(Function<ResourceKey<Biome>, T> lookup,
                                                      CallbackInfoReturnable<Climate.ParameterList<T>> cir) {
        boolean enabled = HollowDepths.overworldEnabled();
        T plains = enabled ? lookup.apply(Biomes.PLAINS) : null;
        boolean ready = enabled && (!(plains instanceof Holder<?> holder) || holder.isBound());
        boolean forest = ready && caveexpansion$available(lookup, Caveexpansion.FOREST);
        boolean sea = ready && HollowDepths.seaEnabled() && caveexpansion$available(lookup, Caveexpansion.OSSUARY_SEA);
        ForestBiomeGuard.enter(forest, sea);
        LogUtils.getLogger().debug("[Cave Expansion] Underground biomes: inverted_forest={}, ossuary_sea={}", forest, sea);
    }

    // 自检阶段只枚举键，数据包加载时则要分别检查两个群系的绑定状态。
    @Unique
    private static <T> boolean caveexpansion$available(Function<ResourceKey<Biome>, T> lookup, ResourceKey<Biome> key) {
        try {
            T value = lookup.apply(key);
            return value != null && (!(value instanceof Holder<?> holder) || holder.isBound());
        } catch (IllegalStateException missing) {
            LogUtils.getLogger().warn("[Cave Expansion] Missing biome {}", key.location());
            return false;
        }
    }

    @Inject(method = "generateOverworldBiomes", at = @At("RETURN"))
    private static <T> void caveexpansion$afterBuild(Function<ResourceKey<Biome>, T> lookup,
                                                     CallbackInfoReturnable<Climate.ParameterList<T>> cir) {
        ForestBiomeGuard.exit();
    }
}
