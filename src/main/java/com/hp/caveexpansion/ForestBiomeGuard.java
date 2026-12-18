package com.hp.caveexpansion;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

// 控制倒悬森林地下气候点注入，在原版未绑定自检或数据包移除该群系时安全跳过。
public final class ForestBiomeGuard {
    private static final ThreadLocal<Deque<Boolean>> SKIP_STACK = ThreadLocal.withInitial(ArrayDeque::new);

    private ForestBiomeGuard() {}

    public static void pushSkip(boolean skip) {
        SKIP_STACK.get().push(skip);
    }

    public static boolean popSkip() {
        Deque<Boolean> stack = SKIP_STACK.get();
        boolean skipped = !stack.isEmpty() && stack.pop();
        if (stack.isEmpty()) SKIP_STACK.remove();
        return skipped;
    }

    public static boolean shouldSkip() {
        Deque<Boolean> stack = SKIP_STACK.get();
        return !stack.isEmpty() && stack.peek();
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
