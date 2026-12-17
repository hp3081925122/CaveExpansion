package com.hp.caveexpansion.entity;

import net.minecraftforge.common.ForgeConfigSpec;

public final class VenomWeaverConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    static final ForgeConfigSpec.BooleanValue SPAWN = BUILDER.comment("允许缚毒蛛在倒悬森林自然生成。")
            .define("naturalSpawn", true);
    static final ForgeConfigSpec.DoubleValue HEALTH = BUILDER.comment("首次加入世界时设置的最大生命值。")
            .defineInRange("maxHealth", 56.0, 1.0, 1024.0);
    static final ForgeConfigSpec.DoubleValue ATTACK = BUILDER.comment("首次加入世界时设置的基础攻击力。")
            .defineInRange("attackDamage", 6.0, 0.0, 256.0);
    static final ForgeConfigSpec.DoubleValue SILK = BUILDER.comment("蛛丝直击伤害倍率。")
            .defineInRange("silkMultiplier", 0.35, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue VENOM = BUILDER.comment("毒液直击伤害倍率。")
            .defineInRange("venomMultiplier", 1.0, 0.0, 10.0);
    static final ForgeConfigSpec.IntValue SLOW = BUILDER.comment("蛛丝命中后的缓慢时间，单位为刻。")
            .defineInRange("slowTicks", 50, 0, 1200);
    static final ForgeConfigSpec.IntValue POISON = BUILDER.comment("毒液命中后的中毒时间，单位为刻。")
            .defineInRange("poisonTicks", 80, 0, 1200);
    static final ForgeConfigSpec.IntValue RECOVERY = BUILDER.comment("喷毒结束后到下一轮蓄力的间隔，单位为刻。")
            .defineInRange("recoveryTicks", 55, 10, 1200);
    public static final ForgeConfigSpec SPEC = BUILDER.build();

    private VenomWeaverConfig() {}
}
