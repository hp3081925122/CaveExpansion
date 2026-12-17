package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.LanternTreant;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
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
import static com.hp.caveexpansion.entity.LanternTreant.*;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class TreantEffects {
    private static final Map<LanternTreant, Long> ACTIVE = new WeakHashMap<>();
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/effect/lantern_treant.png");
    private static final RenderType GROVE_FX = RenderType.create("lantern_treant_fx", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 32768, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(ATLAS, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL).setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));

    private record Tile(int x, int y, int w, int h) {}
    private static final Tile ROOT_SIGIL = new Tile(0, 0, 64, 64),
            SLAM_ARC = new Tile(64, 0, 64, 32),
            BARK_SPIKE = new Tile(64, 32, 32, 48),
            HEART_FLARE = new Tile(96, 32, 32, 32),
            VINE_WAVE = new Tile(0, 64, 64, 24),
            THORN_RING = new Tile(0, 88, 40, 40),
            LANTERN_MOTE = new Tile(40, 88, 24, 24),
            GLOAM_LEAF = new Tile(64, 80, 32, 24),
            BARK_CHIP = new Tile(96, 80, 32, 24),
            AMBER_SPARK = new Tile(64, 104, 24, 24);

    private final Matrix4f pose;
    private final VertexConsumer out;
    private final Vec3 origin, front, right;

    private TreantEffects(Matrix4f pose, VertexConsumer out, Vec3 origin, Vec3 front) {
        this.pose = pose;
        this.out = out;
        this.origin = origin;
        this.front = front;
        this.right = new Vec3(-front.z, 0, front.x);
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof LanternTreant treant) ACTIVE.put(treant, -1L);
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof LanternTreant treant) ACTIVE.remove(treant);
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buffers = mc.renderBuffers().bufferSource();
        Matrix4f matrix = event.getPoseStack().last().pose();
        boolean drawn = false;

        for (var entry : ACTIVE.entrySet()) {
            var treant = entry.getKey();
            if (treant.level() != mc.level || !treant.isAlive() || treant.isInvisible()
                    || treant.distanceToSqr(eye) > 42 * 42) continue;
            byte action = treant.action();
            boolean vital = treant.vital();
            if (!vital && (action == IDLE || action == DORMANT)) continue;

            float t = treant.elapsed(partial);
            float yaw = action == IDLE || action == DORMANT || action == WAKING
                    ? Mth.rotLerp(partial, treant.yBodyRotO, treant.yBodyRot) : treant.aim();
            Vec3 dir = Vec3.directionFromRotation(0, yaw);
            Vec3 worldPos = treant.getPosition(partial);
            long castStamp = treant.level().getGameTime() - (long) treant.elapsed(0);

            if (action == SLAM && t >= IMPACT && t < IMPACT + 2.5F && entry.getValue() != castStamp) {
                entry.setValue(castStamp);
                HpsCameraShake.shakeAt(worldPos.add(dir.scale(1.85)), 11, 0.36F, 5);
            } else if (action == WAKING && t >= 4.0F && t < 6.5F && entry.getValue() != castStamp) {
                entry.setValue(castStamp);
                HpsCameraShake.shakeAt(worldPos, 9, 0.22F, 4);
            }

            var fx = new TreantEffects(matrix, buffers.getBuffer(GROVE_FX),
                    worldPos.subtract(eye).add(0, 0.05, 0), dir);
            if (vital) fx.vitalAura(treant.tickCount + partial, action == DORMANT);
            switch (action) {
                case WAKING -> fx.waking(t);
                case SLAM -> fx.slam(t);
                case HOOK -> fx.hook(treant, t);
                case ROOT -> fx.root(t);
                case STAGGER -> fx.stagger(t);
            }
            drawn = true;
        }

        if (drawn) buffers.endBatch(GROVE_FX);
    }

    private static float unit(float x) {
        return Mth.clamp(x, 0, 1);
    }

    private void vertex(Tile tile, Vec3 at, float u, float v, float alpha) {
        vertex(tile, at, u, v, 255, 255, 255, alpha);
    }

    private void vertex(Tile tile, Vec3 at, float u, float v, int r, int g, int b, float alpha) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z)
                .setUv((tile.x + 0.5F + u * (tile.w - 1)) / 128.0F, (tile.y + 0.5F + v * (tile.h - 1)) / 128.0F)
                .setColor(r, g, b, (int) (unit(alpha) * 255))
                .setLight(LightTexture.FULL_BRIGHT);
    }

    private void quad(Tile tile, Vec3 center, Vec3 halfAcross, Vec3 halfUp, float alpha) {
        quad(tile, center, halfAcross, halfUp, 255, 255, 255, alpha);
    }

    private void quad(Tile tile, Vec3 center, Vec3 halfAcross, Vec3 halfUp, int r, int g, int b, float alpha) {
        if (alpha < 0.05F) return;
        Vec3 leftEdge = center.subtract(halfAcross), rightEdge = center.add(halfAcross);
        vertex(tile, leftEdge.add(halfUp), 0, 0, r, g, b, alpha);
        vertex(tile, rightEdge.add(halfUp), 1, 0, r, g, b, alpha);
        vertex(tile, rightEdge.subtract(halfUp), 1, 1, r, g, b, alpha);
        vertex(tile, leftEdge.subtract(halfUp), 0, 1, r, g, b, alpha);
    }

    // 生机变体周身持续流转翠金生命光晕与缓升灵点，便于洞穴内一眼辨识。
    private void vitalAura(float age, boolean dormant) {
        float dim = dormant ? 0.52F : 1.0F;
        float pulse = 0.5F + 0.5F * Mth.sin(age * 0.085F);
        if (!dormant) {
            Vec3 ax = right.scale(Mth.cos(age * 0.018F)).add(front.scale(Mth.sin(age * 0.018F))).scale(1.55F + 0.12F * pulse);
            Vec3 az = front.scale(Mth.cos(age * 0.018F)).subtract(right.scale(Mth.sin(age * 0.018F))).scale(1.55F + 0.12F * pulse);
            quad(ROOT_SIGIL, origin, ax, az, 130, 255, 165, 0.34F + 0.12F * pulse);
        }
        Vec3 chest = origin.add(0, 1.48, 0).add(front.scale(0.58));
        float flare = (0.30F + 0.10F * pulse) * dim;
        quad(HEART_FLARE, chest, right.scale(flare), new Vec3(0, flare, 0), 150, 255, 175, (0.58F + 0.22F * pulse) * dim);

        int count = dormant ? 4 : 6;
        for (int i = 0; i < count; i++) {
            float p = ((age * 0.018F) + i / (float) count) % 1.0F;
            float ang = i * (Mth.TWO_PI / count) + age * 0.032F;
            double radius = 1.05 + 0.28 * Mth.sin(p * Mth.PI);
            Vec3 pos = origin.add(right.scale(Mth.cos(ang) * radius))
                    .add(front.scale(Mth.sin(ang) * radius))
                    .add(0, 0.35 + p * 2.55, 0);
            Tile sprite = i % 3 == 0 ? LANTERN_MOTE : (i % 3 == 1 ? GLOAM_LEAF : AMBER_SPARK);
            float s = (0.16F + 0.05F * (i % 2)) * Mth.sin(p * Mth.PI);
            int r = (i & 1) == 0 ? 130 : 238;
            int g = 255;
            int b = (i & 1) == 0 ? 160 : 155;
            quad(sprite, pos, right.scale(s), new Vec3(0, s, 0), r, g, b, 0.85F * dim * Mth.sin(p * Mth.PI));
        }
    }

    private void groundDisc(Vec3 center, float radius, float spinRad, float alpha) {
        if (alpha < 0.05F) return;
        Vec3 ax = right.scale(Mth.cos(spinRad)).add(front.scale(Mth.sin(spinRad))).scale(radius);
        Vec3 az = front.scale(Mth.cos(spinRad)).subtract(right.scale(Mth.sin(spinRad))).scale(radius);
        quad(ROOT_SIGIL, center, ax, az, alpha);
    }

    private void spike(Vec3 base, Vec3 lean, float width, float height, float alpha) {
        if (alpha < 0.05F || height <= 0.05F) return;
        Vec3 halfUp = lean.scale(height * 0.5).add(0, height * 0.5, 0);
        Vec3 mid = base.add(halfUp);
        Vec3 sideAxis = new Vec3(-lean.z, 0, lean.x);
        if (sideAxis.lengthSqr() < 1e-4) sideAxis = right;
        else sideAxis = sideAxis.normalize();
        quad(BARK_SPIKE, mid, sideAxis.scale(width), halfUp, alpha);
        quad(BARK_SPIKE, mid, sideAxis.cross(new Vec3(0, 1, 0)).normalize().scale(width * 0.92), halfUp, alpha * 0.94F);
    }

    // 苏醒时脚下展开古树年轮灯印，青灯孢子与暮青叶片盘旋升起。
    private void waking(float t) {
        float alpha = unit(t / 5.0F) * unit((22.0F - t) / 6.0F);
        float expand = 1.15F + 1.05F * unit(t / 16.0F);
        groundDisc(origin, expand, t * 0.04F, alpha * 0.85F);
        for (int i = 0; i < 8; i++) {
            float prog = unit((t - i * 1.1F) / 14.0F);
            if (prog <= 0 || prog >= 1) continue;
            float ang = i * (Mth.TWO_PI / 8.0F) + prog * 1.4F;
            double r = 1.45 * (1.0 - 0.35 * prog);
            Vec3 pos = origin.add(right.scale(Mth.cos(ang) * r)).add(front.scale(Mth.sin(ang) * r)).add(0, 0.25 + 2.4 * prog, 0);
            Tile sprite = (i & 1) == 0 ? LANTERN_MOTE : GLOAM_LEAF;
            float s = 0.22F * Mth.sin(prog * Mth.PI);
            quad(sprite, pos, right.scale(s), new Vec3(0, s, 0), alpha);
        }
    }

    // 双臂拔身蓄力时凝聚灯火，轰砸瞬间铺设双道下劈裂木弧光并在前方扇形破土刺出青晶树根。
    private void slam(float t) {
        Vec3 impactCenter = origin.add(front.scale(1.85));
        if (t >= 3.0F && t < IMPACT) {
            float charge = unit((t - 3.0F) / (IMPACT - 3.0F));
            groundDisc(impactCenter, 0.85F + 0.95F * charge, t * 0.03F, 0.48F * charge);
            for (int s = -1; s <= 1; s += 2) {
                Vec3 fist = origin.add(right.scale(0.68 * s)).subtract(front.scale(0.22)).add(0, 2.35 + 0.72 * charge, 0);
                float r = 0.28F * Mth.sin(charge * Mth.PI);
                quad(LANTERN_MOTE, fist, right.scale(r), new Vec3(0, r, 0), 0.9F * charge);
            }
        }

        if (t >= 9.4F && t < 16.4F) {
            float sweep = unit((t - 9.4F) / 2.8F);
            float alpha = unit((t - 9.2F) / 1.0F) * unit((16.4F - t) / 4.2F);
            for (int s = -1; s <= 1; s += 2) {
                slamRibbon(s, sweep, alpha);
            }
        }

        if (t >= IMPACT - 0.2F && t < 24.0F) {
            float dt = t - IMPACT;
            float ringAlpha = unit(1.0F - dt / 11.5F);
            float radius = 1.55F + 1.08F * unit(dt / 4.5F);
            groundDisc(impactCenter, radius, 0.25F, ringAlpha * 0.95F);

            if (dt < 4.5F) {
                float flash = 1.0F - dt / 4.5F;
                quad(HEART_FLARE, impactCenter.add(0, 0.42, 0), right.scale(0.85F * flash), new Vec3(0, 0.85F * flash, 0), flash);
            }

            // 前方扇形刺出五簇裂木青晶根刺，呈现重砸崩地的体积感。
            for (int i = 0; i < 5; i++) {
                float delay = Math.abs(i - 2) * 0.55F;
                float local = dt - delay;
                if (local < 0 || local >= 10.5F) continue;
                float rise = unit(local / 2.0F) * unit((10.5F - local) / 5.0F);
                float fanYaw = (i - 2) * 0.30F;
                Vec3 ray = front.scale(Mth.cos(fanYaw)).add(right.scale(Mth.sin(fanYaw)));
                double dist = 1.42 + Math.abs(i - 2) * 0.44 + (i == 2 ? 0.48 : 0.0);
                float h = (1.58F - Math.abs(i - 2) * 0.20F) * rise;
                spike(origin.add(ray.scale(dist)), ray.scale(0.32), 0.48F, h, rise);
            }
            debris(impactCenter, dt, 10, 1.05F);
        }
    }

    private void slamRibbon(int sideSign, float sweep, float alpha) {
        if (alpha < 0.05F) return;
        Vec3 shoulder = origin.add(right.scale(0.54 * sideSign)).add(0, 1.75, 0).add(front.scale(0.32));
        float a0 = -1.35F;
        float a1 = Mth.lerp(sweep, -0.25F, 0.92F);
        float outerR = 1.85F;
        float width = 0.74F;
        Vec3 prevOuter = null, prevInner = null;
        int steps = 12;
        for (int i = 0; i <= steps; i++) {
            float f = i / (float) steps;
            float a = Mth.lerp(f, a0, a1);
            // 从头顶后上方劈落至身前地面
            Vec3 dir = front.scale(Mth.cos(a)).add(0, -Mth.sin(a), 0)
                    .subtract(right.scale(sideSign * 0.16 * f)).normalize();
            Vec3 outer = shoulder.add(dir.scale(outerR));
            Vec3 inner = shoulder.add(dir.scale(outerR - width));
            if (i > 0) {
                float u0 = (i - 1) / (float) steps;
                vertex(SLAM_ARC, prevOuter, u0, 0, alpha);
                vertex(SLAM_ARC, outer, f, 0, alpha);
                vertex(SLAM_ARC, inner, f, 1, alpha);
                vertex(SLAM_ARC, prevInner, u0, 1, alpha);
            }
            prevOuter = outer;
            prevInner = inner;
        }
    }

    // 裂胸蓄力时核心树瘤迸发星芒并向内聚拢灵火，钩藤射出与回扯时缠绕青灯荆棘锁环与藤浪。
    private void hook(LanternTreant treant, float t) {
        Vec3 chest = origin.add(0, 1.32, 0).add(front.scale(0.58));
        if (t >= 2.0F && t < CAST + 1.5F) {
            float charge = unit((t - 2.0F) / (CAST - 2.0F));
            float flare = 0.32F + 0.34F * charge;
            quad(HEART_FLARE, chest, right.scale(flare), new Vec3(0, flare, 0), 0.92F * charge);
            for (int i = 0; i < 6; i++) {
                float p = ((t * 0.14F) + i / 6.0F) % 1.0F;
                float inv = 1.0F - p;
                float ang = i * (Mth.TWO_PI / 6.0F) + t * 0.18F;
                Vec3 offset = right.scale(Mth.cos(ang) * 0.95 * inv).add(0, Mth.sin(ang) * 0.85 * inv, 0).add(front.scale(0.35 * inv));
                Tile sprite = (i & 1) == 0 ? AMBER_SPARK : LANTERN_MOTE;
                quad(sprite, chest.add(offset), right.scale(0.16F), new Vec3(0, 0.16F, 0), charge * Mth.sin(p * Mth.PI));
            }
        }

        if (t >= CAST - 0.3F && t < CAST + 6.5F) {
            float burst = unit((t - (CAST - 0.3F)) / 6.5F);
            float r = 0.42F + 0.78F * burst;
            quad(THORN_RING, chest.add(front.scale(0.24 + 0.35 * burst)), right.scale(r), new Vec3(0, r, 0), 1.0F - burst);
        }

        float vineBlocks = treant.vineLength(t);
        if (vineBlocks > 0.45F) {
            float fade = t < RETRACT ? 0.92F : unit((RETRACT + 7.0F - t) / 7.0F);
            int segs = Math.max(1, Mth.ceil(vineBlocks / 2.2F));
            double segLen = (vineBlocks - 0.35) / segs;
            for (int i = 0; i < segs; i++) {
                Vec3 mid = chest.add(front.scale(0.35 + (i + 0.5) * segLen));
                Vec3 halfFwd = front.scale(segLen * 0.52);
                quad(VINE_WAVE, mid, halfFwd, new Vec3(0, 0.34, 0), fade);
                quad(VINE_WAVE, mid, halfFwd, right.scale(0.34), fade * 0.92F);
            }
            Vec3 tip = chest.add(front.scale(vineBlocks));
            float yank = t >= RETRACT - 0.5F && t < RETRACT + 5.5F
                    ? Mth.sin(unit((t - (RETRACT - 0.5F)) / 6.0F) * Mth.PI) : 0;
            float tipR = 0.44F + 0.42F * yank;
            float spin = t * 0.32F;
            Vec3 rx = right.scale(Mth.cos(spin) * tipR).add(0, Mth.sin(spin) * tipR, 0);
            Vec3 ry = new Vec3(0, Mth.cos(spin) * tipR, 0).subtract(right.scale(Mth.sin(spin) * tipR));
            quad(THORN_RING, tip, rx, ry, fade);
            if (yank > 0.05F) {
                quad(HEART_FLARE, tip, right.scale(0.45F * yank), new Vec3(0, 0.45F * yank, 0), yank);
            }
        }
    }

    // 扎根汲养时旋转八角盘根阵，并在 22、32、42 三次治疗刻迸发向树心汇聚的青灯灵脉。
    private void root(float t) {
        float envelope = unit(t / 10.0F) * unit((51.0F - t) / 7.0F);
        float pulse = Math.max(0, Mth.cos((t - 22.0F) * Mth.PI / 5.0F));
        pulse = pulse * pulse * (t >= 17.0F && t <= 47.0F ? 1.0F : 0.0F);
        groundDisc(origin, 2.35F + 0.18F * pulse, t * 0.032F, envelope * (0.76F + 0.24F * pulse));

        for (int i = 0; i < 4; i++) {
            float ang = i * Mth.HALF_PI + 0.785F;
            Vec3 outward = right.scale(Mth.cos(ang)).add(front.scale(Mth.sin(ang)));
            spike(origin.add(outward.scale(1.42)), outward.scale(0.24), 0.40F, (1.05F + 0.22F * pulse) * envelope, envelope * 0.88F);
        }

        Vec3 chest = origin.add(0, 1.32, 0).add(front.scale(0.52));
        if (pulse > 0.05F) {
            float r = 0.52F * pulse * envelope;
            quad(HEART_FLARE, chest, right.scale(r), new Vec3(0, r, 0), pulse * envelope);
        }

        for (int i = 0; i < 10; i++) {
            float p = ((t * 0.055F) + i / 10.0F) % 1.0F;
            float ang = i * (Mth.TWO_PI / 10.0F) + p * 1.8F;
            double rad = Mth.lerp(p, 2.15, 0.28);
            double y = Mth.lerp(p, 0.15, 1.35);
            Vec3 pos = origin.add(right.scale(Mth.cos(ang) * rad)).add(front.scale(Mth.sin(ang) * rad)
                    .add(front.scale(0.45 * p))).add(0, y, 0);
            Tile sprite = i % 3 == 0 ? GLOAM_LEAF : (i % 3 == 1 ? LANTERN_MOTE : AMBER_SPARK);
            float s = 0.20F * Mth.sin(p * Mth.PI);
            quad(sprite, pos, right.scale(s), new Vec3(0, s, 0), envelope);
        }
    }

    // 扎根被打断硬直时胸前锁环崩裂，向四周飞溅木片与琥珀火星。
    private void stagger(float t) {
        Vec3 chest = origin.add(0, 1.35, 0).add(front.scale(0.55));
        if (t < 7.5F) {
            float f = t / 7.5F;
            float r = 0.45F + 0.95F * f;
            quad(THORN_RING, chest, right.scale(r), new Vec3(0, r, 0), 1.0F - f);
            quad(HEART_FLARE, chest, right.scale(0.65F * (1.0F - f)), new Vec3(0, 0.65F * (1.0F - f), 0), 1.0F - f);
        }
        debris(chest, t, 12, 1.15F);
    }

    private void debris(Vec3 at, float age, int count, float scale) {
        if (age < 0 || age >= 11.0F) return;
        float f = age / 11.0F;
        float alpha = 1.0F - f;
        for (int i = 0; i < count; i++) {
            float ang = i * (Mth.TWO_PI / count) + 0.35F;
            Vec3 dir = right.scale(Mth.cos(ang)).add(front.scale(Mth.sin(ang)));
            double h = scale * (0.28 + (2.1 + (i % 3) * 0.45) * f - 3.6 * f * f);
            if (at.y + h < 0.04) continue;
            Vec3 pos = at.add(dir.scale(scale * (0.22 + f * (1.35 + (i % 3) * 0.32)))).add(0, h, 0);
            Tile sprite = i % 3 == 0 ? BARK_CHIP : (i % 3 == 1 ? GLOAM_LEAF : AMBER_SPARK);
            float r = (0.22F - 0.08F * f) * scale;
            quad(sprite, pos, right.scale(r), new Vec3(0, r, 0), alpha);
        }
    }
}
