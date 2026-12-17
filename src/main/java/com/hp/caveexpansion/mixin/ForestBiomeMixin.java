package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.Caveexpansion;
import com.mojang.datafixers.util.Pair;
import com.mojang.logging.LogUtils;
import java.util.ArrayList;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.ConcurrentHolderGetter;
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

        // 26.1.2 的 RegistryDataLoader 并行解码群系与多噪声参数表，此时 biomes 为 ConcurrentHolderGetter，
        // 即使倒悬森林群系尚未完成解码也可线程安全地预先获取占位 Holder 并在加载结束时统一绑定。
        // 仅跳过原版 Bootstrap 自检的未绑定占位表，避免污染原版自检引用。
        var vanilla = parameters.values();
        boolean loading = biomes instanceof ConcurrentHolderGetter<?>;
        if (!loading && !vanilla.getFirst().getSecond().isBound()) {
            LogUtils.getLogger().debug("[Cave Expansion] Skipping unbound overworld bootstrap parameters");
            return;
        }

        // 保留其他模组已经加入的气候点。
        var forest = loading ? biomes.get(Caveexpansion.FOREST) : biomes.get(Caveexpansion.FOREST).filter(Holder::isBound);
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
