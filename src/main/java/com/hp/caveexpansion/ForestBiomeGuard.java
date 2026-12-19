package com.hp.caveexpansion;

import java.util.Deque;
import java.util.ArrayDeque;
import com.mojang.datafixers.util.Pair;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;

// 只在群系已经绑定的情况下写入各自的气候点，避免给原版自检留下悬空引用。
public final class ForestBiomeGuard {
    private static final ThreadLocal<Deque<Integer>> ALLOWED = new ThreadLocal<>();

    private ForestBiomeGuard() {}

    public static void enter(boolean forest, boolean sea) {
        Deque<Integer> stack = ALLOWED.get();
        if (stack == null) {
            stack = new ArrayDeque<>();
            ALLOWED.set(stack);
        }
        stack.push((forest ? 1 : 0) | (sea ? 2 : 0));
    }

    public static void exit() {
        Deque<Integer> stack = ALLOWED.get();
        stack.pop();
        if (stack.isEmpty()) ALLOWED.remove();
    }

    public static void addCaverns(Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer) {
        if (!HollowDepths.overworldEnabled()) return;
        Deque<Integer> stack = ALLOWED.get();
        Integer allowed = stack == null ? null : stack.peek();
        Climate.Parameter all = Climate.Parameter.span(-1, 1);
        // 利用变化较慢的温度带降低出现频率，保留连续洞厅，避免逐区块抽签切碎边界。
        if (allowed == null || (allowed & 1) != 0) consumer.accept(Pair.of(Climate.parameters(
                Climate.Parameter.span(0.30F, 1),
                Climate.Parameter.span(-0.95F, -0.56F),
                Climate.Parameter.span(-0.20F, 0.32F),
                Climate.Parameter.span(-0.1F, 1),
                Climate.Parameter.span(0.28F, 0.91F),
                all,
                0), Caveexpansion.FOREST));
        if (HollowDepths.seaEnabled() && (allowed == null || (allowed & 2) != 0)) {
            // 遗海偏向寒冷海岸和海底，远离繁茂洞穴的高湿度与溶洞的高大陆性。
            consumer.accept(Pair.of(Climate.parameters(
                    Climate.Parameter.span(-1, -0.60F),
                    Climate.Parameter.span(0.05F, 0.20F),
                    Climate.Parameter.span(-0.85F, -0.44F),
                    Climate.Parameter.span(-0.16F, 0.66F),
                    Climate.Parameter.span(0.4F, 0.91F),
                    all, 0), Caveexpansion.OSSUARY_SEA));
        }
    }
}
