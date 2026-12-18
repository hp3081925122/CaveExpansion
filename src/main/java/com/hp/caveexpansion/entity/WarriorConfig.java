package com.hp.caveexpansion.entity;

import net.minecraftforge.common.ForgeConfigSpec;

public final class WarriorConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.DoubleValue HEALTH = BUILDER.comment("首次加入世界时设置的生命上限。")
            .defineInRange("maxHealth", 54.0, 1.0, 1024.0);
    static final ForgeConfigSpec.DoubleValue ATTACK = BUILDER.comment("首次加入世界时设置的基础攻击。")
            .defineInRange("attackDamage", 6.0, 0.0, 256.0);
    static final ForgeConfigSpec.DoubleValue SLASH = BUILDER.comment("挥砍伤害倍率。")
            .defineInRange("slashMultiplier", 1.0, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue THROW = BUILDER.comment("投矛伤害倍率。")
            .defineInRange("throwMultiplier", 1.25, 0.0, 10.0);
    static final ForgeConfigSpec.IntValue STUN = BUILDER.comment("弹反眩晕持续刻数，20 刻为一秒。")
            .defineInRange("stunTicks", 24, 1, 100);
    static final ForgeConfigSpec.IntValue PRICE = BUILDER.comment("每张精英或首领地图消耗的星银锭数量，已有交易保留原价。",
            "Starsilver ingots per elite or boss map. Existing offers keep their price.")
            .defineInRange("mapPrice", 4, 1, 64);
    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private WarriorConfig() {}
}
