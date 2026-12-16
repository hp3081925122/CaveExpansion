package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestBroodmother;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.mojang.logging.LogUtils;
import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import org.hp.hpslib.camera.HpsCameraShake;
import org.joml.Matrix4f;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.entity.ForestBroodmother.*;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class BroodEffects {
    private static final Set<ForestBroodmother> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Map<ForestBroodmother, Integer> LAST_CUE = new WeakHashMap<>();
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/effect/broodmother.png");

    // 主像素层保留暗紫虫甲描边与骨白丝缕，辉光层仅提亮刀锋与赤珀星核，两层均走粒子着色器兼容光影。
    private static final RenderType CHITIN = RenderType.create("brood_chitin_vfx", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 65536, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(ATLAS, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL).setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));

    private static final RenderType AMBER_GLOW = RenderType.create("brood_amber_glow", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 32768, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(ATLAS, false, false))
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL).setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));

    // 两层交错写入顶点。切换共享缓冲的渲染类型会提前提交前一层，辉光单独复用一块缓冲。
    private static final MultiBufferSource.BufferSource GLOW_BUFFERS =
            MultiBufferSource.immediate(new ByteBufferBuilder(32768));

    private record Tile(int x, int y, int w, int h) {}
    private static final Tile CREST_SEAL = new Tile(0, 0, 64, 64), TARGET_WEB = new Tile(64, 0, 64, 64),
            SCYTHE_ARC = new Tile(0, 64, 96, 32), SILK_STRAND = new Tile(96, 64, 32, 32),
            RAZOR_BLADE = new Tile(0, 96, 48, 32), CHITIN_SPIKE = new Tile(48, 96, 32, 32),
            STAR_COCOON = new Tile(80, 96, 24, 32), SPARK_SHARD = new Tile(104, 96, 24, 16),
            SHOCK_RIM = new Tile(104, 112, 24, 16);

    private final Matrix4f pose;
    private final VertexConsumer main;
    private final VertexConsumer glow;
    private final Vec3 origin;
    private final Vec3 front;
    private final Vec3 across;

    private BroodEffects(Matrix4f pose, VertexConsumer main, VertexConsumer glow, Vec3 origin, Vec3 front) {
        this.pose = pose;
        this.main = main;
        this.glow = glow;
        this.origin = origin;
        this.front = front;
        this.across = side(front);
    }

    static ForestBroodmother nearestMother(Entity target) {
        ForestBroodmother best = null;
        double bestDist = 24 * 24;
        for (var boss : ACTIVE) {
            if (boss.level() != target.level() || !boss.isAlive()) continue;
            double d = boss.distanceToSqr(target);
            if (d < bestDist) {
                bestDist = d;
                best = boss;
            }
        }
        return best;
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof ForestBroodmother boss) ACTIVE.add(boss);
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof ForestBroodmother boss) {
            ACTIVE.remove(boss);
            LAST_CUE.remove(boss);
        }
    }

    // 预警与爆发几何独立于实体视锥，背对巢母时脚下的靶印与震波仍然清晰可见。
    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var buffers = mc.renderBuffers().bufferSource();
        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (var boss : ACTIVE) {
            if (!boss.isAlive() || boss.level() != mc.level || boss.distanceToSqr(eye) > 52 * 52) continue;
            byte action = boss.action();
            float t = boss.elapsed(partial);
            triggerCameraCue(boss, action, t);
            if (action == IDLE) continue;
            Vec3 worldPos = boss.getPosition(partial);
            var fx = new BroodEffects(event.getPoseStack().last().pose(),
                    buffers.getBuffer(CHITIN), GLOW_BUFFERS.getBuffer(AMBER_GLOW),
                    worldPos.subtract(eye).add(0, 0.055, 0), boss.lane(0));
            switch (action) {
                case EMERGE -> fx.emerge(t);
                case SWEEP -> fx.sweep(t);
                case QUAKE -> fx.quake(t);
                case RAZOR -> fx.razor(boss, t);
                case FALL -> fx.fall(boss, eye, t);
                case MOLT -> fx.roarWave(t, true);
                case CALL -> fx.roarWave(t, false);
                case WEAVE -> fx.weave(t);
            }
        }
        buffers.endBatch(CHITIN);
        GLOW_BUFFERS.endBatch(AMBER_GLOW);
    }

    private static void triggerCameraCue(ForestBroodmother boss, byte action, float t) {
        if (action == IDLE) {
            LAST_CUE.remove(boss);
            return;
        }
        int stage = 0;
        if (action == EMERGE) stage = t >= 34 ? 2 : t >= 15 ? 1 : 0;
        else if (action == SWEEP && t >= STRIKE) stage = 1;
        else if (action == QUAKE && t >= SLAM) stage = 1;
        else if (action == RAZOR && t >= RELEASE) stage = 1;
        else if (action == FALL && t >= IMPACT) stage = 1;
        else if (action == MOLT && t >= 11) stage = 1;
        else if (action == CALL && t >= 11) stage = 1;
        if (stage == 0) return;

        int token = (action << 4) | stage;
        Integer prev = LAST_CUE.put(boss, token);
        if (prev != null && prev == token) return;
        if (action == MOLT) {
            LogUtils.getLogger().debug("[Cave Expansion] Rendering broodmother molt with separate glow buffer, entity={} phase={}",
                    boss.getId(), boss.phase());
        }

        Vec3 pos = boss.position();
        switch (action) {
            case EMERGE -> HpsCameraShake.shakeAt(pos, 22, stage == 2 ? 0.62F : 0.34F, stage == 2 ? 14 : 8);
            case SWEEP -> HpsCameraShake.shakeAt(pos, 15, 0.44F, 6);
            case QUAKE -> HpsCameraShake.shakeAt(pos, 25, 0.92F, 14);
            case RAZOR -> HpsCameraShake.shakeAt(pos, 18, 0.48F, 7);
            case FALL -> HpsCameraShake.shakeAt(boss.drop(0), 22, 0.88F, 13);
            case MOLT -> HpsCameraShake.shakeAt(pos, 24, 0.72F, 14);
            case CALL -> HpsCameraShake.shakeAt(pos, 18, 0.36F, 8);
        }
    }

    private static float unit(float x) {
        return Mth.clamp(x, 0, 1);
    }

    private static Vec3 side(Vec3 dir) {
        return new Vec3(dir.z, 0, -dir.x);
    }

    private void vertex(VertexConsumer target, Tile tile, Vec3 at, float u, float v, int rgb, float alpha) {
        int a = (int) (unit(alpha) * 255);
        target.addVertex(pose, (float) at.x, (float) at.y, (float) at.z)
                .setUv((tile.x + 0.35F + u * (tile.w - 0.7F)) / 128F, (tile.y + 0.35F + v * (tile.h - 0.7F)) / 128F)
                .setColor((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, a)
                .setLight(LightTexture.FULL_BRIGHT);
    }

    private void quad(VertexConsumer target, Tile tile, Vec3 center, Vec3 spanX, Vec3 spanY, int rgb, float alpha) {
        if (alpha < 0.04F) return;
        Vec3 left = center.subtract(spanX), right = center.add(spanX);
        vertex(target, tile, left.add(spanY), 0, 0, rgb, alpha);
        vertex(target, tile, right.add(spanY), 1, 0, rgb, alpha);
        vertex(target, tile, right.subtract(spanY), 1, 1, rgb, alpha);
        vertex(target, tile, left.subtract(spanY), 0, 1, rgb, alpha);
    }

    private void groundSeal(Tile tile, Vec3 center, float radius, float angle, int rgb, float alpha, float glowAlpha) {
        Vec3 span = front.yRot(angle).scale(radius);
        Vec3 perp = side(span);
        quad(main, tile, center, span, perp, rgb, alpha);
        if (glowAlpha > 0.04F) quad(glow, tile, center.add(0, 0.008, 0), span, perp, 0xFFB85C, glowAlpha);
    }

    // 立体双十字交叉尖刺或虫茧，无论从哪个水平视角看都饱满立体。
    private void crossPillar(Tile tile, Vec3 base, Vec3 dir, double width, double height, double lean,
                             int rgb, float alpha, float glowAlpha) {
        if (alpha < 0.04F || height <= 0.05) return;
        float proximity = 0.24F + 0.76F * unit((float) base.horizontalDistanceSqr() / 4.5F);
        float a = alpha * proximity;
        Vec3 axisUp = dir.scale(lean * 0.5).add(0, height * 0.5, 0);
        Vec3 mid = base.add(axisUp);
        Vec3 perp = side(dir);
        quad(main, tile, mid, perp.scale(width * 0.5), axisUp, rgb, a);
        quad(main, tile, mid, dir.scale(width * 0.46), axisUp, rgb, a * 0.92F);
        if (glowAlpha > 0.04F) {
            quad(glow, tile, mid, perp.scale(width * 0.42), axisUp, 0xFFAF48, glowAlpha * proximity);
        }
    }

    // 沿倾斜挥砍平面展开的宽幅三维新月弧面刀光（外弧炽白锋刃，内弧暗紫锯齿残影）。
    private void slashCrescent(Vec3 center, float outerR, float bandWidth, float startAng, float endAng,
                               float pitchTilt, float rollTilt, float alpha, float glowBoost) {
        if (alpha < 0.04F || outerR <= 0.1F) return;
        int segs = 24;
        float innerR = Math.max(0.25F, outerR - bandWidth);
        for (int i = 0; i < segs; i++) {
            float f0 = (float) i / segs, f1 = (float) (i + 1) / segs;
            Vec3 pOut0 = slashPoint(center, outerR, Mth.lerp(f0, startAng, endAng), pitchTilt, rollTilt);
            Vec3 pOut1 = slashPoint(center, outerR, Mth.lerp(f1, startAng, endAng), pitchTilt, rollTilt);
            Vec3 pIn0 = slashPoint(center, innerR, Mth.lerp(f0, startAng, endAng), pitchTilt * 0.65F, rollTilt * 0.65F);
            Vec3 pIn1 = slashPoint(center, innerR, Mth.lerp(f1, startAng, endAng), pitchTilt * 0.65F, rollTilt * 0.65F);
            vertex(main, SCYTHE_ARC, pOut0, f0, 0, 0xFFFFFF, alpha);
            vertex(main, SCYTHE_ARC, pOut1, f1, 0, 0xFFFFFF, alpha);
            vertex(main, SCYTHE_ARC, pIn1, f1, 1, 0xFFFFFF, alpha);
            vertex(main, SCYTHE_ARC, pIn0, f0, 1, 0xFFFFFF, alpha);
            if (glowBoost > 0.04F) {
                Vec3 gIn0 = pOut0.lerp(pIn0, 0.48);
                Vec3 gIn1 = pOut1.lerp(pIn1, 0.48);
                vertex(glow, SCYTHE_ARC, pOut0, f0, 0, 0xFFC258, glowBoost);
                vertex(glow, SCYTHE_ARC, pOut1, f1, 0, 0xFFC258, glowBoost);
                vertex(glow, SCYTHE_ARC, gIn1, f1, 0.48F, 0xFF7A28, glowBoost * 0.7F);
                vertex(glow, SCYTHE_ARC, gIn0, f0, 0.48F, 0xFF7A28, glowBoost * 0.7F);
            }
        }
    }

    private Vec3 slashPoint(Vec3 center, float r, float angle, float pitchTilt, float rollTilt) {
        Vec3 flat = front.yRot(angle).scale(r);
        double dy = Math.cos(angle) * pitchTilt * (r / REACH) + Math.sin(angle) * rollTilt * (r / REACH);
        return center.add(flat.x, dy, flat.z);
    }

    // 向外倾斜炸开的无缝像素锯齿皇冠冲击环墙。
    private void shockCrown(Vec3 center, float radius, float height, float splay, float span, float spin,
                            float alpha, float glowAlpha) {
        if (alpha < 0.04F || radius <= 0.08F || height <= 0.03F) return;
        int segs = Math.max(16, Math.min(48, (int) (radius * 10)));
        for (int i = 0; i < segs; i++) {
            float f0 = (float) i / segs, f1 = (float) (i + 1) / segs;
            float a0 = spin + (2 * f0 - 1) * span;
            float a1 = spin + (2 * f1 - 1) * span;
            Vec3 d0 = front.yRot(a0), d1 = front.yRot(a1);
            Vec3 b0 = center.add(d0.scale(radius)), b1 = center.add(d1.scale(radius));
            Vec3 t0 = center.add(d0.scale(radius + splay)).add(0, height, 0);
            Vec3 t1 = center.add(d1.scale(radius + splay)).add(0, height, 0);
            float u0 = (i % 2) * 0.5F, u1 = u0 + 0.5F;
            vertex(main, SHOCK_RIM, t0, u0, 0, 0xFFFFFF, alpha);
            vertex(main, SHOCK_RIM, t1, u1, 0, 0xFFFFFF, alpha);
            vertex(main, SHOCK_RIM, b1, u1, 1, 0xFFFFFF, alpha);
            vertex(main, SHOCK_RIM, b0, u0, 1, 0xFFFFFF, alpha);
            if (glowAlpha > 0.04F) {
                vertex(glow, SHOCK_RIM, t0, u0, 0, 0xFFB048, glowAlpha);
                vertex(glow, SHOCK_RIM, t1, u1, 0, 0xFFB048, glowAlpha);
                vertex(glow, SHOCK_RIM, b1, u1, 1, 0xFF8828, glowAlpha);
                vertex(glow, SHOCK_RIM, b0, u0, 1, 0xFF8828, glowAlpha);
            }
        }
    }

    // 抛物线翻滚飞溅的像素虫甲碎块与赤珀火星，无需消耗原版粒子配额。
    private void shardBurst(Vec3 at, float age, int count, float size, float speed) {
        if (age < 0 || age >= 11) return;
        float f = age / 11F;
        float fade = unit(1.65F - f * 1.65F);
        for (int i = 0; i < count; i++) {
            Vec3 dir = front.yRot(2.39996F * i + 0.4F);
            double h = size * (0.35 + (2.9 + (i % 3) * 0.75) * f - 4.9 * f * f);
            if (h <= 0) continue;
            Vec3 pos = at.add(dir.scale(speed * (0.18 + f * (1.35 + (i % 4) * 0.32)))).add(0, h, 0);
            Vec3 axisA = side(dir).scale(size * 0.28).add(0, Mth.sin(age * 0.95F + i) * 0.2 * size, 0);
            Vec3 axisB = dir.scale(size * 0.1).add(0, 0.16 * size, 0);
            quad(main, SPARK_SHARD, pos, axisA, axisB, 0xFFFFFF, fade);
            if (i % 2 == 0 && f < 0.6F) quad(glow, SPARK_SHARD, pos, axisA.scale(0.85), axisB.scale(0.85), 0xFFB84D, fade * 0.55F);
        }
    }

    private void silkTether(Vec3 a, Vec3 b, float halfWidth, float scroll, float alpha, float glowAlpha) {
        if (alpha < 0.04F) return;
        Vec3 delta = b.subtract(a);
        double len = delta.length();
        if (len < 0.1) return;
        Vec3 dir = delta.scale(1.0 / len);
        Vec3 perpA = new Vec3(-dir.z, 0, dir.x);
        perpA = perpA.lengthSqr() < 1.0E-4 ? across : perpA.normalize();
        Vec3 perpB = dir.cross(perpA).normalize();
        int steps = Math.max(1, Math.min(8, (int) Math.ceil(len / 1.4)));
        for (int i = 0; i < steps; i++) {
            float f0 = (float) i / steps, f1 = (float) (i + 1) / steps;
            Vec3 p0 = a.lerp(b, f0), p1 = a.lerp(b, f1);
            float v0 = (scroll + i) % 1.0F;
            for (Vec3 span : new Vec3[]{perpA.scale(halfWidth), perpB.scale(halfWidth)}) {
                vertex(main, SILK_STRAND, p0.subtract(span), 0, v0, 0xFFFFFF, alpha);
                vertex(main, SILK_STRAND, p0.add(span), 1, v0, 0xFFFFFF, alpha);
                vertex(main, SILK_STRAND, p1.add(span), 1, 1, 0xFFFFFF, alpha);
                vertex(main, SILK_STRAND, p1.subtract(span), 0, 1, 0xFFFFFF, alpha);
                if (glowAlpha > 0.04F) {
                    Vec3 gs = span.scale(0.7);
                    vertex(glow, SILK_STRAND, p0.subtract(gs), 0, v0, 0xFFAE42, glowAlpha);
                    vertex(glow, SILK_STRAND, p0.add(gs), 1, v0, 0xFFAE42, glowAlpha);
                    vertex(glow, SILK_STRAND, p1.add(gs), 1, 1, 0xFFAE42, glowAlpha);
                    vertex(glow, SILK_STRAND, p1.subtract(gs), 0, 1, 0xFFAE42, glowAlpha);
                }
            }
        }
    }

    private void emerge(float t) {
        float sealAlpha = unit((t - 8) / 8) * unit((64 - t) / 14);
        groundSeal(CREST_SEAL, origin, 2.2F + unit((t - 12) / 24) * 1.15F, t * 0.035F,
                0xFFFFFF, sealAlpha * 0.88F, sealAlpha * 0.32F);
        shardBurst(origin.add(0, 0.4, 0), t - 15, 14, 1.15F, 1.85F);
        if (t >= 33 && t < 56) {
            float p = (t - 33) / 23F;
            float fade = Mth.sin(p * Mth.PI);
            float r = 1.6F + p * 3.1F;
            slashCrescent(origin.add(0, 0.9 + p * 0.8, 0), r, 1.1F, -Mth.PI, Mth.PI, 0.35F, 0.45F, fade * 0.8F, fade * 0.4F);
            shockCrown(origin, 1.5F + p * 2.8F, 0.85F * fade, 0.35F, Mth.PI, t * 0.08F, fade * 0.85F, fade * 0.35F);
        }
    }

    private void sweep(float t) {
        float dt = t - STRIKE;
        float span = SWEEP_ANGLE * Mth.DEG_TO_RAD;
        if (dt < 0) {
            float charge = unit(t / STRIKE);
            shockCrown(origin, REACH, 0.34F + 0.16F * charge, 0.14F, span, 0,
                    0.45F + 0.45F * charge, 0.28F * charge);
            for (int s : new int[]{-1, 1}) {
                Vec3 edge = front.yRot(s * span);
                silkTether(origin.add(0, 0.04, 0), origin.add(edge.scale(REACH)).add(0, 0.04, 0),
                        0.16F, t * 0.12F, 0.75F * charge, 0.25F * charge);
            }
        }
        // 左右双巨镰先后挥出两道斜平面交叉的新月宽幅斩弧，形成 X 形破空刀光。
        for (int s : new int[]{1, -1}) {
            float p = dt + (s == 1 ? 1.8F : 0.6F);
            if (p < 0 || p >= 8.5F) continue;
            float prog = unit(p / 2.2F);
            float fade = unit((8.5F - p) / 5.0F);
            float r = 2.05F + (REACH + 0.18F - 2.05F) * prog;
            float sweepEnd = Mth.lerp(prog, -s * span * 1.05F, s * span * 1.05F);
            float start = Math.min(-s * span * 1.05F, sweepEnd);
            float end = Math.max(-s * span * 1.05F, sweepEnd);
            slashCrescent(origin.add(0, 1.08 + s * 0.12, 0), r, 1.65F, start, end,
                    -0.22F, s * 0.68F, 0.94F * fade, 0.52F * fade);
        }
        if (dt >= 0) {
            shardBurst(origin.add(front.scale(2.75)).add(0, 0.85, 0), dt, 10, 0.92F, 1.55F);
        }
    }

    private void quake(float t) {
        float dt = t - SLAM;
        if (dt < 0) {
            float charge = unit(t / SLAM);
            groundSeal(CREST_SEAL, origin, 2.05F + charge * 0.85F, t * 0.07F,
                    0xFFFFFF, 0.45F + 0.5F * charge, 0.38F * charge);
            shockCrown(origin, 2.55F - charge * 0.65F, 0.28F + charge * 0.52F, -0.18F, Mth.PI, -t * 0.06F,
                    0.75F * charge, 0.3F * charge);
            return;
        }
        float radius = waveRadius(t);
        float fade = unit((WAVE_TICKS + 5 - dt) / 5.5F);
        groundSeal(CREST_SEAL, origin, 2.95F + dt * 0.14F, 1.05F, 0xFFFFFF, unit(1 - dt / 10F) * 0.92F, unit(1 - dt / 7F) * 0.45F);
        // 贴地宽幅撕裂波环 + 外倾锯齿皇冠环墙，精确标出可跳跃躲避的真实震波前缘。
        slashCrescent(origin.add(0, 0.04, 0), radius + WAVE_WIDTH * 0.5F, WAVE_WIDTH * 2.1F,
                -Mth.PI, Mth.PI, 0, 0, 0.9F * fade, 0.45F * fade);
        shockCrown(origin, radius, 0.95F * fade + 0.18F, 0.34F, Mth.PI, dt * 0.03F, 0.95F * fade, 0.48F * fade);

        // 重踏中心破土斜刺而出的八方向立体虫甲骨刺簇。
        if (dt < 9) {
            float pop = Mth.sin(unit(dt / 9F) * Mth.PI);
            for (int i = 0; i < 8; i++) {
                Vec3 dir = front.yRot(i * Mth.TWO_PI / 8 + 0.2F);
                crossPillar(CHITIN_SPIKE, origin.add(dir.scale(1.65 + dt * 0.08)), dir,
                        1.05, 2.25 * pop, 0.55 * pop, 0xFFFFFF, unit(1.6F - dt / 5.5F), pop * 0.35F);
            }
        }
        // 跟随冲击波前缘轮番刺出的环状地刺。
        if (radius > 2.2F && fade > 0.1F) {
            for (int i = 0; i < 12; i++) {
                Vec3 dir = front.yRot(i * Mth.TWO_PI / 12 + (i % 2) * 0.14F);
                float h = (0.95F + (i % 3) * 0.25F) * fade;
                crossPillar(CHITIN_SPIKE, origin.add(dir.scale(Math.max(1.2, radius - 0.15))), dir,
                        0.78, h, 0.38 * fade, 0xFFFFFF, 0.88F * fade, 0.28F * fade);
            }
        }
        shardBurst(origin.add(0, 0.25, 0), dt, 14, 1.15F, 2.2F);
    }

    private void razor(ForestBroodmother boss, float t) {
        float dt = t - RELEASE;
        for (int i = -1; i <= 1; i++) {
            Vec3 axis = boss.lane(i), perp = side(axis);
            // 三路绷紧脉动的拧合虫丝预警轨道。
            float laneAlpha = dt < 0 ? (0.38F + 0.52F * unit(t / RELEASE)) : 0.85F * unit(1 - dt / 6F);
            if (laneAlpha > 0.05F) {
                for (int j = 0; j < (int) BLADE_RANGE; j += 2) {
                    float len = Math.min(2.0F, BLADE_RANGE - j);
                    float pulse = 0.78F + 0.22F * Mth.cos(t * 0.65F - j * 0.6F);
                    Vec3 segMid = origin.add(axis.scale(j + len * 0.5)).add(0, 0.03, 0);
                    quad(main, SILK_STRAND, segMid, perp.scale(LANE * 0.72), axis.scale(len * 0.5),
                            0xFFFFFF, laneAlpha * pulse);
                    if (dt < 0 && t > RELEASE - 5) {
                        quad(glow, SILK_STRAND, segMid.add(0, 0.006, 0), perp.scale(LANE * 0.45), axis.scale(len * 0.5),
                                0xFFB44C, laneAlpha * 0.38F);
                    }
                }
            }
            if (dt < 0) continue;
            if (dt >= BLADE_TICKS + 5) continue;

            float fade = unit((BLADE_TICKS + 5 - dt) / 5F);
            float dist = bladeDistance(t);
            Vec3 head = origin.add(axis.scale(dist));

            // 立体三翼新月巨刃：中央主竖刃 + 左右斜倾副翼刃 + 贴地破土犁痕 + 破风丝缕拖尾。
            double h = 2.35;
            Vec3 center = head.add(0, h * 0.48, 0);
            float prox = 0.22F + 0.78F * unit((float) center.horizontalDistanceSqr() / 5F);
            float a = fade * prox;
            quad(main, RAZOR_BLADE, center, axis.scale(1.25), new Vec3(0, h * 0.5, 0), 0xFFFFFF, a);
            for (int w : new int[]{-1, 1}) {
                Vec3 wingUp = perp.scale(w * 0.52).add(0, h * 0.44, 0);
                quad(main, RAZOR_BLADE, center.add(perp.scale(w * 0.18)), axis.scale(1.08), wingUp, 0xFFFFFF, a * 0.88F);
            }
            quad(glow, RAZOR_BLADE, center.add(axis.scale(0.12)), axis.scale(1.05), new Vec3(0, h * 0.44, 0), 0xFFC258, a * 0.52F);

            // 贴地新月切痕与后方锥形流光丝带拖尾。
            quad(main, RAZOR_BLADE, head.add(0, 0.09, 0), axis.scale(1.15), perp.scale(LANE * 1.05), 0xFFFFFF, a * 0.85F);
            float tailLen = Math.min(dist, 3.2F);
            if (tailLen > 0.35F) {
                Vec3 tailMid = head.subtract(axis.scale(tailLen * 0.5)).add(0, 1.05, 0);
                quad(main, SCYTHE_ARC, tailMid, axis.scale(tailLen * 0.5), new Vec3(0, 0.58, 0), 0xFFFFFF, a * 0.78F);
                quad(main, SCYTHE_ARC, tailMid, axis.scale(tailLen * 0.5), perp.scale(0.62), 0xFFFFFF, a * 0.72F);
            }
        }
        if (dt < 0) {
            float c = unit(t / RELEASE);
            slashCrescent(origin.add(front.scale(1.35)).add(0, 1.15, 0), 1.45F + 0.35F * c, 0.85F,
                    -1.2F, 1.2F, 0.15F, 0.55F, 0.75F * c, 0.38F * c);
        } else {
            shardBurst(origin.add(front.scale(2.1)).add(0, 1.0, 0), dt, 10, 0.9F, 1.7F);
        }
    }

    private void fall(ForestBroodmother boss, Vec3 eye, float t) {
        float dt = t - IMPACT;
        Vec3 bossClaw = origin.add(front.scale(0.6)).add(0, 2.35, 0);
        for (int i = -1; i <= 1; i++) {
            Vec3 at = boss.drop(i).subtract(eye).add(0, 0.06, 0);
            Vec3 anchorTop = at.add(0, 9.2, 0);
            if (dt < 0) {
                float p = unit(t / IMPACT);
                // 外圈标定真实伤害半径，内圈准星急促旋转收缩锁定。
                groundSeal(TARGET_WEB, at, DROP_RADIUS * 1.02F, t * 0.045F, 0xFFFFFF, 0.55F + 0.42F * p, 0.25F + 0.32F * p);
                groundSeal(CREST_SEAL, at.add(0, 0.012, 0), DROP_RADIUS * (1.0F - 0.58F * p), -t * 0.12F,
                        0xFFFFFF, 0.65F * p, 0.35F * p);
                shockCrown(at, DROP_RADIUS, 0.24F + 0.28F * p, 0.06F, Mth.PI, t * 0.05F, 0.7F * p, 0.25F * p);

                // 天顶垂直牵引蛛丝索 + 巢母高擎双镰连接高空的引雷丝线。
                silkTether(at, anchorTop, 0.15F, -t * 0.18F, 0.62F + 0.32F * p, 0.3F * p);
                if (t < IMPACT - 2) {
                    silkTether(bossClaw, anchorTop, 0.11F, t * 0.22F, 0.52F * Mth.sin(p * Mth.PI), 0.2F * p);
                }

                // 星珀重茧陨石沿牵引丝二次加速呼啸坠落。
                float dropProg = unit((t - 6) / (IMPACT - 6F));
                if (dropProg > 0) {
                    float fallY = 8.4F * (1 - dropProg * dropProg);
                    Vec3 cocoonBase = at.add(0, fallY, 0);
                    crossPillar(STAR_COCOON, cocoonBase, front.yRot(t * 0.14F + i),
                            1.32, 1.95, 0, 0xFFFFFF, unit(dropProg * 2.2F), 0.48F * dropProg);
                    silkTether(cocoonBase.add(0, 1.8, 0), cocoonBase.add(0, 4.2, 0),
                            0.24F, -t * 0.25F, 0.72F * dropProg, 0.42F * dropProg);
                }
            } else {
                float fade = unit(1 - dt / 10F);
                groundSeal(CREST_SEAL, at, DROP_RADIUS * (1.04F + dt * 0.03F), 0.8F, 0xFFFFFF, 0.92F * fade, 0.48F * fade);
                shockCrown(at, DROP_RADIUS * (0.82F + 0.32F * (1 - fade)), 1.45F * fade, 0.42F, Mth.PI, i * 0.7F,
                        0.95F * fade, 0.52F * fade);
                for (int k = 0; k < 6; k++) {
                    Vec3 dir = front.yRot(k * Mth.TWO_PI / 6 + i * 0.5F);
                    crossPillar(CHITIN_SPIKE, at.add(dir.scale(0.65 + dt * 0.14)), dir,
                            0.92, 1.85 * fade, 0.52 * fade, 0xFFFFFF, 0.92F * fade, 0.36F * fade);
                }
                shardBurst(at.add(0, 0.3, 0), dt, 10, 1.05F, 1.65F);
            }
        }
    }

    private void roarWave(float t, boolean molt) {
        float v = unit(t / 9F) * unit((28 - t) / 9F);
        float scale = molt ? 1.25F : 1.0F;
        groundSeal(CREST_SEAL, origin, (2.6F + 0.65F * unit((t - 8) / 12F)) * scale, t * 0.085F,
                0xFFFFFF, 0.92F * v, (molt ? 0.52F : 0.32F) * v);
        if (t >= 8) {
            float burst = unit((t - 8) / 14F);
            float fade = unit((27 - t) / 8F);
            for (int k = 0; k < 2; k++) {
                float spin = t * 0.22F + k * Mth.PI;
                slashCrescent(origin.add(0, 0.65 + k * 0.65 + burst * 0.75, 0),
                        (1.9F + burst * 1.65F) * scale, 1.15F, spin - 1.35F, spin + 1.35F,
                        0.32F, (k == 0 ? 1 : -1) * 0.42F, 0.85F * fade, 0.42F * fade);
            }
            if (molt) {
                shockCrown(origin, 1.6F + burst * 3.4F, 1.05F * fade, 0.38F, Mth.PI, -t * 0.06F,
                        0.92F * fade, 0.5F * fade);
                shardBurst(origin.add(0, 0.75, 0), t - 10, 14, 1.15F, 2.1F);
            }
        }
    }

    private void weave(float t) {
        float dt = t - 10;
        if (dt < 0) {
            float c = unit(t / 10F);
            Vec3 mouth = origin.add(front.scale(1.55)).add(0, 1.25, 0);
            groundSeal(TARGET_WEB, origin.add(front.scale(1.2)), 1.1F * c, t * 0.1F, 0xFFFFFF, 0.55F * c, 0.25F * c);
            quad(main, SPARK_SHARD, mouth, across.scale(0.65 * c), new Vec3(0, 0.45 * c, 0), 0xFFFFFF, 0.8F * c);
        } else if (dt < 9) {
            float fade = unit(1 - dt / 9F);
            Vec3 mouth = origin.add(front.scale(1.85)).add(0, 1.1, 0);
            silkTether(mouth, mouth.add(front.scale(2.4 * unit(dt / 3F))).subtract(0, 0.65, 0),
                    0.18F, -t * 0.3F, 0.9F * fade, 0.38F * fade);
            shardBurst(mouth, dt, 6, 0.65F, 1.2F);
        }
    }
}
