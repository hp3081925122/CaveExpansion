package com.hp.caveexpansion.mixin;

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
        if (!HollowDepths.overworldEnabled()) {
            ForestBiomeGuard.pushSkip(true);
            LogUtils.getLogger().info("[Cave Expansion] Overworld inverted forest disabled by configuration");
            return;
        }
        T plains = lookup.apply(Biomes.PLAINS);
        if (!(plains instanceof Holder<?> holder)) {
            ForestBiomeGuard.pushSkip(false);
            return;
        }
        // 原版自检阶段占位引用尚未绑定，此时查询自定义键会创建无法回收的悬空引用。
        if (!holder.isBound()) {
            ForestBiomeGuard.pushSkip(true);
            LogUtils.getLogger().debug("[Cave Expansion] Skipping unbound overworld bootstrap parameters");
            return;
        }
        // 加载期若数据包移除了倒悬森林则安全跳过。
        try {
            T forest = lookup.apply(Caveexpansion.FOREST);
            if (!(forest instanceof Holder<?> forestHolder) || !forestHolder.isBound()) {
                ForestBiomeGuard.pushSkip(true);
                LogUtils.getLogger().warn("[Cave Expansion] Inverted forest is absent from the loaded biome registry");
                return;
            }
        } catch (IllegalStateException e) {
            ForestBiomeGuard.pushSkip(true);
            LogUtils.getLogger().warn("[Cave Expansion] Inverted forest is absent from the loaded biome registry");
            return;
        }
        ForestBiomeGuard.pushSkip(false);
    }

    @Inject(method = "generateOverworldBiomes", at = @At("RETURN"))
    private static <T> void caveexpansion$afterBuild(Function<ResourceKey<Biome>, T> lookup,
                                                     CallbackInfoReturnable<Climate.ParameterList<T>> cir) {
        boolean skipped = ForestBiomeGuard.popSkip();
        if (!skipped && lookup.apply(Biomes.PLAINS) instanceof Holder<?>) {
            LogUtils.getLogger().info("[Cave Expansion] Added inverted forest via OverworldBiomeBuilder");
        }
    }
}
