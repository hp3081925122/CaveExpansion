package com.hp.caveexpansion.entity;

import net.minecraftforge.common.ForgeConfigSpec;

public final class BroodConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.BooleanValue ENABLED = BUILDER
            .comment("启用森林巢母。关闭后中止战斗，未击败的虫巢可在重新启用后唤醒。")
            .define("enabled", true);
    static final ForgeConfigSpec.DoubleValue HEALTH = BUILDER.comment("仅在巢母首次加入世界时写入最大生命。")
            .defineInRange("maxHealth", 300.0, 1.0, 1024.0);
    static final ForgeConfigSpec.DoubleValue ATTACK = BUILDER.comment("仅在巢母首次加入世界时写入基础攻击。")
            .defineInRange("attackDamage", 9.0, 0.0, 256.0);
    static final ForgeConfigSpec.DoubleValue BITE = BUILDER.comment("前肢横扫造成当前攻击力乘以该倍率的伤害。")
            .defineInRange("sweepMultiplier", 1.2, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue SILK = BUILDER.comment("每张网首次缠住一名玩家时的伤害倍率。")
            .defineInRange("silkMultiplier", 0.65, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue QUAKE = BUILDER.comment("裂巢震环的伤害倍率。")
            .defineInRange("quakeMultiplier", 1.05, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue RAZOR = BUILDER.comment("三锋丝刃的伤害倍率。三路只命中一次。")
            .defineInRange("razorMultiplier", 1.15, 0.0, 10.0);
    static final ForgeConfigSpec.DoubleValue FALL = BUILDER.comment("星茧坠击的伤害倍率。")
            .defineInRange("fallMultiplier", 1.45, 0.0, 10.0);
    static final ForgeConfigSpec.IntValue SPECIAL_DELAY = BUILDER.comment("三种特殊攻击共用的起手间隔，单位为刻。")
            .defineInRange("specialCooldownTicks", 105, 70, 1200);
    static final ForgeConfigSpec.IntValue SILK_DELAY = BUILDER.comment("两次结网的基础间隔，单位为刻。残血时缩短三分之一。")
            .defineInRange("silkCooldownTicks", 120, 60, 1200);
    static final ForgeConfigSpec.IntValue SWARM_DELAY = BUILDER.comment("指挥幼蛛的间隔，单位为刻。阶段转换另有一次召集。")
            .defineInRange("swarmCooldownTicks", 190, 80, 2400);
    static final ForgeConfigSpec.IntValue LIMIT = BUILDER.comment("每只巢母最多同时指挥的幼蛛数，设为零可停用召唤。")
            .defineInRange("swarmLimit", 4, 0, 8);
    static final ForgeConfigSpec.IntValue ARCHERS = BUILDER.comment("每次蜕变牵引一名丝缚苔耳弓手。设为零可关闭，独立于幼蛛上限。")
            .defineInRange("archerLimit", 2, 0, 2);
    public static final ForgeConfigSpec SPEC = BUILDER.build();
    private static final ForgeConfigSpec.Builder CLIENT = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec.BooleanValue CAMERA = CLIENT.comment("播放巢母破茧运镜。按潜行键跳过本次。")
            .define("introCamera", true);
    public static final ForgeConfigSpec CLIENT_SPEC = CLIENT.build();

    private BroodConfig() {}
}
