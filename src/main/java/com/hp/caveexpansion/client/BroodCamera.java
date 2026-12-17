package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.BroodConfig;
import com.hp.caveexpansion.entity.ForestBroodmother;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderHandEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@Mod.EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class BroodCamera {
    private static ForestBroodmother subject;
    private static boolean playing, sneakDown;
    private static float heading;
    private static float lastMix;

    private BroodCamera() {}

    @SubscribeEvent
    public static void joined(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof ForestBroodmother boss && !playing) {
            subject = boss;
        }
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        if (subject == null) return;
        Minecraft mc = Minecraft.getInstance();
        var player = mc.player;
        boolean sneak = mc.options.keyShift.isDown();
        boolean skip = sneak && !sneakDown;
        sneakDown = sneak;
        // 不接管玩家实体。受击和朝向变化都不打断镜头。
        if (player == null || mc.level != subject.level() || mc.getCameraEntity() != player
                || !subject.isAlive() || !player.isAlive() || player.isSpectator() || player.isSleeping()
                || !BroodConfig.CAMERA.get()
                || player.distanceToSqr(subject) > 16 * 16 || Math.abs(player.getY() - subject.getY()) >= 6
                || playing && skip) {
            stop();
            return;
        }
        if (subject.action() != ForestBroodmother.EMERGE) {
            // 加入世界后，同步数据可能比实体生成包晚到几刻。
            if (playing || subject.tickCount > 12) stop();
            return;
        }
        if (!playing) {
            if (subject.elapsed(0) > 16 || !player.hasLineOfSight(subject)) {
                stop();
                return;
            }
            heading = subject.getYRot();
            playing = true;
            player.displayClientMessage(Component.translatable("message.caveexpansion.brood_skip",
                    mc.options.keyShift.getTranslatedKeyMessage()), true);
        }
    }

    private static void stop() {
        playing = false;
        subject = null;
        lastMix = 0;
    }

    @SubscribeEvent
    public static void hideHand(RenderHandEvent event) {
        if (playing) event.setCanceled(true);
    }

    @SubscribeEvent
    public static void cameraAngles(ViewportEvent.ComputeCameraAngles event) {
        if (playing && lastMix > 0) {
            event.setRoll(event.getRoll() * (1 - lastMix));
        }
    }

    public record Shot(Vec3 position, float yaw, float pitch) {}

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    public static Shot sample(Camera camera, float partial) {
        if (!playing || subject == null || !subject.isAlive()) {
            lastMix = 0;
            return null;
        }
        Minecraft mc = Minecraft.getInstance();
        if (camera != mc.gameRenderer.getMainCamera() || mc.level != subject.level()
                || camera.getEntity() != mc.player || mc.player == null || !mc.player.isAlive()) {
            lastMix = 0;
            return null;
        }
        float t = subject.elapsed(partial);
        float mix = ease(t / 12) * ease((ForestBroodmother.INTRO - t) / 14);
        lastMix = mix;
        if (mix <= 0) return null;
        float orbit = ease((t - 6) / 46);
        float lift = ease((t - 14) / 22);
        float pullback = ease((t - 48) / 16);
        Vec3 center = subject.getPosition(partial);
        Vec3 focus = center.add(0, 0.95 + 0.86 * lift, 0);
        Vec3 bearing = Vec3.directionFromRotation(0, heading - 54 + 66 * orbit);
        Vec3 rail = center.add(bearing.scale(6.6 - 2.35 * orbit + 1.75 * pullback))
                .add(0, 5.15 - 3.88 * orbit + 1.05 * pullback, 0);
        Vec3 eye = camera.getPosition().lerp(rail, mix);
        // 遇到岩壁或树根时缩短镜头。
        var hit = mc.level.clip(new ClipContext(focus, eye, ClipContext.Block.VISUAL,
                ClipContext.Fluid.NONE, mc.player));
        if (hit.getType() != HitResult.Type.MISS) {
            eye = hit.getLocation().add(focus.subtract(eye).normalize().scale(0.28));
        }
        Vec3 direction = focus.subtract(eye);
        float yaw = (float) Mth.atan2(-direction.x, direction.z) * Mth.RAD_TO_DEG;
        float pitch = (float) Mth.atan2(-direction.y, direction.horizontalDistance()) * Mth.RAD_TO_DEG;
        return new Shot(eye, Mth.rotLerp(mix, camera.getYRot(), yaw),
                Mth.lerp(mix, camera.getXRot(), pitch));
    }
}
