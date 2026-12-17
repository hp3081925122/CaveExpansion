package com.hp.caveexpansion.entity;

import net.minecraftforge.common.ForgeConfigSpec;

public final class StarsilverDrakeConfig {
    static final double DEFAULT_HEALTH = 240.0;
    static final double DEFAULT_ATTACK = 9.0;
    static final double DEFAULT_ARMOR = 12.0;

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue PALACE = BUILDER.comment("是否在新生成的星银古殿中庭放置沉睡的星银地龙。")
            .define("spawnInPalace", true);
    static final ForgeConfigSpec.IntValue WAKE_RANGE = BUILDER.comment("可见的生存或冒险模式玩家唤醒地龙的距离，单位为格。")
            .defineInRange("wakeRange", 10, 3, 16);
    static final ForgeConfigSpec.DoubleValue HEALTH = BUILDER.comment("星银地龙首次加入世界时的最大生命。")
            .defineInRange("maxHealth", DEFAULT_HEALTH, 1.0, 1024.0);
    static final ForgeConfigSpec.DoubleValue ATTACK = BUILDER.comment("星银地龙首次加入世界时的基础攻击力。")
            .defineInRange("attackDamage", DEFAULT_ATTACK, 0.0, 256.0);
    static final ForgeConfigSpec.DoubleValue ARMOR = BUILDER.comment("星银地龙首次加入世界时的护甲值。")
            .defineInRange("armor", DEFAULT_ARMOR, 0.0, 30.0);
    static final ForgeConfigSpec.DoubleValue BITE = BUILDER.comment("裂颚伤害倍率。")
            .defineInRange("biteMultiplier", 1.0, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue SWEEP = BUILDER.comment("环尾斩伤害倍率。")
            .defineInRange("sweepMultiplier", 1.15, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue SPIRES = BUILDER.comment("晶脊崩伤害倍率。")
            .defineInRange("spiresMultiplier", 1.3, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue BREATH = BUILDER.comment("贯星吐息伤害倍率。")
            .defineInRange("breathMultiplier", 1.55, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue STARFALL = BUILDER.comment("坠星伤害倍率。")
            .defineInRange("starfallMultiplier", 1.65, 0.0, 10.0);
    static final ForgeConfigSpec.IntValue RECOVERY = BUILDER.comment("两招之间的间隔刻数，半血后缩短四分之一。")
            .defineInRange("recoveryTicks", 8, 4, 100);
    static final ForgeConfigSpec.IntValue STAR_DELAY = BUILDER.comment("半血后两次坠星之间的最短间隔刻数。")
            .defineInRange("starfallCooldown", 160, 80, 1200);
    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private StarsilverDrakeConfig() {}
}
