package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

// 预警和命中共用一份几何定义，近身扇形宽度为半角，其余宽度单位为格。
public enum TideMove {
    IDLE(0, 0, 0, 0, 0),
    WAKE(35, 0, 0, 0, 0),
    CHANGE(27, 0, 0, 0, 0),
    SABER(11, 1, 11, 3.25F, 1),
    BOARD(17, 10, 17, 8, 1.1),
    BROADSIDE(27, 1, 17, 2, 1.18),
    CROSSCUT(15, 1, 13, 12, 1.14),
    HAMMER(15, 1, 15, 3.7F, 1.12),
    TOLL(24, 21, 19, 11, 1.05),
    CLAPPER(23, 1, 16, 12, 1.18),
    RETURN_TOLL(17, 24, 16, 12, 1.22),
    CLAWS(12, 1, 12, 3.9F, 1.04),
    SHEAR(20, 1, 16, 11, 1.25),
    CORAL(26, 1, 14, 1.85F, 1.08),
    REEF_BURST(18, 1, 12, 11, 1.18),
    ASTROLABE(16, 1, 12, 4.35F, 1),
    COMPASS(22, 1, 15, 17, 1.12),
    METEORS(30, 1, 17, 2.15F, 1.24),
    MERIDIAN(24, 46, 16, 15, 1.15),
    ECLIPSE(30, 1, 23, 13, 1.48),
    MAW(15, 1, 14, 5.2F, 1.08),
    BREACH(24, 14, 22, 13, 1.26),
    DIRGE(24, 30, 18, 16, 1.15),
    RIBS(24, 29, 15, 14, 1.2),
    REQUIEM(30, 1, 21, 2.6F, 1.55);

    private static final TideMove[] ALL = values();
    public final int wind, duration, recovery;
    public final float reach;
    final double damage;

    TideMove(int wind, int duration, int recovery, float reach, double damage) {
        this.wind = wind;
        this.duration = duration;
        this.recovery = recovery;
        this.reach = reach;
        this.damage = damage;
    }

    static TideMove byId(int id) { return ALL[id]; }
    public int end() { return wind + duration + recovery; }
    public boolean dash() { return this == BOARD || this == BREACH; }
    public boolean wave() { return this == TOLL || this == RETURN_TOLL || this == DIRGE; }
    public boolean active(float t) { return t >= wind && t < wind + duration; }

    public enum Form { DISC, RING, SWEEP, LANE }

    public record Zone(Form shape, Vec3 center, Vec3 front, float reach, float width) {
        public boolean contains(Vec3 point) {
            Vec3 delta = point.subtract(center);
            double along = delta.dot(front);
            if (shape == Form.LANE) {
                return along >= 0 && along <= reach && Math.abs(delta.x * front.z - delta.z * front.x) <= width;
            }
            double range = delta.horizontalDistance();
            return switch (shape) {
                case DISC -> range <= reach;
                case RING -> range <= reach + width && range >= reach - width;
                case SWEEP -> range <= reach && (range < 0.25 || along >= range * Mth.cos(width));
                default -> false;
            };
        }
    }

    public void zones(Vec3 origin, Vec3 forward, Vec3 mark, float tick, int phase, Consumer<Zone> emit) {
        Vec3 side = new Vec3(forward.z, 0, -forward.x);
        float u = Mth.clamp((tick - wind) / Math.max(1, duration - 1), 0, 1);
        switch (this) {
            case SABER, HAMMER, CLAWS, ASTROLABE, MAW -> {
                float width = switch (this) {
                    case SABER -> 1.32F;
                    case CLAWS -> 1.58F;
                    case MAW -> 1.21F;
                    case HAMMER -> 0.98F;
                    default -> 1.65F;
                };
                emit.accept(new Zone(Form.SWEEP, origin, forward, reach, width));
            }
            case BOARD, BREACH -> emit.accept(new Zone(Form.LANE, origin, forward, reach, this == BOARD ? 1.05F : 1.83F));
            case BROADSIDE, METEORS, CORAL, REQUIEM -> {
                emit.accept(new Zone(Form.DISC, mark, forward, reach, 0));
                Vec3 axis = this == CORAL ? forward : side;
                for (int sign : new int[]{-1, 1}) {
                    emit.accept(new Zone(Form.DISC, mark.add(axis.scale(sign * reach * 1.9)), forward, reach, 0));
                    if (this == REQUIEM || this == METEORS && phase >= 3) {
                        emit.accept(new Zone(Form.DISC, mark.add(forward.scale(sign * reach * 1.9)), forward, reach, 0));
                    }
                }
            }
            case TOLL, DIRGE, RETURN_TOLL -> {
                float size = Mth.lerp(this == RETURN_TOLL ? 1 - u : u, 0.62F, reach);
                emit.accept(new Zone(Form.RING, origin, forward, size, 0.54F));
            }
            case ECLIPSE -> emit.accept(new Zone(Form.RING, origin, forward, (reach + 3.6F) / 2, (reach - 3.6F) / 2));
            case RIBS, SHEAR -> {
                double offset = this == RIBS ? 6.4 - 5.7 * u : 2.1;
                Vec3 center = this == RIBS ? mark.subtract(forward.scale(reach / 2)) : origin;
                for (int sign : new int[]{-1, 1}) {
                    emit.accept(new Zone(Form.LANE, center.add(side.scale(sign * offset)), forward, reach, 0.84F));
                }
            }
            case CLAPPER, CROSSCUT, COMPASS, MERIDIAN, REEF_BURST -> {
                int blades = switch (this) {
                    case CLAPPER -> 1;
                    case CROSSCUT -> 2;
                    case MERIDIAN -> phase == 3 ? 4 : 3;
                    case REEF_BURST -> 6;
                    default -> phase == 3 ? 8 : 4;
                };
                for (int i = 0; i < blades; i++) {
                    float angle = this == CROSSCUT ? (i == 0 ? -0.29F : 0.29F) : i * Mth.TWO_PI / blades;
                    if (this == MERIDIAN) angle += u * 1.35F;
                    emit.accept(new Zone(Form.LANE, origin, forward.yRot(angle), reach, this == CLAPPER ? 1.32F : 0.76F));
                }
            }
            default -> {}
        }
    }
}
