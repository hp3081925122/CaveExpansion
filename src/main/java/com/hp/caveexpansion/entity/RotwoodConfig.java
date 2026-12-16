package com.hp.caveexpansion.entity;

import net.neoforged.neoforge.common.ModConfigSpec;

public final class RotwoodConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();
    static final ModConfigSpec.BooleanValue NATURAL_SPAWN = BUILDER
            .comment("允许腐木巨甲自然生成。关闭后保留已有个体、刷怪蛋和指令召唤。")
            .define("naturalSpawn", true);
    static final ModConfigSpec.DoubleValue HEALTH = BUILDER
            .comment("仅在巨甲首次加入世界时设置最大生命。")
            .defineInRange("maxHealth", 60.0, 1.0, 1024.0);
    static final ModConfigSpec.DoubleValue ATTACK = BUILDER
            .comment("仅在巨甲首次加入世界时设置基础攻击。")
            .defineInRange("attackDamage", 7.0, 0.0, 256.0);
    static final ModConfigSpec.DoubleValue CHARGE = BUILDER
            .comment("命中时使用当前攻击属性乘此倍率。")
            .defineInRange("chargeMultiplier", 1.6, 0.0, 10.0);
    static final ModConfigSpec.IntValue COOLDOWN = BUILDER
            .comment("每次冲撞恢复结束后开始计算的冷却刻数，20 刻为一秒。")
            .defineInRange("chargeCooldownTicks", 110, 20, 2400);
    static final ModConfigSpec.DoubleValue CLAMP = BUILDER.comment("双颚绞合的攻击力倍率。")
            .defineInRange("clampMultiplier", 1.35, 0.0, 10.0);
    static final ModConfigSpec.DoubleValue SPIN = BUILDER.comment("开甲回旋的攻击力倍率。")
            .defineInRange("spinMultiplier", 1.1, 0.0, 10.0);
    static final ModConfigSpec.DoubleValue ROOT = BUILDER.comment("裂木穿根的攻击力倍率。每次施放只命中同一目标一次。")
            .defineInRange("rootMultiplier", 1.2, 0.0, 10.0);
    static final ModConfigSpec.IntValue SPECIAL = BUILDER.comment("双颚、回旋和穿根共用的冷却，收势后开始，单位为刻。")
            .defineInRange("specialCooldownTicks", 58, 20, 1200);
    static final ModConfigSpec.DoubleValue REDUCTION = BUILDER
            .comment("正面甲壳减伤比例。撞停僵直和开甲回旋时无效。")
            .defineInRange("frontalReduction", 0.55, 0.0, 0.95);
    public static final ModConfigSpec SPEC = BUILDER.build();

    private RotwoodConfig() {}
}
