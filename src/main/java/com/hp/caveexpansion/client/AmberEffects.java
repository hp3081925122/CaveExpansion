package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.GloamMantleItem;
import com.hp.caveexpansion.entity.UnceasingAnkletItem;
import com.hp.caveexpansion.AetherAmber;
import com.hp.caveexpansion.AmberMotion;
import com.hp.caveexpansion.mixin.AetherArrowAccess;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.ArrayList;
import java.util.List;
import com.hp.caveexpansion.entity.GiantStarMoth;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.ProjectileImpactEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.hp.hpslib.render.vfx.HpsVfxGeometry;
import org.joml.Matrix4f;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class AmberEffects {
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/effect/aether.png");
    private static final RenderType GLOW = RenderType.create("caveexpansion_aether", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 65536, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(ATLAS, false, false))
                    .setTransparencyState(RenderStateShard.LIGHTNING_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL).setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));

    private static final List<Trace> ARROWS = new ArrayList<>();
    private static final List<Flash> FLASHES = new ArrayList<>();
    private static final Vec3 X = new Vec3(1, 0, 0), Y = new Vec3(0, 1, 0), Z = new Vec3(0, 0, 1);
    private static boolean jumpDown;

    static boolean spreadingMantle(Player player) {
        if (!GloamMantleItem.airborne(player)) return false;
        if (Minecraft.getInstance().player == player) return jumpDown && player.getDeltaMovement().y < 0;
        double descent = player.yOld - player.getY();
        return descent > 0.01 && descent < 0.16;
    }
    private final Matrix4f pose;
    private final VertexConsumer out;
    private final Vec3 left, up;

    private record Flash(Level level, Vec3 point, long start, boolean platform) {}
    private static final class Trace {
        final AbstractArrow arrow;
        final Vec3 start;
        Vec3 last;
        Vec3 direction;
        int fade;

        Trace(AbstractArrow arrow) {
            this.arrow = arrow;
            last = start = arrow.position();
            direction = arrow.getDeltaMovement().normalize();
        }

        boolean tick(Level level) {
            if (level != arrow.level()) return true;
            if (fade != 0 || arrow.isRemoved() || ((AetherArrowAccess)arrow).caveexpansion$grounded()) {
                if (fade == 0) {
                    if (!arrow.isRemoved()) last = arrow.position();
                    FLASHES.add(new Flash(level, last, level.getGameTime(), false));
                }
                return ++fade > 4;
            }
            var v = arrow.getDeltaMovement();
            if (v.lengthSqr() > 0.0001) direction = v.normalize();
            last = arrow.position();
            return false;
        }
    }

    private AmberEffects(RenderLevelStageEvent event, VertexConsumer out) {
        this.out = out;
        pose = event.getPoseStack().last().pose();
        left = new Vec3(event.getCamera().getLeftVector());
        up = new Vec3(event.getCamera().getUpVector());
    }

    public static void track(AbstractArrow arrow) {
        ARROWS.removeIf(trace -> trace.arrow == arrow);
        ARROWS.add(new Trace(arrow));
    }

    private static boolean isTracked(AbstractArrow arrow) {
        for (var trace : ARROWS) {
            if (trace.arrow == arrow) return true;
        }
        return false;
    }

    @SubscribeEvent
    public static void impact(ProjectileImpactEvent event) {
        // 客户端 LivingEntity.hurt 恒返回 false，会导致穿透箭在本地误判反弹并使尾迹倒转；实体命中交由服务端权威结算。
        if (event.getRayTraceResult().getType() == HitResult.Type.ENTITY
                && event.getProjectile() instanceof AbstractArrow arrow
                && arrow.level().isClientSide
                && arrow.getPierceLevel() > 0
                && (isTracked(arrow) || arrow.isNoGravity() && arrow.getPierceLevel() == Byte.MAX_VALUE)) {
            event.setCanceled(true);
        }
    }

    public static void step(Player player) {
        FLASHES.add(new Flash(player.level(), player.position(), player.level().getGameTime(), true));
    }

    public static void spark(Level level, Vec3 point) {
        if (FLASHES.size() < 96) FLASHES.add(new Flash(level, point, level.getGameTime(), false));
    }

    public static void lift(Player player, double ceiling) {
        var v = player.getDeltaMovement();
        double speed = player.isShiftKeyDown() ? -0.23 : Minecraft.getInstance().options.keyJump.isDown() ? 0.30 : 0;
        player.setDeltaMovement(v.x, Math.min(speed, ceiling - player.getY()), v.z);
    }

    @SubscribeEvent
    public static void input(MovementInputUpdateEvent event) {
        // 在本刻执行普通跳跃之前记录按键边沿，服务端再独立检查装备和空中状态。
        Player player = event.getEntity();
        if (player.isSprinting() && !player.isPassenger() && !player.getAbilities().flying
                && (player.isShiftKeyDown() || (event.getInput().forwardImpulse == 0 && event.getInput().leftImpulse == 0))
                && UnceasingAnkletItem.equipped(player)) {
            player.setSprinting(false);
        }
        boolean pressed = event.getInput().jumping;
        if (player.getVehicle() instanceof GiantStarMoth moth) {
            moth.setClimbing(pressed);
            var mc = Minecraft.getInstance();
            var window = mc.getWindow().getWindow();
            // 读取物理按键，不让切换疾跑模式锁住下降。
            boolean down = mc.screen == null && mc.isWindowActive()
                    && (InputConstants.isKeyDown(window, InputConstants.KEY_LCONTROL)
                    || InputConstants.isKeyDown(window, InputConstants.KEY_RCONTROL));
            if (moth.setDescending(down)) {
                PacketDistributor.sendToServer(new AmberMotion.MothDescent(moth.getId(), down));
            }
        }
        boolean mantle = pressed && GloamMantleItem.equipped(player);
        boolean key = mantle || pressed && player.getItemBySlot(EquipmentSlot.CHEST).is(AetherAmber.CHEST.get());
        if (mantle) GloamMantleItem.glide(player);
        if (key != jumpDown) {
            jumpDown = key;
            PacketDistributor.sendToServer(new AmberMotion.Jump(key, !player.onGround()));
        }
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        var mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            jumpDown = false;
            ARROWS.clear();
            FLASHES.clear();
            return;
        }
        if (mc.isPaused()) return;
        ARROWS.removeIf(t -> t.tick(mc.level));
        FLASHES.removeIf(f -> f.level != mc.level || mc.level.getGameTime() - f.start >= 12);
    }

    @SubscribeEvent
    public static void draw(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ARROWS.isEmpty() && FLASHES.isEmpty()) return;
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        var buffers = mc.renderBuffers().bufferSource();
        Vec3 eye = event.getCamera().getPosition();
        float delta = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var fx = new AmberEffects(event, buffers.getBuffer(GLOW));
        for (var t : ARROWS) {
            if (t.arrow.level() != mc.level || t.last.distanceToSqr(eye) > 128 * 128) continue;
            Vec3 head = t.fade == 0 ? t.arrow.getPosition(delta) : t.last;
            float fade = t.fade == 0 ? 1 : Math.max(0, 1 - (t.fade - 1 + delta) / 4);
            // 长度取本帧插值后的飞行距离，并在弓前留出净空。
            double length = Math.min(6.5, head.subtract(t.start).length() - 1.15);
            fx.trail(head.subtract(eye).add(0, 0.1, 0), t.direction, length, t.arrow.tickCount + delta, fade);
        }
        for (var f : FLASHES) {
            if (f.level != mc.level || f.point.distanceToSqr(eye) > 80 * 80) continue;
            float age = (mc.level.getGameTime() - f.start + delta) / 12;
            if (age < 0 || age >= 1) continue;
            Vec3 pos = f.point.subtract(eye);
            if (f.platform) {
                double r = 0.48 + 0.46 * age;
                fx.sprite(pos, X.scale(r), Z.scale(r), 3, 0xD8A1FF, 1 - age);
                fx.sprite(pos.add(0, 0.015, 0), X.scale(r * 0.65), Z.scale(r * 0.65), 3, 0xFFCE6F, 1 - age);
            } else {
                double r = 0.24 * Math.sin(age * Math.PI);
                fx.sprite(pos.add(0, age * 0.72, 0), fx.left.scale(r), fx.up.scale(r * 1.5), 1, 0xFFE39C, 1 - age);
            }
        }
        buffers.endBatch(GLOW);
    }

    private void trail(Vec3 head, Vec3 axis, double length, float time, float alpha) {
        if (length < 0.02 || alpha <= 0) return;
        Vec3 side = axis.cross(Math.abs(axis.y) > 0.96 ? X : Y).normalize();
        Vec3 normal = side.cross(axis);
        Vec3 toEye = axis.cross(head);
        Vec3 width = toEye.lengthSqr() < 0.0001 ? side : toEye.normalize();
        Vec3 tail = head.subtract(axis.scale(length));
        // 渐细的金色箭芯、两股反相螺旋和依次退去的菱形光环共用局部坐标轴。
        ribbon(head, tail, width.scale(0.25), width.scale(0.01), 0xAD6AFF, 0x542ABF, alpha * 0.74F, 0);
        ribbon(head, tail, width.scale(0.085), width.scale(0.005), 0xFFF6CC, 0xFFAE47, alpha, 0);
        for (int strand = 0; strand < 2; strand++) {
            Vec3 last = head;
            Vec3 w = width.scale(0.035);
            int tint = strand == 0 ? 0xFFD064 : 0xCE91FF;
            for (int i = 1; i <= 24; i++) {
                float t = i / 24F;
                double angle = strand * Math.PI + 12 * t - time * 0.62;
                double radius = Math.sin(t * Math.PI) * 0.20;
                Vec3 offset = side.scale(Math.cos(angle)).add(normal.scale(Math.sin(angle)));
                Vec3 p = head.subtract(axis.scale(t * length)).add(offset.scale(radius));
                Vec3 next = width.scale(0.055 * (1 - t));
                ribbon(last, p, w, next, tint, tint, alpha * (1.04F - t), alpha * (1 - t));
                if (i % 6 == 3) sprite(p, left.scale(0.085), up.scale(0.13), 2, tint, alpha * (1 - t));
                last = p;
                w = next;
            }
        }
        for (int i = 0; i < 2; i++) {
            double angle = time * 0.23 + i * Math.PI / 4;
            double r = 0.26 + 0.13 * i;
            Vec3 a = side.scale(Math.cos(angle)).add(normal.scale(Math.sin(angle))).scale(r);
            sprite(head.subtract(axis.scale(length * (0.08 + i * 0.23))), a, axis.cross(a), 3,
                    i == 0 ? 0xFFE59C : 0xBA7DFF, alpha * 0.86F);
        }
        sprite(head, left.scale(0.32), up.scale(0.32), 1, 0xFFF1AE, alpha);
    }

    private void ribbon(Vec3 a, Vec3 b, Vec3 w, Vec3 end, int first, int last, float startAlpha, float endAlpha) {
        vertex(a.add(w), 0, 0, 0, first, startAlpha);
        vertex(b.add(end), 0, 1, 0, last, endAlpha);
        vertex(b.subtract(end), 0, 1, 1, last, endAlpha);
        vertex(a.subtract(w), 0, 0, 1, first, startAlpha);
    }

    private void sprite(Vec3 center, Vec3 a, Vec3 b, int tile, int color, float alpha) {
        vertex(center.subtract(a).add(b), tile, 0, 0, color, alpha);
        vertex(center.add(a).add(b), tile, 1, 0, color, alpha);
        vertex(center.add(a).subtract(b), tile, 1, 1, color, alpha);
        vertex(center.subtract(a).subtract(b), tile, 0, 1, color, alpha);
    }

    private void vertex(Vec3 p, int tile, float u, float v, int color, float alpha) {
        out.addVertex(pose, (float)p.x, (float)p.y, (float)p.z)
                .setUv((tile * 32 + 0.5F + 31 * u) / 128, (0.5F + 31 * v) / 32)
                .setColor(HpsVfxGeometry.argb(color, alpha)).setLight(LightTexture.FULL_BRIGHT);
    }
}
