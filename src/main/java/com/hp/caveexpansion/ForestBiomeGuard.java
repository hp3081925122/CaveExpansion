package com.hp.caveexpansion;

import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

// 控制倒悬森林地下气候点注入，在原版未绑定自检或数据包移除该群系时安全跳过。
public final class ForestBiomeGuard {
    private static final ThreadLocal<Integer> SKIP_DEPTH = ThreadLocal.withInitial(() -> 0);

    private ForestBiomeGuard() {}

    public static void enterSkip() {
        SKIP_DEPTH.set(SKIP_DEPTH.get() + 1);
    }

    public static void exitSkip() {
        int depth = SKIP_DEPTH.get() - 1;
        if (depth <= 0) SKIP_DEPTH.remove();
        else SKIP_DEPTH.set(depth);
    }

    public static boolean shouldSkip() {
        return SKIP_DEPTH.get() > 0;
    }

    public static void addInvertedForest(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer) {
        if (shouldSkip() || !HollowDepths.overworldEnabled()) return;
        Climate.Parameter all = Climate.Parameter.span(-1, 1);
        consumer.accept(Pair.of(Climate.parameters(
                all,
                Climate.Parameter.span(-0.95F, -0.58F),
                Climate.Parameter.span(0.02F, 0.65F),
                Climate.Parameter.span(-0.1F, 1),
                Climate.Parameter.span(0.28F, 0.91F),
                all,
                0), Caveexpansion.FOREST));
    }
}
