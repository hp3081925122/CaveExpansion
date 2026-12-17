package com.hp.caveexpansion.entity;

import net.minecraftforge.common.ForgeConfigSpec;

public final class TreantConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue SPAWN = BUILDER
            .comment("允许垂灯树人自然生成，不影响刷怪蛋和指令。", "Allow natural spawning of Lantern Treants.")
            .define("naturalSpawn", true);
    static final ForgeConfigSpec.DoubleValue HEALTH = BUILDER
            .comment("只在树人初次加入世界时设置最大生命值。", "Maximum health applied only on first entry.")
            .defineInRange("maxHealth", 76.0, 1.0, 1024.0);
    static final ForgeConfigSpec.DoubleValue ATTACK = BUILDER
            .comment("只在树人初次加入世界时设置基础攻击。", "Base attack damage applied only on first entry.")
            .defineInRange("attackDamage", 8.0, 0.0, 256.0);
    static final ForgeConfigSpec.DoubleValue ARMOR = BUILDER
            .comment("只在树人初次加入世界时设置护甲。", "Armor applied only on first entry.")
            .defineInRange("armor", 5.0, 0.0, 30.0);
    static final ForgeConfigSpec.DoubleValue SLAM = BUILDER
            .comment("双臂砸地的攻击力倍率。", "Damage multiplier for the two-arm slam.")
            .defineInRange("slamMultiplier", 1.3, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue VINE = BUILDER
            .comment("钩藤的攻击力倍率。", "Damage multiplier for the vine hook.")
            .defineInRange("vineMultiplier", 0.85, 0.0, 10.0);
    static final ForgeConfigSpec.IntValue COOLDOWN = BUILDER
            .comment("收藤后再次出藤的冷却刻数。", "Cooldown in ticks after retracting the vine.")
            .defineInRange("vineCooldownTicks", 115, 20, 1800);
    static final ForgeConfigSpec.DoubleValue HEAL = BUILDER
            .comment("首次半血扎根时分三次恢复的总生命比例，设为 0 可关闭扎根。",
                    "Fraction of maximum health restored over three pulses at half health. Set to 0 to disable rooting.")
            .defineInRange("rootHealFraction", 0.18, 0.0, 1.0);
    static final ForgeConfigSpec.DoubleValue VITAL_CHANCE = BUILDER
            .comment("初次加入世界的垂灯树人成为三倍血量生机变体的概率，设为 0 可关闭。")
            .defineInRange("vitalVariantChance", 0.15, 0.0, 1.0);
    static final ForgeConfigSpec.DoubleValue VITAL_HEALTH_MULTIPLIER = BUILDER
            .comment("生机变体垂灯树人的最大生命值倍率，仅在初次加入世界时生效。")
            .defineInRange("vitalHealthMultiplier", 3.0, 1.0, 10.0);
    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private TreantConfig() {}
}
