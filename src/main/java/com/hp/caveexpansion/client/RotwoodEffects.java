package com.hp.caveexpansion.client;

import com.hp.caveexpansion.AmberMotion;
import com.hp.caveexpansion.entity.AetherAxe;
import com.hp.caveexpansion.entity.RotwoodBeetle;
import com.hp.caveexpansion.entity.RotwoodPulse;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import org.joml.Matrix4f;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.entity.RotwoodBeetle.*;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class RotwoodEffects {
    private static final Set<RotwoodBeetle> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<RotwoodPulse> PULSES = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<AetherAxe> AXES = Collections.newSetFromMap(new WeakHashMap<>());
    private static final List<Impact> IMPACTS = new ArrayList<>();
    private static final Vec3 FORWARD = new Vec3(0, 0, 1);
    private record Impact(Level level, Vec3 point, long start, boolean bite) {}
    private static final RenderType WOOD = material("rotwood_bark", "rotwood_beetle");
    private static final RenderType AMBER = material("aether_axe", "aether_mandible");

    private static RenderType material(String name, String texture) {
        var atlas = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/effect/" + texture + ".png");
        return RenderType.create(name, DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 65536, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(atlas, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL).setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));
    }

    private record Tile(int x, int y, int w, int h, int width, int height) {
        Tile(int x, int y, int w, int h) { this(x, y, w, h, 128, 128); }
    }
    private static final Tile EDGE = new Tile(0, 0, 64, 16, 64, 32),
            SHARD = new Tile(0, 16, 16, 16, 64, 32), FLASH = new Tile(16, 16, 32, 16, 64, 32),
            SPARK = new Tile(48, 16, 16, 16, 64, 32);
    private static final Tile STUMP = new Tile(80, 0, 48, 48), THORN = new Tile(0, 0, 48, 80),
            TUSK = new Tile(48, 0, 32, 80), TRACK = new Tile(80, 48, 48, 32),
            SAW = new Tile(0, 80, 96, 32), LEAF = new Tile(96, 80, 32, 32),
            SAP = new Tile(0, 112, 64, 16), CHIP = new Tile(64, 112, 32, 16), GLINT = new Tile(96, 112, 32, 16);
    private final Matrix4f pose;
    private final VertexConsumer out;
    private final Vec3 origin, front, across;

    private RotwoodEffects(Matrix4f pose, VertexConsumer out, Vec3 origin, Vec3 front) {
        this.pose = pose;
        this.out = out;
        this.origin = origin;
        this.front = front;
        this.across = side(front);
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof RotwoodBeetle beetle) ACTIVE.add(beetle);
        if (event.getLevel().isClientSide && event.getEntity() instanceof RotwoodPulse pulse) PULSES.add(pulse);
        if (event.getLevel().isClientSide && event.getEntity() instanceof AetherAxe axe) AXES.add(axe);
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof RotwoodBeetle beetle) ACTIVE.remove(beetle);
        if (event.getLevel().isClientSide && event.getEntity() instanceof RotwoodPulse pulse) PULSES.remove(pulse);
        if (event.getLevel().isClientSide && event.getEntity() instanceof AetherAxe axe) AXES.remove(axe);
    }

    public static void impact(Level level, AmberMotion.AxeImpact hit) {
        if (IMPACTS.size() >= 64) IMPACTS.remove(0);
        IMPACTS.add(new Impact(level, new Vec3(hit.x(), hit.y(), hit.z()), level.getGameTime(), hit.bite()));
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if (IMPACTS.isEmpty()) return;
        var level = Minecraft.getInstance().level;
        IMPACTS.removeIf(hit -> hit.level != level || level.getGameTime() - hit.start >= 14);
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES
                || ACTIVE.isEmpty() && PULSES.isEmpty() && AXES.isEmpty() && IMPACTS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buffers = mc.renderBuffers().bufferSource();
        for (var beetle : ACTIVE) {
            if (beetle.level() != mc.level || !beetle.isAlive() || beetle.isNoAi()
                    || beetle.distanceToSqr(eye) > 40 * 40) continue;
            byte action = beetle.action();
            float bite = beetle.biteTime(partial);
            if (action == GNAW || action == IDLE && bite <= 0) continue;
            Vec3 dir = action == IDLE ? Vec3.directionFromRotation(0, beetle.getYRot()) : beetle.attackDirection();
            var fx = new RotwoodEffects(event.getPoseStack().last().pose(), buffers.getBuffer(WOOD),
                    beetle.getPosition(partial).subtract(eye).add(0, 0.055, 0), dir);
            float t = beetle.animationTime(partial);
            switch (action) {
                case CLAMP -> fx.clamp(t);
                case SPIN -> fx.spin(t);
                case ROOT -> fx.roots(t, beetle.rootCount());
                case BRACE, RUSH -> fx.charge(t, action == RUSH);
                case STUN, REST -> fx.burst(fx.origin.add(dir.scale(1.05)), t, action == STUN ? 1.25F : 0.78F);
                case IDLE -> fx.burst(fx.origin.add(dir.scale(1.45)), bite - 4, 0.52F);
            }
        }
        for (var pulse : PULSES) {
            if (pulse.level() != mc.level || pulse.isRemoved() || pulse.distanceToSqr(eye) > 40 * 40) continue;
            var fx = new RotwoodEffects(event.getPoseStack().last().pose(), buffers.getBuffer(WOOD),
                    pulse.position().subtract(eye).add(0, 0.055, 0), pulse.direction());
            float elapsed = pulse.age(partial) - 1;
            if (pulse.roots() == 0) fx.spin(WHIRL + elapsed);
            else fx.roots(SPLIT + elapsed, pulse.roots());
        }
        if (IMPACTS.isEmpty() && AXES.isEmpty()) {
            buffers.endBatch(WOOD);
            return;
        }
        var poseStack = event.getPoseStack();
        Vec3 right = new Vec3(event.getCamera().getLeftVector()).scale(-1);
        Vec3 up = new Vec3(event.getCamera().getUpVector());
        for (var hit : IMPACTS) {
            if (hit.level != mc.level || hit.point.distanceToSqr(eye) > 64 * 64) continue;
            float age = hit.level.getGameTime() - hit.start + partial;
            var fx = new RotwoodEffects(poseStack.last().pose(), buffers.getBuffer(WOOD),
                    hit.point.subtract(eye), FORWARD);
            if (hit.bite) fx.snap(age, right, up);
            fx.woodChips(fx.origin, hit.bite ? age - 2 : age, hit.bite ? 0.78F : 0.36F);
        }
        buffers.endBatch(WOOD);
        for (var axe : AXES) {
            if (axe.level() != mc.level || axe.isRemoved() || axe.distanceToSqr(eye) > 64 * 64) continue;
            Vec3 at = axe.getPosition(partial).subtract(eye);
            poseStack.pushPose();
            poseStack.translate(at.x, at.y, at.z);
            AetherAxeRenderer.orient(poseStack, axe, partial);
            var fx = new RotwoodEffects(poseStack.last().pose(), buffers.getBuffer(AMBER), Vec3.ZERO, FORWARD);
            fx.bladeArc(0.52F);
            fx.bladeArc(Mth.PI - 0.52F);
            poseStack.popPose();
        }
        for (var hit : IMPACTS) {
            if (hit.level != mc.level || hit.point.distanceToSqr(eye) > 64 * 64) continue;
            var fx = new RotwoodEffects(poseStack.last().pose(), buffers.getBuffer(AMBER),
                    hit.point.subtract(eye), FORWARD);
            fx.splinters(hit.level.getGameTime() - hit.start + partial, right, up, hit.bite);
        }
        buffers.endBatch(AMBER);
    }

    private static float unit(float x) {
        return Mth.clamp(x, 0, 1);
    }

    private void vertex(Tile tile, Vec3 at, float u, float v, float alpha) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z)
                .setUv((tile.x + 0.5F + u * (tile.w - 1)) / tile.width, (tile.y + 0.5F + v * (tile.h - 1)) / tile.height)
                .setColor(255, 255, 255, (int) (unit(alpha) * 255)).setLight(LightTexture.FULL_BRIGHT);
    }

    private void quad(Tile tile, Vec3 center, Vec3 across, Vec3 up, float alpha) {
        if (alpha < 0.05F) return;
        Vec3 left = center.subtract(across), right = center.add(across);
        vertex(tile, left.add(up), 0, 0, alpha);
        vertex(tile, right.add(up), 1, 0, alpha);
        vertex(tile, right.subtract(up), 1, 1, alpha);
        vertex(tile, left.subtract(up), 0, 1, alpha);
    }

    private static Vec3 side(Vec3 dir) {
        return new Vec3(dir.z, 0, -dir.x);
    }

    // 斧头在局部平面顺时针旋转，两道锯齿纹沿各自刃口反向收尖。
    private void bladeArc(float start) {
        Vec3 edge = null, inner = null;
        for (int i = 0; i <= 12; i++) {
            float f = i / 12F;
            float angle = start + 1.82F * f;
            Vec3 radial = new Vec3(Mth.cos(angle), Mth.sin(angle), 0);
            Vec3 outer = radial.scale(0.60 - 0.05 * f).add(0, 0, -0.012);
            Vec3 next = radial.scale(0.39 + 0.145 * f).add(0, 0, -0.012);
            if (i > 0) {
                float prev = (i - 1) / 12F;
                vertex(EDGE, edge, prev, 0, 1 - prev);
                vertex(EDGE, outer, f, 0, 1 - f);
                vertex(EDGE, next, f, 1, 1 - f);
                vertex(EDGE, inner, prev, 1, 1 - prev);
            }
            edge = outer;
            inner = next;
        }
    }

    private void snap(float age, Vec3 right, Vec3 up) {
        if (age >= 7) return;
        float close = unit(age / 2.5F);
        float gap = 0.18F + 0.64F * (1 - close) * (1 - close);
        for (int s = -1; s <= 1; s += 2) {
            Vec3 at = origin.add(right.scale(s * gap));
            Vec3 blade = up.scale(0.83 + 0.16 * close).add(right.scale(-s * 0.22 * close));
            quad(TUSK, at, right.scale(-0.40 * s), blade, unit((7 - age) / 4));
        }
    }

    private void splinters(float age, Vec3 right, Vec3 up, boolean bite) {
        double size = bite ? 1 : 0.42;
        // 先收颚再迸出晶屑，撞墙时只保留短促的碎晶和木屑。
        float delay = bite ? 2 : 0;
        if (age < delay + 4) {
            float flash = unit(1 - (age - delay) / 4) * (bite ? unit((age - 0.5F) / 1.5F) : 1);
            quad(FLASH, origin, right.scale(1.07 * size * flash), up.scale(0.53 * size * flash), flash);
        }
        if (age < delay || age >= delay + 10) return;
        float f = (age - delay) / 10;
        for (int i = 0; i < (bite ? 7 : 3); i++) {
            float angle = 2.4F * i + 0.33F;
            Vec3 dir = right.scale(Mth.cos(angle)).add(up.scale(Mth.sin(angle)));
            Vec3 tangent = up.scale(Mth.cos(angle)).subtract(right.scale(Mth.sin(angle)));
            Vec3 at = origin.add(dir.scale(size * (0.24 + (1.45 + 0.24 * (i % 3)) * f * (2 - f))))
                    .add(0, -0.48 * f * f, 0);
            quad(i % 2 == 0 ? SHARD : SPARK, at, tangent.scale(size * 0.13), dir.scale(size * 0.23), 1 - f * f);
        }
    }

    private void disc(Vec3 center, float radius, float alpha) {
        quad(STUMP, center, across.scale(radius), front.scale(radius), alpha);
    }

    private void burst(Vec3 at, float age, float size) {
        woodChips(at, age, size);
        if (age >= 0 && age < 5) quad(GLINT, at.add(0, 0.53, 0), across.scale(size * 1.35), new Vec3(0, size, 0), 1 - age / 5);
    }

    // 碎木沿抛物线飞散，叶片翻面后飘落，不创建额外实体。
    private void woodChips(Vec3 at, float age, float size) {
        if (age < 0 || age >= 12) return;
        float f = age / 12;
        for (int i = 0; i < 10; i++) {
            Vec3 dir = front.yRot(2.4F * i);
            double h = size * (0.4 + (3.2 + i % 4) * f - 5.6 * f * f);
            if (h <= 0) continue;
            Vec3 pos = at.add(dir.scale(size * (0.12 + f * (1.25 + i % 3 * 0.38)))).add(0, h, 0);
            Vec3 longAxis = side(dir).scale(size * 0.24).add(0, Mth.sin(age * 0.8F + i) * 0.21 * size, 0);
            quad(i % 3 == 0 ? LEAF : CHIP, pos, longAxis, dir.scale(0.065).add(0, 0.13 * size, 0), unit(1.7F - f * 1.7F));
        }
    }

    private void clamp(float t) {
        float dt = t - SNAP, angle = JAW_ANGLE * Mth.DEG_TO_RAD;
        if (dt < 0) {
            float v = 0.45F + 0.5F * unit(t / SNAP);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 dir = front.yRot(s * angle);
                quad(SAP, origin.add(dir.scale(JAW_REACH / 2)), dir.scale(JAW_REACH / 2), side(dir).scale(0.25), v);
            }
            ribbon(origin, JAW_REACH, -angle, angle, 0.26F, 0, v, false);
        }
        if (dt >= -10 && dt < 7) {
            float close = unit((dt + 3) / 3);
            float amount = unit((dt + 10) / 6) * unit(1 - dt / 7);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 dir = front.yRot(s * (angle * (1 - close) + 0.07F));
                Vec3 at = origin.add(dir.scale(1.65 + close * 0.69)).add(0, 0.52 + close * 0.26, 0);
                Vec3 length = dir.scale(1.15).add(0, 0.3, 0);
                quad(TUSK, at, side(dir).scale(-0.62 * s).add(0, 0.44 * s, 0), length, amount);
                quad(TUSK, at, side(dir).scale(-0.47 * s), new Vec3(0, 0.81, 0), amount * 0.92F);
            }
            burst(origin.add(front.scale(2.65)), dt, 1.02F);
        }
    }

    // 沿甲壳展开的方向铺锯齿带。内层跟随背甲，外层标出判定边界。
    private void ribbon(Vec3 at, float radius, float start, float end, float height, float tilt, float alpha, boolean flat) {
        if (alpha <= 0.04F) return;
        Vec3 previous = null, edge = null;
        for (int j = 0; j <= 24; j++) {
            float f = j / 24F;
            Vec3 dir = front.yRot(Mth.lerp(f, start, end));
            Vec3 p = at.add(dir.scale(radius)).add(0, tilt * (f - 0.5), 0);
            Vec3 q = flat ? p.subtract(dir.scale(height)) : p.add(0, height, 0);
            if (j > 0) {
                vertex(SAW, edge, (j - 1) / 24F, 0, alpha);
                vertex(SAW, q, f, 0, alpha);
                vertex(SAW, p, f, 1, alpha);
                vertex(SAW, previous, (j - 1) / 24F, 1, alpha);
            }
            previous = p;
            edge = q;
        }
    }

    private void spin(float t) {
        float dt = t - WHIRL;
        float phase = -RotwoodBeetleModel.spinDegrees(t) * Mth.DEG_TO_RAD;
        float strength = unit((dt + 5) / 4) * unit((12 - dt) / 8);
        if (dt < 0) {
            for (int i = 0; i < 4; i++) {
                float a = i * (Mth.PI / 2) + 0.06F * t;
                ribbon(origin, SPIN_REACH, a, a + 1.54F, 0.4F, 0, 0.81F, true);
            }
        }
        for (int i = 0; i < 2; i++) {
            float a = phase + i * Mth.PI;
            ribbon(origin.add(0, 0.42, 0), SPIN_REACH, a, a + 3.07F, 0.74F, 0.64F, strength, false);
            ribbon(origin.add(0, 0.26, 0), 2.26F, a - 0.3F, a + 2.16F, 0.56F, -0.36F, strength, true);
        }
        for (int i = 0; i < 14; i++) {
            Vec3 dir = front.yRot(phase + i * Mth.TWO_PI / 14);
            Vec3 pos = origin.add(dir.scale(1 + (1.7 + i % 3 * 0.36) * unit((dt + 6) / 9)))
                    .add(0, 0.88 + 0.56 * Mth.sin(i * 2.4F + t * 0.31F), 0);
            quad(LEAF, pos, side(dir).scale(0.25), dir.scale(0.12).add(0, 0.23, 0),
                    unit(t / 13) * unit((13 - dt) / 7));
        }
    }

    private void roots(float t, int count) {
        for (int index = 0; index < count; index++) {
            float dt = t - SPLIT - index * ROOT_INTERVAL;
            if (dt > 13) continue;
            Vec3 foot = origin.add(front.scale((index + 1) * ROOT_GAP)).add(0, 0.004 * index, 0);
            float glow = unit((t - index * 1.5F) / 7) * unit((12 - dt) / 8);
            disc(foot, ROOT_RADIUS * 1.05F, glow * (0.74F + 0.19F * Mth.sin(t * 0.58F - index)));
            if (dt < -2.5F) continue;
            float rise = unit((dt + 2.5F) / 3) * unit((13 - dt) / 7);
            for (int i = 0; i < 3; i++) {
                Vec3 outward = front.yRot(i * Mth.TWO_PI / 3 + index * 2.3F);
                Vec3 axis = outward.scale(0.28 * rise).add(0, (1.38 - i * 0.28) * rise, 0);
                Vec3 mid = foot.add(outward.scale(0.32)).add(axis);
                quad(THORN, mid, side(outward).scale(0.59), axis, glow);
                quad(THORN, mid, outward.scale(0.52), axis, glow);
            }
            burst(foot, dt, 0.82F);
        }
    }

    private void charge(float t, boolean rush) {
        if (!rush) {
            for (int j = 0; j < 7; j++) {
                Vec3 point = origin.add(front.scale(1.25 + 1.5 * j));
                quad(TRACK, point, across.scale(0.92), front.scale(0.75),
                        unit((t - j) / 5) * (0.51F + 0.33F * Mth.cos(t * 0.68F - j)));
            }
        }
        for (int s = -1; s <= 1; s += 2) {
            Vec3 edge = origin.add(across.scale(s * 0.84));
            if (rush) {
                for (int j = 0; j < 3; j++) {
                    Vec3 at = edge.add(front.scale(-1.32 - 0.34 * j)).add(0, 0.25 + j * 0.25, 0);
                    quad(SAP, at, front.scale(2.18 - 0.19 * j), new Vec3(0, 0.24, 0), 0.88F);
                }
                burst(edge.add(front.scale(-0.86)), (t + (s + 1) * 2) % 8, 0.63F);
            } else {
                Vec3 at = edge.add(front.scale(1.06)).add(0, 0.28, 0);
                quad(GLINT, at, across.scale(0.46), new Vec3(0, 0.34, 0), unit((t - 9) / 10));
            }
        }
    }
}
