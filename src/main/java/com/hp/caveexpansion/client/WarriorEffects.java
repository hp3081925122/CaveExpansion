package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.MosskinWarrior;
import com.hp.caveexpansion.entity.WarriorSpear;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Collections;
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
import static com.hp.caveexpansion.entity.MosskinWarrior.*;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class WarriorEffects {
    private static final Set<MosskinWarrior> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final Set<WarriorSpear> SPEARS = Collections.newSetFromMap(new WeakHashMap<>());
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/effect/mosskin_warrior.png");
    private static final RenderType STARVINE = RenderType.create("mosskin_warrior_fx", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 16384, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(ATLAS, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL).setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));

    private record Tile(int x, int y, int w, int h) {}
    private static final Tile SLASH_ARC = new Tile(0, 0, 64, 24),
            THRUST_LANCE = new Tile(0, 24, 48, 16),
            STAR_SPARK = new Tile(48, 24, 16, 16),
            SHIELD_CREST = new Tile(0, 40, 24, 24),
            AMBER_SPARK = new Tile(24, 40, 16, 16);

    private final Matrix4f pose;
    private final VertexConsumer out;
    private final Vec3 origin, front, right;

    private WarriorEffects(Matrix4f pose, VertexConsumer out, Vec3 origin, Vec3 front) {
        this.pose = pose;
        this.out = out;
        this.origin = origin;
        this.front = front;
        // 平面右向量（与朝向垂直），配合上向量构成三维局部坐标系。
        this.right = new Vec3(-front.z, 0, front.x);
    }

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof MosskinWarrior warrior) ACTIVE.add(warrior);
        if (event.getLevel().isClientSide && event.getEntity() instanceof WarriorSpear spear) SPEARS.add(spear);
    }

    @SubscribeEvent
    public static void left(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof MosskinWarrior warrior) ACTIVE.remove(warrior);
        if (event.getLevel().isClientSide && event.getEntity() instanceof WarriorSpear spear) SPEARS.remove(spear);
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty() && SPEARS.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buffers = mc.renderBuffers().bufferSource();
        Matrix4f matrix = event.getPoseStack().last().pose();
        boolean drawn = false;

        for (var warrior : ACTIVE) {
            if (warrior.level() != mc.level || !warrior.isAlive() || warrior.defeated()
                    || warrior.distanceToSqr(eye) > 36 * 36) continue;
            int action = warrior.action();
            if (action == IDLE || action == BOW) continue;
            float yaw = Mth.rotLerp(partial, warrior.yBodyRotO, warrior.yBodyRot);
            Vec3 dir = Vec3.directionFromRotation(0, yaw);
            var fx = new WarriorEffects(matrix, buffers.getBuffer(STARVINE),
                    warrior.getPosition(partial).subtract(eye), dir);
            float t = warrior.elapsed(partial);
            switch (action) {
                case SLASH -> fx.slash(t);
                case THRUST -> fx.thrust(t);
                case THROW -> fx.hurl(t);
                case BLOCK -> fx.guardGlint(t);
                case PARRY -> fx.parry(t);
            }
            drawn = true;
        }

        for (var spear : SPEARS) {
            if (spear.level() != mc.level || spear.isRemoved() || spear.distanceToSqr(eye) > 40 * 40) continue;
            Vec3 vel = spear.getDeltaMovement();
            if (vel.lengthSqr() < 0.02) continue;
            Vec3 dir = vel.normalize();
            Vec3 side = new Vec3(-dir.z, 0, dir.x);
            side = side.lengthSqr() < 1e-4 ? new Vec3(1, 0, 0) : side.normalize();
            Vec3 up = side.cross(dir).normalize();
            var fx = new WarriorEffects(matrix, buffers.getBuffer(STARVINE),
                    spear.getPosition(partial).subtract(eye).add(0, 0.15, 0), dir);
            Vec3 center = fx.origin.subtract(dir.scale(0.35));
            fx.quad(THRUST_LANCE, center, dir.scale(0.85), side.scale(0.24), 0.86F);
            fx.quad(THRUST_LANCE, center, dir.scale(0.85), up.scale(0.24), 0.86F);
            drawn = true;
        }

        if (drawn) buffers.endBatch(STARVINE);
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

    private void quad(Tile tile, Vec3 center, Vec3 halfRight, Vec3 halfUp, float alpha) {
        if (alpha < 0.05F) return;
        Vec3 leftEdge = center.subtract(halfRight), rightEdge = center.add(halfRight);
        vertex(tile, leftEdge.add(halfUp), 0, 0, alpha);
        vertex(tile, rightEdge.add(halfUp), 1, 0, alpha);
        vertex(tile, rightEdge.subtract(halfUp), 1, 1, alpha);
        vertex(tile, leftEdge.subtract(halfUp), 0, 1, alpha);
    }

    // 沿右高左低的斜劈平面铺设像素弧光带，使 2 刻高速挥斩拥有清晰的星银青玉轨迹。
    private void slash(float t) {
        if (t >= 2.6F && t < 5.6F) {
            float glint = Mth.sin(Mth.PI * unit((t - 2.6F) / 3.0F));
            Vec3 tip = origin.add(right.scale(0.72)).add(front.scale(-0.15)).add(0, 1.88, 0);
            quad(STAR_SPARK, tip, right.scale(0.28F * glint), new Vec3(0, 0.28F * glint, 0), 0.92F * glint);
        }
        if (t < 5.0F || t >= 12.2F) return;
        float sweep = unit((t - 5.0F) / 2.2F);
        float alpha = unit((t - 4.8F) / 1.2F) * unit((12.2F - t) / 4.5F);
        if (alpha < 0.05F) return;

        float startAngle = -1.25F;
        float endAngle = Mth.lerp(sweep, -0.35F, 1.28F);
        float outerRadius = 2.05F + 0.22F * sweep;
        float width = 0.72F;
        Vec3 pivot = origin.add(0, 1.06, 0).add(front.scale(0.22));
        Vec3 prevOuter = null, prevInner = null;
        int steps = 14;
        for (int i = 0; i <= steps; i++) {
            float f = i / (float) steps;
            float a = Mth.lerp(f, startAngle, endAngle);
            // 从右肩上方斜劈至左腰前下方
            Vec3 radial = front.scale(Mth.cos(a)).subtract(right.scale(Mth.sin(a)));
            double slantY = 0.42 * (0.45 - f);
            Vec3 outer = pivot.add(radial.scale(outerRadius)).add(0, slantY, 0);
            Vec3 inner = pivot.add(radial.scale(outerRadius - width)).add(0, slantY * 0.72, 0);
            if (i > 0) {
                float u0 = 1.0F - (i - 1) / (float) steps;
                float u1 = 1.0F - f;
                vertex(SLASH_ARC, prevOuter, u0, 0, alpha);
                vertex(SLASH_ARC, outer, u1, 0, alpha);
                vertex(SLASH_ARC, inner, u1, 1, alpha);
                vertex(SLASH_ARC, prevInner, u0, 1, alpha);
            }
            prevOuter = outer;
            prevInner = inner;
        }
        sparks(pivot.add(front.scale(1.65)), t - 6.6F, 5, 0.75F);
    }

    // 沉腰蓄力时矛尖凝聚星银寒芒，突刺瞬间向前射出十字交叉的像素破风锋锥。
    private void thrust(float t) {
        if (t >= 2.4F && t < 5.4F) {
            float pulse = Mth.sin(Mth.PI * unit((t - 2.4F) / 3.0F));
            Vec3 tip = origin.add(right.scale(0.46)).add(front.scale(0.62)).add(0, 0.96, 0);
            quad(STAR_SPARK, tip, right.scale(0.30F * pulse), new Vec3(0, 0.30F * pulse, 0), 0.95F * pulse);
        }
        if (t < 5.0F || t >= 11.8F) return;
        float surge = unit((t - 5.0F) / 2.0F);
        float alpha = unit((t - 4.9F) / 1.0F) * unit((11.8F - t) / 4.2F);
        double dist = Mth.lerp(surge, 1.05, 2.28);
        Vec3 center = origin.add(0, 1.02, 0).add(right.scale(0.14 * (1 - surge))).add(front.scale(dist));
        Vec3 halfForward = front.scale(0.96 + 0.32 * surge);
        quad(THRUST_LANCE, center, halfForward, new Vec3(0, 0.30, 0), alpha);
        quad(THRUST_LANCE, center, halfForward, right.scale(0.30), alpha);

        if (t >= 6.4F && t < 10.4F) {
            float flash = 1.0F - unit((t - 6.4F) / 4.0F);
            Vec3 tip = center.add(halfForward.scale(0.88));
            quad(STAR_SPARK, tip, right.scale(0.38F * flash), new Vec3(0, 0.38F * flash, 0), flash);
        }
    }

    private void hurl(float t) {
        if (t >= 5.0F && t < 9.4F) {
            float pulse = Mth.sin(Mth.PI * unit((t - 5.0F) / 4.4F));
            Vec3 tip = origin.add(right.scale(0.55)).add(front.scale(0.45)).add(0, 1.74, 0);
            quad(STAR_SPARK, tip, right.scale(0.30F * pulse), new Vec3(0, 0.30F * pulse, 0), 0.90F * pulse);
        }
        if (t >= 9.2F && t < 14.2F) {
            float surge = unit((t - 9.2F) / 2.2F);
            float alpha = unit((14.2F - t) / 3.5F);
            Vec3 launchAxis = front.add(0, -0.10, 0).normalize();
            Vec3 center = origin.add(0, 1.48, 0).add(right.scale(0.22)).add(launchAxis.scale(0.95 + 1.15 * surge));
            quad(THRUST_LANCE, center, launchAxis.scale(0.88), new Vec3(0, 0.26, 0), alpha);
            quad(THRUST_LANCE, center, launchAxis.scale(0.88), right.scale(0.26), alpha);
        }
    }

    private void guardGlint(float t) {
        if (t < 0.4F || t >= 4.8F) return;
        float flash = Mth.sin(Mth.PI * unit((t - 0.4F) / 4.4F));
        Vec3 boss = origin.add(front.scale(0.68)).subtract(right.scale(0.14)).add(0, 1.08, 0);
        quad(STAR_SPARK, boss, right.scale(0.32F * flash), new Vec3(0, 0.32F * flash, 0), 0.85F * flash);
    }

    // 弹反成功时在方盾正前方展开切角星银盾纹冲击波，并迸射铜金与星银火星。
    private void parry(float t) {
        if (t < 0.0F || t >= 8.5F) return;
        float expand = unit(t / 2.4F);
        float alpha = unit(1.0F - (t - 1.5F) / 7.0F);
        float size = 0.46F + 0.44F * expand;
        Vec3 shieldFace = origin.add(front.scale(0.82 + 0.34 * expand)).subtract(right.scale(0.12)).add(0, 1.12, 0);
        quad(SHIELD_CREST, shieldFace, right.scale(size), new Vec3(0, size, 0), alpha);
        if (t < 4.5F) {
            float core = 1.0F - t / 4.5F;
            quad(STAR_SPARK, shieldFace.add(front.scale(0.06)), right.scale(0.42F * core), new Vec3(0, 0.42F * core, 0), core);
        }
        sparks(shieldFace, t, 6, 0.92F);
    }

    private void sparks(Vec3 at, float age, int count, float scale) {
        if (age < 0.0F || age >= 6.5F) return;
        float f = age / 6.5F;
        float alpha = 1.0F - f;
        for (int i = 0; i < count; i++) {
            float angle = (i - (count - 1) * 0.5F) * 0.62F;
            Vec3 spread = front.scale(0.45 + 0.75 * f).add(right.scale(Mth.sin(angle) * 0.95 * f * scale))
                    .add(0, (0.48 * Mth.cos(angle * 0.7F) * f - 0.52 * f * f) * scale, 0);
            Tile sprite = (i & 1) == 0 ? STAR_SPARK : AMBER_SPARK;
            float r = (0.16F - 0.07F * f) * scale;
            quad(sprite, at.add(spread), right.scale(r), new Vec3(0, r, 0), alpha);
        }
    }
}
