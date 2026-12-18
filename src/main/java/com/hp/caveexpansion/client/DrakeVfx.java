package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.DrakeSkill;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.hp.hpslib.render.vfx.HpsVfxGeometry;

import static com.hp.caveexpansion.entity.DrakeSkill.*;

final class DrakeVfx {
    private record Tile(int x, int y, int w, int h) {}
    private static final Tile SEAL = new Tile(0, 0, 48, 48), SPIKE = new Tile(48, 0, 24, 48),
            METEOR = new Tile(72, 0, 32, 48), FANG = new Tile(104, 0, 24, 32),
            CHIP = new Tile(104, 32, 12, 16), SPARK = new Tile(116, 32, 12, 16),
            EDGE = new Tile(0, 48, 96, 24), BURST = new Tile(96, 48, 32, 32),
            RAY = new Tile(0, 72, 96, 24), CRACK = new Tile(0, 96, 48, 32),
            STAR = new Tile(48, 96, 32, 32), ARROW = new Tile(80, 96, 16, 32),
            BOLT = new Tile(96, 80, 32, 48);
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private final PoseStack.Pose pose;
    private final VertexConsumer vertices;
    private final Vec3 origin, forward, side;

    DrakeVfx(PoseStack.Pose pose, VertexConsumer vertices, Vec3 origin, Vec3 forward) {
        this.pose = pose;
        this.vertices = vertices;
        this.origin = origin;
        this.forward = forward;
        this.side = new Vec3(forward.z, 0, -forward.x);
    }

    void draw(DrakeSkill move, float t, int mask, float reach, Vec3 mark) {
        float age = t - move.hit;
        switch (move) {
            case BITE -> bite(age);
            case SWEEP -> sweep(t, age);
            case SPIRES -> spires(age, mask);
            case BREATH -> breath(age, reach);
            case STARFALL -> starfall(age, mask, mark);
        }
    }

    private void strip(Tile tile, Vec3 a, Vec3 b, Vec3 c, Vec3 d, float from, float to, float alpha) {
        if (alpha < 0.04F) return;
        float left = tile.x + 0.25F, width = tile.w - 0.5F;
        float u0 = (left + width * from) / 128F, v0 = (tile.y + 0.25F) / 128F;
        float u1 = (left + width * to) / 128F, v1 = (tile.y + tile.h - 0.25F) / 128F;
        int argb = HpsVfxGeometry.argb(0xffffff, alpha);
        vertex(a, u0, v0, argb);
        vertex(b, u1, v0, argb);
        vertex(c, u1, v1, argb);
        vertex(d, u0, v1, argb);
    }

    private void vertex(Vec3 at, float u, float v, int argb) {
        // 1.20.1 的粒子缓冲区按顺序接收位置、贴图坐标、颜色和光照。
        vertices.vertex(pose.pose(), (float) at.x, (float) at.y, (float) at.z)
                .uv(u, v).color(argb).uv2(HpsVfxGeometry.FULL_BRIGHT).endVertex();
    }

    private void quad(Tile tile, Vec3 center, Vec3 x, Vec3 y, float alpha) {
        Vec3 l = center.subtract(x), r = center.add(x);
        strip(tile, l.add(y), r.add(y), r.subtract(y), l.subtract(y), 0, 1, alpha);
    }

    private void flash(Tile tile, Vec3 at, double size, float alpha) {
        if (alpha <= 0 || size <= 0) return;
        Vec3 rise = UP.scale(size);
        quad(tile, at, side.scale(size), rise, alpha);
        quad(tile, at, forward.scale(size), rise, alpha);
    }

    private void shards(Vec3 at, float age, double size, int count) {
        if (age < 0 || age > 8) return;
        float u = age / 8, fade = 1 - u * u;
        for (int i = 0; i < count; i++) {
            Vec3 radial = side.yRot(i * 2.4F);
            Vec3 offset = radial.scale(size * (0.25 + u * (1.35 + i % 3 * 0.38)));
            double rise = size * (0.2 + u * (3.35 + i % 4 * 0.55) - 3.5 * u * u);
            Vec3 atChip = at.add(offset).add(0, rise, 0);
            Vec3 x = side.yRot(i + u * 3).scale(size * fade * 0.17);
            Vec3 y = radial.scale(u * 0.23).add(0, 0.26 - 0.3 * u, 0).scale(size * fade);
            quad(i % 3 == 0 ? SPARK : CHIP, atChip, x, y, fade);
        }
    }

    private void bite(float age) {
        Vec3 at = origin.add(forward.scale(3.55)).add(0, 0.96, 0);
        if (age < 0) {
            for (int i = -2; i <= 2; i++) {
                float turn = i * 0.39F;
                Vec3 dir = forward.yRot(turn);
                quad(ARROW, origin.add(dir.scale(BITE_REACH - 0.42)), side.yRot(turn).scale(0.27),
                        dir.scale(0.41), ramp(age, -7, -4));
            }
        }
        float close = ramp(age, -2, 0);
        float fade = ramp(age, -5, -2) * (1 - ramp(age, 0, 2.5F));
        Vec3 mouth = at.subtract(forward.scale(1.05 * (1 - close))).add(0, 1.15 * (1 - close), 0);
        for (int i = -1; i <= 1; i += 2) {
            Vec3 fang = mouth.add(side.scale(i * (0.53 + 0.12 * close)));
            Vec3 width = forward.scale(0.24).add(side.scale(-0.16 * i));
            Vec3 height = UP.scale(0.49).add(side.scale(0.09 * i));
            double gap = 0.78 - close * 0.64;
            quad(FANG, fang.add(0, gap, 0), width, height, fade);
            quad(FANG, fang.add(0, -gap, 0), width, height.scale(-0.82), fade);
        }
        if (age < 0) return;
        flash(BURST, at, 1.05 - age * 0.17, 1 - ramp(age, 0, 4));
        shards(at, age, 0.72, 9);
    }

    private void sweep(float t, float age) {
        if (age < 0) {
            float a = ramp(t, 0, 5);
            for (int i = 0; i < 12; i++) {
                float angle = i * Mth.PI / 6 - t * 0.03F;
                Vec3 dir = forward.yRot(angle);
                quad(ARROW, origin.add(dir.scale(TAIL_REACH - 0.58)), side.yRot(angle).scale(0.28),
                        dir.scale(0.56), a * 0.92F);
            }
            return;
        }
        float fade = 1 - ramp(age, SPIN_TICKS, SPIN_TICKS + 4);
        if (fade == 0) return;
        float end = spin(t) * Mth.DEG_TO_RAD;
        float sweep = ramp(age, 0, 3) * 4.2F;
        Vec3 center = origin.add(0, 0.6, 0);
        for (int i = 0; i < 24; i++) {
            float u = i / 24F, v = (i + 1) / 24F;
            Vec3 a = forward.yRot(sweep * (1 - u) - end).scale(-1);
            Vec3 b = forward.yRot(sweep * (1 - v) - end).scale(-1);
            Vec3 outerA = center.add(a.scale(TAIL_REACH)), outerB = center.add(b.scale(TAIL_REACH));
            strip(EDGE, outerA, outerB, center.add(b.scale(2.6)), center.add(a.scale(2.6)), u, v, fade);
            strip(EDGE, outerA.add(0, 0.44, 0), outerB.add(0, 0.44, 0),
                    outerB.add(0, -0.56, 0), outerA.add(0, -0.56, 0), u, v, 0.78F * fade);
        }
        flash(STAR, center.subtract(forward.yRot(-end).scale(5.25)), 0.86, fade);
    }

    private void spires(float age, int mask) {
        for (int row = 0; row < ROWS; row++) {
            float a = age - 2 * row;
            if (a > 8.5F) continue;
            for (int lane = -1; lane <= 1; lane++) {
                if ((mask & spireBit(row, lane)) == 0) continue;
                Vec3 axis = spire(forward, row, lane);
                Vec3 at = origin.add(axis);
                Vec3 dir = axis.normalize();
                Vec3 width = side.yRot(28 * lane * Mth.DEG_TO_RAD);
                if (a < 0) {
                    quad(CRACK, at, dir.scale(1.18), width.scale(SPIRE_RADIUS), ramp(a, -13, -5));
                    continue;
                }
                // 晶簇破土后保持刚性切面高度，末段崩裂为飞散晶屑，避免像橡胶一样缩回地面。
                float fade = 1 - ramp(a, 5.2F, 8.5F);
                float erupt = 1 - (float) Math.pow(1 - ramp(a, 0, 1.6F), 3);
                quad(CRACK, at, dir.scale(1.22), width.scale(SPIRE_RADIUS * 1.04), fade * 0.92F);
                if (a < 5.5F) {
                    float ring = (0.58F + 0.34F * ramp(a, 0, 2.2F)) * (float) SPIRE_RADIUS;
                    quad(SEAL, at.add(0, 0.02, 0), dir.scale(ring), width.scale(ring), (1 - ramp(a, 1.5F, 5.5F)) * 0.82F);
                }
                double height = (2.75 + row * 0.20) * (0.28 + 0.72 * erupt);
                Vec3 rise = UP.scale(height / 2).add(dir.scale(height * 0.11));
                Vec3 center = at.add(rise);
                Vec3 diagA = dir.scale(0.7071).add(width.scale(0.7071));
                Vec3 diagB = dir.scale(0.7071).subtract(width.scale(0.7071));
                quad(SPIKE, center, diagA.scale(0.88), rise, fade);
                quad(SPIKE, center, diagB.scale(0.88), rise, fade);
                Vec3 subRise = rise.scale(0.56).add(width.scale(0.32 * (lane == 0 ? 1 : lane)));
                quad(SPIKE, at.add(subRise), width.scale(0.56), subRise, fade * 0.95F);
                flash(BURST, at.add(0, 0.38, 0), 1.05, 1 - ramp(a, 0, 3));
                shards(at, a, 0.65, 5);
                if (a >= 5.0F) {
                    shards(at.add(0, height * 0.42, 0), a - 5.0F, 0.72, 5);
                }
            }
        }
    }

    private void breath(float age, float reach) {
        if (age < 0) {
            // 蓄力阶段聚能核心跟随龙首后仰吸气与前探喷吐同步位移。
            float pullBack = 1 - (float) Math.pow(1 - ramp(age, -15, -3.5F), 2);
            float snapFwd = 1 - (float) Math.pow(1 - ramp(age, -2.5F, 0), 3);
            double muzzleFwd = Mth.lerp(snapFwd, Mth.lerp(pullBack, 3.02, 2.34), 3.36);
            double muzzleY = Mth.lerp(snapFwd, Mth.lerp(pullBack, BEAM_HEIGHT - 0.055, 1.76), 1.18);
            Vec3 muzzle = origin.add(forward.scale(muzzleFwd)).add(0, muzzleY, 0);
            float power = ramp(age, -15, -2);
            for (int i = 0; i < 2; i++) {
                Vec3 edge = origin.add(side.scale((2 * i - 1) * BEAM_RADIUS));
                int count = Math.max(1, (int) Math.ceil((reach - BEAM_START) / 1.8));
                double gap = (reach - BEAM_START) / count;
                for (int j = 0; j < count; j++) {
                    quad(ARROW, edge.add(forward.scale(BEAM_START + (j + 0.5) * gap)), side.scale(0.32),
                            forward.scale(gap * 0.46), Math.min(1, power * 2 - j / (float) count));
                }
            }
            flash(STAR, muzzle, 0.22 + power * 0.88, power);
            for (int i = 0; i < 5; i++) {
                float angle = i * Mth.PI * 0.4F + age * 0.28F;
                Vec3 dir = side.scale(Mth.cos(angle)).add(UP.scale(Mth.sin(angle)));
                quad(CHIP, muzzle.add(dir.scale(1.85 - 1.28 * power)), forward.scale(0.24), dir.scale(0.48), power);
            }
            return;
        }
        float fade = 1 - ramp(age, 4, 9);
        if (fade <= 0) return;
        float kick = (1 - (float) Math.pow(1 - ramp(age, 0, 1.4F), 3)) * (1 - ramp(age, 2.2F, 7.0F));
        Vec3 muzzle = origin.add(forward.scale(3.36 - 0.24 * kick)).add(0, 1.18 + 0.05 * kick, 0);
        Vec3 end = origin.add(forward.scale(reach)).add(0, 1.18, 0);
        Vec3 middle = muzzle.lerp(end, 0.5), half = end.subtract(muzzle).scale(0.5);
        for (int i = 0; i < 3; i++) {
            float angle = age * 0.31F + i * Mth.PI / 3;
            Vec3 radius = side.scale(Mth.sin(angle)).add(UP.scale(Mth.cos(angle)));
            quad(RAY, middle, half, radius.scale(BEAM_RADIUS * fade), fade);
        }
        for (int i = 0; i < 3; i++) {
            float u = (i + age * 0.39F) % 3 / 3;
            double radius = (1.25 - u * 0.42) * fade;
            quad(STAR, muzzle.lerp(end, u), side.scale(radius), UP.scale(radius), fade * 0.85F);
        }
        flash(BURST, muzzle, (0.84 + 0.46 * (1 - ramp(age, 0, 2))) * fade, fade);
        flash(BURST, end, 1.9 * fade, fade);
        shards(end, age, 1.2, 11);
    }

    private void starfall(float age, int mask, Vec3 mark) {
        for (int i = 0; i < 5; i++) {
            if ((mask & (1 << i)) == 0) continue;
            float a = age - (i == 0 ? 0 : FALL_DELAY);
            Vec3 at = origin.add(star(mark, forward, i));
            double r = starRadius(i);
            if (a < 0) {
                float power = ramp(a, -19, -10);
                float turn = Math.min(a + 5, 0) * 0.065F;
                quad(SEAL, at, side.yRot(turn).scale(r), forward.yRot(turn).scale(r), power);
                float fall = ramp(a, -5, 0);
                Vec3 point = at.add(0, 6 * (1 - fall * fall), 0);
                Vec3 center = point.add(0, r * 0.75, 0);
                quad(METEOR, center, side.scale(r * 0.55), UP.scale(r * 0.75), power);
                quad(METEOR, center, forward.scale(r * 0.55), UP.scale(r * 0.75), power);
                flash(STAR, point, r * 0.45, power);
            } else {
                float fade = 1 - ramp(a, 1.5F, 7.5F);
                if (fade == 0) continue;
                float erupt = 1 - (float) Math.pow(1 - ramp(a, 0, 1.5F), 3);
                Vec3 center = at.add(0, 2.75, 0);
                double colW = r * (0.68 + 0.24 * (1 - ramp(a, 0, 4)));
                quad(BOLT, center, side.scale(colW), UP.scale(2.75), fade);
                quad(BOLT, center, forward.scale(colW), UP.scale(2.75), fade);
                quad(SEAL, at.add(0, 0.02, 0), side.scale(r * 1.06), forward.scale(r * 1.06), fade);
                for (int k = 0; k < 4; k++) {
                    Vec3 radial = forward.yRot((k * 0.5F + 0.25F) * Mth.PI);
                    Vec3 tangent = new Vec3(radial.z, 0, -radial.x);
                    Vec3 crownBase = at.add(radial.scale(r * 0.58));
                    Vec3 crownRise = UP.scale(0.76 * erupt).add(radial.scale(0.28 * erupt));
                    quad(SPIKE, crownBase.add(crownRise), tangent.scale(0.48), crownRise, fade);
                }
                flash(BURST, at.add(0, 0.82, 0), r * (1.35 - a * 0.08), fade);
                quad(STAR, at.add(0, 0.04, 0), side.scale(r * 0.88), forward.scale(r * 0.88), fade);
                shards(at, a, r * 0.76, 10);
            }
        }
    }
}
