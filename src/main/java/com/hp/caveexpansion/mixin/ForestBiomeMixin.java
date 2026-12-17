package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.Caveexpansion;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiNoiseBiomeSourceParameterList.class)
abstract class ForestBiomeMixin {
    @Shadow @Final @Mutable
    private Climate.ParameterList<Holder<Biome>> parameters;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void caveexpansion$forest(MultiNoiseBiomeSourceParameterList.Preset preset,
                                      HolderGetter<Biome> biomes, CallbackInfo ci) {
        if (preset != MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD) return;

        // 原版自检的占位引用尚未绑定。此时连查询自定义键都会创建无法收集的引用。
        var vanilla = parameters.values();
        if (vanilla.isEmpty() || !vanilla.get(0).getSecond().isBound()) {
            LogUtils.getLogger().debug("[Cave Expansion] Skipping unbound overworld bootstrap parameters");
            return;
        }

        // 数据包加载时，群系表先于多噪声参数表解码。保留其他模组已经加入的气候点。
        var forest = biomes.get(Caveexpansion.FOREST).filter(Holder::isBound);
        if (forest.isEmpty()) {
            LogUtils.getLogger().warn("[Cave Expansion] Inverted forest is absent from the loaded biome registry");
            return;
        }
        var points = new ArrayList<>(vanilla);
        Climate.Parameter all = Climate.Parameter.span(-1, 1);
        points.add(Pair.of(Climate.parameters(all, Climate.Parameter.span(-0.95F, -0.58F),
                Climate.Parameter.span(0.02F, 0.65F), Climate.Parameter.span(-0.1F, 1),
                Climate.Parameter.span(0.28F, 0.91F), all, 0), forest.get()));
        parameters = new Climate.ParameterList<>(points);
        LogUtils.getLogger().info("[Cave Expansion] Added inverted forest to {} overworld climate points", vanilla.size());
    }
}
