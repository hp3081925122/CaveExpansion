package com.hp.caveexpansion.entity;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

// 判定、骨骼和世界特效共用相同的出手刻、方向与距离，时间均从本招起手开始计算。
public enum DrakeSkill {
    IDLE(0, 0), BITE(7, 15), SWEEP(11, 25), SPIRES(13, 29), BREATH(15, 28), STARFALL(19, 35);

    public static final double BITE_REACH = 4.1, TAIL_REACH = 5.5, BEAM_RADIUS = 1.05, BEAM_RANGE = 16;
    public static final double BEAM_START = 2.4, BEAM_HEIGHT = 1.45;
    public static final int SPIN_TICKS = 6, ROWS = 5, FALL_DELAY = 5;
    public static final double SPIRE_START = 1.8, SPIRE_GAP = 1.75, SPIRE_RADIUS = 1.12;
    public static final double STAR_RADIUS = 1.85, STAR_GAP = 3.9;
    public final int hit, duration;
    private static final DrakeSkill[] ALL = values();

    DrakeSkill(int hit, int duration) {
        this.hit = hit;
        this.duration = duration;
    }

    static DrakeSkill byId(byte id) {
        return ALL[id];
    }

    public static float ramp(float t, float begin, float end) {
        return Mth.clamp((t - begin) / (end - begin), 0, 1);
    }

    public static float spin(float t) {
        if (t < SWEEP.hit) {
            float u = ramp(t, 0, 10.2F);
            float coil = 1 - (1 - u) * (1 - u);
            return -48 * coil;
        }
        if (t < SWEEP.hit + SPIN_TICKS) {
            float u = (t - SWEEP.hit) / SPIN_TICKS;
            // 初段高角速度爆发甩出，末段略收以衔接急停回弹。
            float whip = u * (1.36F - 0.36F * u);
            return -48 + 382 * whip;
        }
        float settle = ramp(t, SWEEP.hit + SPIN_TICKS, SWEEP.duration);
        float easeSettle = settle * settle * (3 - 2 * settle);
        return 334 + 26 * easeSettle + 18 * Mth.sin(settle * Mth.PI) * (1 - 0.45F * settle);
    }

    public static Vec3 spire(Vec3 forward, int row, int lane) {
        return forward.yRot(lane * 28 * Mth.DEG_TO_RAD).scale(SPIRE_START + SPIRE_GAP * row);
    }

    public static int spireBit(int row, int lane) {
        return 1 << (row * 3 + lane + 1);
    }

    public static Vec3 star(Vec3 mark, Vec3 forward, int index) {
        return index == 0 ? mark : mark.add(forward.yRot((index - 1) * Mth.HALF_PI).scale(STAR_GAP));
    }

    public static double starRadius(int index) {
        return index == 0 ? STAR_RADIUS + 0.5 : STAR_RADIUS;
    }

    public boolean active(int tick) {
        int age = tick - hit;
        return age >= 0 && switch (this) {
            case BITE -> age == 0;
            case SWEEP -> age < SPIN_TICKS;
            case SPIRES -> age % 2 == 0 && age / 2 < ROWS;
            case BREATH -> age < 5;
            case STARFALL -> age == 0 || age == FALL_DELAY;
            case IDLE -> false;
        };
    }

    public boolean touches(int tick, Vec3 feet, Vec3 forward, Vec3 mark, int mask, float reach) {
        if (!active(tick)) return false;
        double distance = feet.horizontalDistance();
        double along = feet.dot(forward);
        int age = tick - hit;
        return switch (this) {
            case BITE -> distance <= BITE_REACH && along >= distance * 0.57 && feet.y >= -1.3 && feet.y < 2.15;
            case SWEEP -> {
                // 每刻只扫尾尖走过的扇区，留出跳跃窗口。
                Vec3 axis = forward.yRot(-spin(tick + 0.5F) * Mth.DEG_TO_RAD).scale(-1);
                yield distance <= TAIL_REACH && feet.y >= -1 && feet.y < 0.78 && feet.dot(axis) >= distance * 0.8;
            }
            case SPIRES -> {
                int row = age / 2;
                if (feet.y < -1 || feet.y >= 2.6) yield false;
                for (int lane = -1; lane <= 1; lane++) {
                    if ((mask & spireBit(row, lane)) != 0
                            && feet.subtract(spire(forward, row, lane)).horizontalDistanceSqr() <= SPIRE_RADIUS * SPIRE_RADIUS) yield true;
                }
                yield false;
            }
            case BREATH -> along >= BEAM_START && along <= reach && feet.y >= -1.25 && feet.y < 2.3
                    && Math.abs(feet.x * forward.z - feet.z * forward.x) <= BEAM_RADIUS;
            case STARFALL -> {
                if (feet.y < mark.y - 1 || feet.y > mark.y + 5) yield false;
                for (int i = age == 0 ? 0 : 1; i <= (age == 0 ? 0 : 4); i++) {
                    double radius = starRadius(i);
                    if ((mask & (1 << i)) != 0 && feet.subtract(star(mark, forward, i)).horizontalDistanceSqr() <= radius * radius) yield true;
                }
                yield false;
            }
            case IDLE -> false;
        };
    }
}
