package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.SeaChampion;
import com.hp.caveexpansion.entity.TidalCast;
import com.hp.caveexpansion.entity.TideMove;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Collections;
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
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import org.joml.Matrix4f;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.entity.TideMove.*;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class TideCombatEffects {
    private static final Set<SeaChampion> ACTIVE = Collections.newSetFromMap(new WeakHashMap<>());
    private static final ResourceLocation RUNE = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/effect/ossuary_rune.png");
    private static final RenderType MARKS = RenderType.create("ossuary_moves", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 65536, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(RUNE, false, false))
                    .setCullState(RenderStateShard.NO_CULL).setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setLightmapState(RenderStateShard.LIGHTMAP).setWriteMaskState(RenderStateShard.COLOR_WRITE)
                    .setOutputState(RenderStateShard.PARTICLES_TARGET).createCompositeState(false));
    private final Matrix4f pose;
    private final VertexConsumer out;
    private final TideMove skill;
    private final int color;
    private final float age, opacity, charge;
    private final boolean launched;

    private TideCombatEffects(Matrix4f pose, VertexConsumer out, TideMove skill, int color, float age) {
        this.pose = pose;
        this.out = out;
        this.skill = skill;
        this.color = color;
        this.age = age;
        launched = age >= skill.wind;
        opacity = Mth.clamp(1 - Math.max(0, age - skill.wind - skill.duration) / 6, 0, 1);
        charge = Mth.clamp(age / skill.wind, 0, 1);
    }

    static void bell(Matrix4f pose, MultiBufferSource buffers, TidalCast cast, float time) {
        double size = cast.distance(time);
        float fade = Mth.clamp(1 - (time - cast.endTime()) / cast.technique().linger, 0, 1);
        var fx = new TideCombatEffects(pose, buffers.getBuffer(MARKS), TOLL, 0xFFCF66, TOLL.wind + time);
        Vec3 facing = Vec3.directionFromRotation(0, time * 2);
        fx.arc(Vec3.ZERO, facing, Math.max(0, size - 0.28), size, Mth.PI, fade);
        fx.arc(new Vec3(0, 0.28, 0), facing, size * 0.8, size * 0.8 + 0.08, Mth.PI, fade * 0.72F);
        for (int i = 0; i < 12; i++) {
            var along = facing.yRot(i * Mth.TWO_PI / 12);
            var at = along.scale(size);
            fx.plume(at, along, 0.25, fade * 0.84);
            if (size > 2) fx.rune(at.scale(0.89), along, 0.34, fade);
        }
    }

    @SubscribeEvent
    public static void enter(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof SeaChampion boss) ACTIVE.add(boss);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof SeaChampion boss) ACTIVE.remove(boss);
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        var mc = Minecraft.getInstance();
        Vec3 eye = event.getCamera().getPosition();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var buffers = mc.renderBuffers().bufferSource();
        for (var boss : ACTIVE) {
            if (!boss.isAlive() || boss.level() != mc.level || boss.distanceToSqr(eye) > 56 * 56 || boss.move() == IDLE) continue;
            float time = boss.elapsed() + partial;
            if (time >= boss.move().wind + boss.move().duration + 6) continue;
            var fx = new TideCombatEffects(event.getPoseStack().last().pose(), buffers.getBuffer(MARKS),
                    boss.move(), boss.kind().tint, time);
            var center = boss.origin().subtract(eye).add(0, 0.085, 0);
            var mark = boss.mark().subtract(eye).add(0, 0.086, 0);
            if (fx.skill == WAKE || fx.skill == CHANGE) fx.rise(center, boss.forward());
            else {
                fx.skill.zones(center, boss.forward(), mark, time, boss.phase(), fx::shape);
                if (fx.skill.dash() && fx.launched) {
                    var along = boss.getPosition(partial).subtract(eye);
                    fx.plume(along, boss.forward(), 1.18, 1.7);
                }
            }
        }
        buffers.endBatch(MARKS);
    }

    private void rise(Vec3 center, Vec3 forward) {
        var facing = forward.yRot(charge * Mth.PI);
        double r = 1.85 + charge * 2;
        arc(center, facing, r - 0.15, r, Mth.PI, 0.85F);
        arc(center, facing, r + 0.2, r + 0.26, Mth.PI, 0.58F);
        for (int i = 0; i < 8; i++) {
            Vec3 radial = facing.yRot(i * Mth.TWO_PI / 8);
            var spot = center.add(radial.scale(r));
            rune(spot, radial, 0.48, 0.9F);
            plume(spot, radial, 0.3, 1.9 * Mth.sin(charge * Mth.PI));
        }
    }

    private void shape(Zone zone) {
        Vec3 at = zone.center(), f = zone.front(), side = new Vec3(f.z, 0, -f.x);
        float size = zone.reach(), width = zone.width();
        float band = launched ? 0.22F : 0.075F + 0.05F * charge;
        float tint = launched ? 0.42F : 0.11F + 0.12F * charge;
        switch (zone.shape()) {
            case LANE -> {
                var half = f.scale(size * 0.5);
                Vec3 mid = at.add(half), edge = side.scale(width);
                plane(mid, half, edge, tint);
                plane(mid.add(edge), half, side.scale(band), 0.96F);
                plane(mid.subtract(edge), half, side.scale(band), 0.96F);
                for (int i = 0; i < 4; i++) {
                    double along = (i + (charge * 2 % 1)) * 0.25 * size;
                    Vec3 tip = at.add(f.scale(along));
                    rune(tip, f, Math.min(width * 0.72, 0.64), 0.82F);
                    if (launched && !skill.dash()) plume(tip, f, 0.46, skill == RIBS ? 1.74 : 0.75);
                }
                if (launched && !skill.dash()) {
                    plane(mid.add(0, 0.36, 0), half, new Vec3(0, 0.36, 0), 0.36F);
                }
            }
            case DISC -> {
                arc(at, f, 0, size, Mth.PI, tint);
                arc(at, f, size - band, size, Mth.PI, 1);
                if (!launched) arc(at, f, size * (1 - charge), size * (1 - charge) + 0.075, Mth.PI, 0.87F);
                rune(at, f.yRot(age * 0.046F), 0.72, 0.96F);
                if (launched) plume(at, f, size * 0.8, 4.75);
                else {
                    double height = 0.55 + (1 - charge) * 5;
                    plume(at.add(0, height, 0), f, 0.27, 0.95);
                }
            }
            case SWEEP -> {
                arc(at, f, 0, size, width, tint);
                arc(at, f, size - band, size, width, 1);
                for (int sign = -1; sign <= 1; sign += 2) {
                    Vec3 half = f.yRot(width * sign).scale(size * 0.5);
                    plane(at.add(half), half, new Vec3(half.z, 0, -half.x).normalize().scale(0.065), 0.9F);
                }
                if (launched) arc(at.add(0, 0.85, 0), f, size * 0.3, size, width, 0.66F);
            }
            case RING -> {
                if (skill.wave() && !launched) {
                    arc(at, f, skill.reach - 0.08, skill.reach, Mth.PI, 0.67F);
                    float display = Mth.lerp(skill == RETURN_TOLL ? 1 - charge : charge, 1, 4);
                    arc(at, f, display - 0.12, display, Mth.PI, 0.85F);
                }
                arc(at, f, size - width, size + width, Mth.PI, tint);
                arc(at, f, size + width - band, size + width, Mth.PI, 1);
                if (size > width) arc(at, f, size - width, size - width + band, Mth.PI, 0.95F);
                if (launched) {
                    arc(at.add(0, 0.42, 0), f, size - 0.12, size + 0.12, Mth.PI, 0.77F);
                    for (int i = 0; i < 12; i++) {
                        Vec3 radial = f.yRot(i * Mth.PI / 6);
                        plume(at.add(radial.scale(size)), radial, 0.4, skill.wave() ? 0.74 : 2.7);
                    }
                }
            }
        }
    }

    private void arc(Vec3 center, Vec3 facing, double inner, double outer, float angle, float alpha) {
        int pieces = angle < 2 ? 20 : 56;
        Vec3 a = facing.yRot(-angle);
        for (int i = 1; i <= pieces; i++) {
            Vec3 b = facing.yRot((2F * i / pieces - 1) * angle);
            solid(center.add(a.scale(inner)), center.add(a.scale(outer)), center.add(b.scale(outer)), center.add(b.scale(inner)), alpha);
            a = b;
        }
    }

    private void plume(Vec3 base, Vec3 axis, double radius, double height) {
        Vec3 side = new Vec3(axis.z, 0, -axis.x).scale(radius);
        var top = base.add(0, height, 0);
        var mid = base.add(0, height * 0.31, 0);
        solid(base, mid.subtract(side), top, mid.add(side), 0.85F);
        var cross = axis.scale(radius * 0.8);
        solid(base, mid.subtract(cross), top, mid.add(cross), 0.77F);
    }

    private void plane(Vec3 center, Vec3 a, Vec3 b, float alpha) {
        solid(center.add(a).add(b), center.subtract(a).add(b), center.subtract(a).subtract(b), center.add(a).subtract(b), alpha);
    }

    private void solid(Vec3 a, Vec3 b, Vec3 c, Vec3 d, float alpha) {
        point(a, 0.48F, 0.48F, alpha);
        point(b, 0.48F, 0.48F, alpha);
        point(c, 0.48F, 0.48F, alpha);
        point(d, 0.48F, 0.48F, alpha);
    }

    private void rune(Vec3 at, Vec3 dir, double width, float alpha) {
        var x = new Vec3(dir.z, 0, -dir.x).scale(width);
        var z = dir.scale(width);
        point(at.subtract(x).add(z), 0, 0, alpha);
        point(at.add(x).add(z), 1, 0, alpha);
        point(at.add(x).subtract(z), 1, 1, alpha);
        point(at.subtract(x).subtract(z), 0, 1, alpha);
    }

    private void point(Vec3 p, float u, float v, float alpha) {
        out.addVertex(pose, (float)p.x, (float)p.y, (float)p.z).setUv(u, v)
                .setColor(color >> 16 & 255, color >> 8 & 255, color & 255, (int)(255 * alpha * opacity))
                .setLight(LightTexture.FULL_BRIGHT);
    }
}
