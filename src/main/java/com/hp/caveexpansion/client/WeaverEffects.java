package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.VenomWeaver;
import com.hp.caveexpansion.entity.WeaverSpit;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import org.joml.Matrix4f;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.entity.VenomWeaver.SILK_AT;
import static com.hp.caveexpansion.entity.VenomWeaver.VENOM_AT;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class WeaverEffects {
    private static final Set<VenomWeaver> WEAVERS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<WeaverSpit> SPITS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final List<ImpactBurst> IMPACTS = new ArrayList<>();
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/effect/venom_weaver.png");
    private static final RenderType WEAVER_FX = RenderType.create("venom_weaver_fx", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 16384, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(ATLAS, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL).setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));

    private record Tile(int x, int y, int w, int h) {}
    private record ImpactBurst(Vec3 pos, Vec3 dir, boolean venom, long bornTick) {}

    private static final Tile WEB_RING = new Tile(0, 0, 32, 32),
            VENOM_RING = new Tile(32, 0, 32, 32),
            SILK_STREAM = new Tile(0, 32, 32, 16),
            VENOM_JET = new Tile(32, 32, 32, 16),
            SILK_WISP = new Tile(0, 48, 16, 16),
            VENOM_DROP = new Tile(16, 48, 16, 16),
            FANG_GLINT = new Tile(32, 48, 16, 16),
            SAC_PULSE = new Tile(48, 48, 16, 16);

    private final Matrix4f pose;
    private final VertexConsumer out;
    private final Vec3 origin, front, right;

    private WeaverEffects(Matrix4f pose, VertexConsumer out, Vec3 origin, Vec3 front) {
        this.pose = pose;
        this.out = out;
        this.origin = origin;
        this.front = front;
        Vec3 lateral = new Vec3(-front.z, 0, front.x);
        this.right = lateral.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : lateral.normalize();
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide) return;
        if (event.getEntity() instanceof VenomWeaver weaver) WEAVERS.add(weaver);
        else if (event.getEntity() instanceof WeaverSpit spit) SPITS.add(spit);
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (!event.getLevel().isClientSide) return;
        if (event.getEntity() instanceof VenomWeaver weaver) {
            WEAVERS.remove(weaver);
        } else if (event.getEntity() instanceof WeaverSpit spit) {
            SPITS.remove(spit);
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == event.getLevel() && mc.player != null && spit.tickCount < 68
                    && spit.distanceToSqr(mc.player) < 38 * 38 && IMPACTS.size() < 24) {
                Vec3 vel = spit.getDeltaMovement();
                Vec3 dir = vel.lengthSqr() > 1e-4 ? vel.normalize() : new Vec3(0, 0, 1);
                IMPACTS.add(new ImpactBurst(spit.position(), dir, spit.venom(), mc.level.getGameTime()));
            }
        }
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES
                || WEAVERS.isEmpty() && SPITS.isEmpty() && IMPACTS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        long now = mc.level.getGameTime();
        var buffers = mc.renderBuffers().bufferSource();
        Matrix4f matrix = event.getPoseStack().last().pose();
        boolean drawn = false;

        for (var weaver : WEAVERS) {
            if (weaver.level() != mc.level || !weaver.isAlive() || weaver.isInvisible()
                    || weaver.distanceToSqr(eye) > 40 * 40) continue;
            float t = weaver.attackTime(partial);
            if (t < 0 || t >= VENOM_AT + 8) continue;
            float yaw = Mth.rotLerp(partial, weaver.yBodyRotO, weaver.yBodyRot);
            Vec3 dir = Vec3.directionFromRotation(0, yaw);
            var fx = new WeaverEffects(matrix, buffers.getBuffer(WEAVER_FX),
                    weaver.getPosition(partial).subtract(eye), dir);
            fx.attack(t, weaver.hanging(partial));
            drawn = true;
        }

        for (var spit : SPITS) {
            if (spit.level() != mc.level || spit.isRemoved() || spit.distanceToSqr(eye) > 42 * 42) continue;
            Vec3 vel = spit.getDeltaMovement();
            if (vel.lengthSqr() < 0.01) continue;
            Vec3 dir = vel.normalize();
            var fx = new WeaverEffects(matrix, buffers.getBuffer(WEAVER_FX),
                    spit.getPosition(partial).subtract(eye).add(0, 0.14, 0), dir);
            fx.spitTrail(spit.venom(), spit.tickCount + partial);
            drawn = true;
        }

        if (!IMPACTS.isEmpty()) {
            var it = IMPACTS.iterator();
            while (it.hasNext()) {
                ImpactBurst burst = it.next();
                float age = (now - burst.bornTick) + partial;
                if (age >= 9.0F || burst.pos.distanceToSqr(eye) > 42 * 42) {
                    if (age >= 9.0F) it.remove();
                    continue;
                }
                var fx = new WeaverEffects(matrix, buffers.getBuffer(WEAVER_FX), burst.pos.subtract(eye), burst.dir);
                fx.impact(burst.venom, age);
                drawn = true;
            }
        }

        if (drawn) buffers.endBatch(WEAVER_FX);
    }

    private static float unit(float x) {
        return Mth.clamp(x, 0, 1);
    }

    private void vertex(Tile tile, Vec3 at, float u, float v, float alpha) {
        out.addVertex(pose, (float) at.x, (float) at.y, (float) at.z)
                .setUv((tile.x + 0.5F + u * (tile.w - 1)) / 64.0F, (tile.y + 0.5F + v * (tile.h - 1)) / 64.0F)
                .setColor(255, 255, 255, (int) (unit(alpha) * 255))
                .setLight(LightTexture.FULL_BRIGHT);
    }

    private void quad(Tile tile, Vec3 center, Vec3 halfAcross, Vec3 halfUp, float alpha) {
        if (alpha < 0.05F) return;
        Vec3 leftEdge = center.subtract(halfAcross), rightEdge = center.add(halfAcross);
        vertex(tile, leftEdge.add(halfUp), 0, 0, alpha);
        vertex(tile, rightEdge.add(halfUp), 1, 0, alpha);
        vertex(tile, rightEdge.subtract(halfUp), 1, 1, alpha);
        vertex(tile, leftEdge.subtract(halfUp), 0, 1, alpha);
    }

    // 第一段口器聚丝吐出八角缚网环，第二段毒囊鼓胀沸腾后喷出强酸毒液激流。
    private void attack(float t, float hang) {
        Vec3 mouth = origin.add(0, 0.56 - 0.08 * hang, 0).add(front.scale(0.86));
        Vec3 sac = origin.add(0, 0.72 - 0.16 * hang, 0).subtract(front.scale(0.60));

        if (t >= 1.5F && t < SILK_AT) {
            float charge = unit((t - 1.5F) / (SILK_AT - 1.5F));
            quad(FANG_GLINT, mouth, right.scale(0.28F * charge), new Vec3(0, 0.28F * charge, 0), 0.9F * charge);
            for (int i = 0; i < 4; i++) {
                float p = ((t * 0.18F) + i * 0.25F) % 1.0F;
                float inv = 1.0F - p;
                float ang = i * Mth.HALF_PI + t * 0.25F;
                Vec3 offset = right.scale(Mth.cos(ang) * 0.55 * inv).add(0, Mth.sin(ang) * 0.48 * inv, 0);
                quad(SILK_WISP, mouth.add(offset), right.scale(0.15F), new Vec3(0, 0.15F, 0), charge * Mth.sin(p * Mth.PI));
            }
        }

        if (t >= SILK_AT - 0.2F && t < SILK_AT + 5.8F) {
            float f = unit((t - (SILK_AT - 0.2F)) / 5.8F);
            float r = 0.30F + 0.68F * f;
            quad(WEB_RING, mouth.add(front.scale(0.18 + 0.38 * f)), right.scale(r), new Vec3(0, r, 0), 1.0F - f);
            Vec3 jetMid = mouth.add(front.scale(0.55 + 0.45 * f));
            quad(SILK_STREAM, jetMid, front.scale(0.52), new Vec3(0, 0.22, 0), (1.0F - f) * 0.92F);
            quad(SILK_STREAM, jetMid, front.scale(0.52), right.scale(0.22), (1.0F - f) * 0.92F);
        }

        if (t >= 16.5F && t < VENOM_AT) {
            float charge = unit((t - 16.5F) / (VENOM_AT - 16.5F));
            float pulse = 0.36F + 0.22F * charge + 0.08F * Mth.sin(t * 2.3F);
            quad(SAC_PULSE, sac, right.scale(pulse), new Vec3(0, pulse, 0), 0.78F * charge);
            quad(FANG_GLINT, mouth, right.scale(0.32F * charge), new Vec3(0, 0.32F * charge, 0), 0.92F * charge);
            for (int i = 0; i < 6; i++) {
                float p = ((t * 0.15F) + i / 6.0F) % 1.0F;
                float ang = i * (Mth.TWO_PI / 6.0F) + t * 0.22F;
                Vec3 around = sac.add(right.scale(Mth.cos(ang) * (0.48 + 0.16 * charge)))
                        .add(0, Mth.sin(ang) * 0.42 + 0.18 * p, 0);
                float r = 0.16F * Mth.sin(p * Mth.PI) * (0.6F + 0.6F * charge);
                quad(VENOM_DROP, around, right.scale(r), new Vec3(0, r, 0), charge);
            }
        }

        if (t >= VENOM_AT - 0.2F && t < VENOM_AT + 6.8F) {
            float f = unit((t - (VENOM_AT - 0.2F)) / 6.8F);
            float r = 0.36F + 0.88F * f;
            quad(VENOM_RING, mouth.add(front.scale(0.22 + 0.45 * f)), right.scale(r), new Vec3(0, r, 0), 1.0F - f);
            Vec3 jetMid = mouth.add(front.scale(0.68 + 0.55 * f));
            quad(VENOM_JET, jetMid, front.scale(0.64), new Vec3(0, 0.28, 0), 1.0F - f);
            quad(VENOM_JET, jetMid, front.scale(0.64), right.scale(0.28), 1.0F - f);
            spray(mouth, f, true);
        }
    }

    // 为飞行中的丝团与毒液弹附加双平面立体像素拖尾与伴飞微粒。
    private void spitTrail(boolean venom, float age) {
        Vec3 up = right.cross(front).normalize();
        Tile stream = venom ? VENOM_JET : SILK_STREAM;
        Tile mote = venom ? VENOM_DROP : SILK_WISP;
        double halfLen = venom ? 0.58 : 0.52;
        float halfW = venom ? 0.22F : 0.20F;
        Vec3 wakeCenter = origin.subtract(front.scale(halfLen * 0.85));
        quad(stream, wakeCenter, front.scale(halfLen), right.scale(halfW), 0.90F);
        quad(stream, wakeCenter, front.scale(halfLen), up.scale(halfW), 0.90F);

        for (int i = 0; i < 3; i++) {
            float lag = 0.35F + i * 0.36F;
            float ang = age * 0.55F + i * 2.1F;
            Vec3 offset = right.scale(Mth.cos(ang) * 0.14).add(up.scale(Mth.sin(ang) * 0.14));
            float r = (0.14F - i * 0.03F);
            quad(mote, origin.subtract(front.scale(lag)).add(offset), right.scale(r), up.scale(r), 0.82F - i * 0.2F);
        }
    }

    private void impact(boolean venom, float age) {
        float f = unit(age / 9.0F);
        float alpha = 1.0F - f;
        Vec3 up = right.cross(front).normalize();
        float r = (venom ? 0.38F : 0.34F) + (venom ? 0.85F : 0.72F) * unit(age / 4.5F);
        quad(venom ? VENOM_RING : WEB_RING, origin, right.scale(r), up.scale(r), alpha);
        spray(origin, f, venom);
    }

    private void spray(Vec3 at, float f, boolean venom) {
        float alpha = 1.0F - f;
        Tile sprite = venom ? VENOM_DROP : SILK_WISP;
        for (int i = 0; i < 6; i++) {
            float ang = i * (Mth.TWO_PI / 6.0F) + 0.4F;
            Vec3 spread = right.scale(Mth.cos(ang) * 0.88 * f)
                    .add(front.scale(0.32 * Mth.sin(ang) * f))
                    .add(0, 0.46 * f - 0.75 * f * f, 0);
            float r = 0.17F * (1.0F - 0.45F * f);
            quad(sprite, at.add(spread), right.scale(r), new Vec3(0, r, 0), alpha);
        }
    }
}
