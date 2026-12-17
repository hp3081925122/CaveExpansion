package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.StarsilverGuard;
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

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class GuardEffects {
    private static final Map<StarsilverGuard, Boolean> ACTIVE = new WeakHashMap<>();
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/effect/starsilver_guard.png");
    private static final RenderType GUARD_FX = RenderType.create("starsilver_guard_fx", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 16384, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(ATLAS, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL).setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));

    private record Tile(int x, int y, int w, int h) {}
    private static final Tile SMASH_ARC = new Tile(0, 0, 64, 24),
            IMPACT_CREST = new Tile(0, 24, 32, 32),
            FIST_SEAL = new Tile(32, 24, 24, 24),
            SILVER_SPARK = new Tile(32, 48, 16, 16),
            COPPER_SHARD = new Tile(48, 48, 16, 16);

    private final Matrix4f pose;
    private final VertexConsumer out;
    private final Vec3 origin, front, right;

    private GuardEffects(Matrix4f pose, VertexConsumer out, Vec3 origin, Vec3 front) {
        this.pose = pose;
        this.out = out;
        this.origin = origin;
        this.front = front;
        this.right = new Vec3(-front.z, 0, front.x);
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof StarsilverGuard guard) ACTIVE.put(guard, false);
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof StarsilverGuard guard) ACTIVE.remove(guard);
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
            var guard = entry.getKey();
            if (guard.level() != mc.level || !guard.isAlive() || guard.isInvisible()
                    || guard.distanceToSqr(eye) > 38 * 38) continue;
            float t = guard.strikeTime(partial);
            if (t <= 0 || t >= StarsilverGuard.STRIKE_TICKS) {
                if (Boolean.TRUE.equals(entry.getValue())) entry.setValue(false);
                continue;
            }
            float yaw = Mth.rotLerp(partial, guard.yBodyRotO, guard.yBodyRot);
            Vec3 dir = Vec3.directionFromRotation(0, yaw);
            Vec3 worldPos = guard.getPosition(partial);

            if (t < 3.0F && Boolean.TRUE.equals(entry.getValue())) {
                entry.setValue(false);
            } else if (t >= 6.0F && t < 8.5F && !Boolean.TRUE.equals(entry.getValue())) {
                entry.setValue(true);
                HpsCameraShake.shakeAt(worldPos.add(dir.scale(1.5)), 8, 0.25F, 4);
            }

            var fx = new GuardEffects(matrix, buffers.getBuffer(GUARD_FX),
                    worldPos.subtract(eye).add(0, 0.04, 0), dir);
            fx.strike(t, guard.leftStrike() ? -1 : 1);
            drawn = true;
        }

        if (drawn) buffers.endBatch(GUARD_FX);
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

    // 随左右重拳交替镜像：抬臂期拳套亮起星银符印，挥落期劈出重金属斜斩弧光并在落拳处炸开八角星砖震波。
    private void strike(float t, int hand) {
        // hand = 1 为右拳（位于 right 正方向），hand = -1 为左拳（位于 right 负方向）。
        if (t >= 1.0F && t < 5.6F) {
            float charge = Mth.sin(unit((t - 1.0F) / 4.6F) * Mth.PI);
            Vec3 fist = origin.add(right.scale(0.74 * hand)).subtract(front.scale(0.16)).add(0, 2.22 + 0.18 * charge, 0);
            float spin = t * 0.45F * hand;
            float r = 0.34F * charge;
            Vec3 rx = right.scale(Mth.cos(spin) * r).add(0, Mth.sin(spin) * r, 0);
            Vec3 ry = new Vec3(0, Mth.cos(spin) * r, 0).subtract(right.scale(Mth.sin(spin) * r));
            quad(FIST_SEAL, fist, rx, ry, 0.92F * charge);
            quad(SILVER_SPARK, fist, right.scale(0.24F * charge), new Vec3(0, 0.24F * charge, 0), charge);
        }

        if (t >= 4.8F && t < 11.8F) {
            float sweep = unit((t - 4.8F) / 2.2F);
            float alpha = unit((t - 4.6F) / 1.0F) * unit((11.8F - t) / 4.0F);
            smashRibbon(hand, sweep, alpha);
        }

        if (t >= 5.8F && t < 13.6F) {
            float dt = t - 5.8F;
            float f = unit(dt / 7.8F);
            float alpha = 1.0F - f;
            Vec3 hitPos = origin.add(front.scale(1.64)).subtract(right.scale(0.12 * hand)).add(0, 0.96, 0);
            float crestSize = 0.42F + 0.62F * unit(dt / 3.5F);
            quad(IMPACT_CREST, hitPos, right.scale(crestSize), new Vec3(0, crestSize, 0), alpha * 0.94F);

            float groundR = 0.62F + 0.86F * unit(dt / 4.2F);
            quad(IMPACT_CREST, origin.add(front.scale(1.55)), right.scale(groundR), front.scale(groundR), alpha * 0.82F);

            if (dt < 3.8F) {
                float core = 1.0F - dt / 3.8F;
                quad(SILVER_SPARK, hitPos.add(front.scale(0.08)), right.scale(0.46F * core), new Vec3(0, 0.46F * core, 0), core);
            }

            for (int i = 0; i < 7; i++) {
                float ang = (i - 3) * 0.48F - 0.15F * hand;
                Vec3 spread = front.scale(0.28 + 0.85 * f)
                        .add(right.scale(Mth.sin(ang) * 1.05 * f))
                        .add(0, 0.52 * Mth.cos(ang * 0.7F) * f - 0.82 * f * f, 0);
                Tile sprite = (i & 1) == 0 ? SILVER_SPARK : COPPER_SHARD;
                float r = 0.18F * (1.0F - 0.45F * f);
                quad(sprite, hitPos.add(spread), right.scale(r), new Vec3(0, r, 0), alpha);
            }
        }
    }

    private void smashRibbon(int hand, float sweep, float alpha) {
        if (alpha < 0.05F) return;
        Vec3 pivot = origin.add(0, 1.34, 0).add(front.scale(0.22)).add(right.scale(0.24 * hand));
        float a0 = -1.28F;
        float a1 = Mth.lerp(sweep, -0.20F, 0.96F);
        float outerR = 1.82F + 0.16F * sweep;
        float width = 0.68F;
        Vec3 prevOuter = null, prevInner = null;
        int steps = 14;
        for (int i = 0; i <= steps; i++) {
            float f = i / (float) steps;
            float a = Mth.lerp(f, a0, a1);
            // 从出拳肩高处向身前对侧斜劈压落
            Vec3 dir = front.scale(Mth.cos(a))
                    .subtract(right.scale(hand * Mth.sin(a) * 0.58))
                    .add(0, -Mth.sin(a) * 0.82, 0).normalize();
            Vec3 outer = pivot.add(dir.scale(outerR));
            Vec3 inner = pivot.add(dir.scale(outerR - width));
            if (i > 0) {
                float u0 = (i - 1) / (float) steps;
                vertex(SMASH_ARC, prevOuter, u0, 0, alpha);
                vertex(SMASH_ARC, outer, f, 0, alpha);
                vertex(SMASH_ARC, inner, f, 1, alpha);
                vertex(SMASH_ARC, prevInner, u0, 1, alpha);
            }
            prevOuter = outer;
            prevInner = inner;
        }
    }
}
