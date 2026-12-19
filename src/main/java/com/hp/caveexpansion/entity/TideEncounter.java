package com.hp.caveexpansion.entity;

import java.util.EnumMap;
import java.util.Locale;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraftforge.common.ForgeConfigSpec;

import static com.hp.caveexpansion.entity.TideMove.*;

public enum TideEncounter {
    CAPTAIN("corsair_captain", "掠潮船长", 92, 7, 6, 0.286, 14, 0xFF8A46,
            SoundEvents.CHAIN_PLACE, SoundEvents.FIREWORK_ROCKET_BLAST, BossEvent.BossBarColor.YELLOW,
            SABER, BOARD, BROADSIDE, CROSSCUT),
    WARDEN("bell_warden", "沉钟守卫", 126, 8, 10, 0.205, 13, 0xFFD66D,
            SoundEvents.BELL_RESONATE, SoundEvents.BELL_BLOCK, BossEvent.BossBarColor.YELLOW,
            HAMMER, TOLL, CLAPPER, RETURN_TOLL),
    CROWN("reef_crown", "礁冠巨蟹", 108, 7, 9, 0.246, 14, 0xFF726C,
            SoundEvents.TURTLE_EGG_CRACK, SoundEvents.BONE_BLOCK_BREAK, BossEvent.BossBarColor.PINK,
            CLAWS, SHEAR, CORAL, REEF_BURST),
    NAVIGATOR("lost_navigator", "失航星使", 235, 9, 7, 0.274, 19, 0x5CFFF0,
            SoundEvents.AMETHYST_BLOCK_CHIME, SoundEvents.CONDUIT_ATTACK_TARGET, BossEvent.BossBarColor.BLUE,
            ASTROLABE, COMPASS, METEORS, MERIDIAN, ECLIPSE),
    LEVIATHAN("dirge_leviathan", "鲸葬之主", 360, 11, 8, 0.32, 21, 0x9F9EFF,
            SoundEvents.ELDER_GUARDIAN_AMBIENT, SoundEvents.WARDEN_SONIC_BOOM, BossEvent.BossBarColor.PURPLE,
            MAW, BREACH, DIRGE, RIBS, REQUIEM);

    public static final ForgeConfigSpec SPEC;
    public final String id;
    public final int tint;
    final double health, attack, armor, speed;
    final int arena;
    final SoundEvent warning, impact;
    final BossEvent.BossBarColor color;
    final TideMove[] moves;
    private final String title;
    private final EnumMap<TideMove, ForgeConfigSpec.DoubleValue> damage = new EnumMap<>(TideMove.class);
    private ForgeConfigSpec.BooleanValue enabled;
    private ForgeConfigSpec.IntValue cooldown;
    ForgeConfigSpec.DoubleValue maximum, base, protection;

    TideEncounter(String id, String title, double health, double attack, double armor, double speed, int arena,
                  int tint, SoundEvent warning, SoundEvent impact, BossEvent.BossBarColor color, TideMove... moves) {
        this.id = id;
        this.title = title;
        this.health = health;
        this.attack = attack;
        this.armor = armor;
        this.speed = speed;
        this.arena = arena;
        this.tint = tint;
        this.warning = warning;
        this.impact = impact;
        this.color = color;
        this.moves = moves;
    }

    static {
        var settings = new ForgeConfigSpec.Builder();
        for (var fight : values()) {
            settings.comment(fight.title + "。生命、攻击和护甲只在实体首次加入世界时应用。").push(fight.id);
            fight.enabled = settings.comment("是否允许这场战斗。关闭后现存个体退场，开启后可以重新献祭。")
                    .define("enabled", true);
            fight.maximum = settings.defineInRange("maxHealth", fight.health, 1, 1024);
            fight.base = settings.defineInRange("attackDamage", fight.attack, 0, 256);
            fight.protection = settings.defineInRange("armor", fight.armor, 0, 30);
            fight.cooldown = settings.comment("远程或范围技结束后的冷却刻数。生命低于一半、四分之一时加快。")
                    .defineInRange("skillCooldownTicks", fight.boss() ? 34 : 48, 10, 1200);
            settings.comment("各招式的伤害倍率，乘以当前攻击力。").push("multipliers");
            for (var move : fight.moves) {
                fight.damage.put(move, settings.defineInRange(move.name().toLowerCase(Locale.ROOT), move.damage, 0, 10));
            }
            settings.pop(2);
        }
        SPEC = settings.build();
    }

    public boolean boss() { return this == NAVIGATOR || this == LEVIATHAN; }
    public boolean enabled() { return !SPEC.isLoaded() || enabled.get(); }
    int cooldown(int phase) { return cooldown.get() * (13 - phase * 2) / 11; }
    double multiplier(TideMove move) { return damage.get(move).get(); }
}
