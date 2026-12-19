package com.hp.caveexpansion.client;

import com.hp.caveexpansion.Caveexpansion;
import com.hp.caveexpansion.OssuarySea;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.FogRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.material.FogType;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = Caveexpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE, value = Dist.CLIENT)
public final class OssuaryAtmosphere {
    private static float mist, flood;

    private OssuaryAtmosphere() {}

    static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Caveexpansion.TIDE_MINNOW.get(), sprites ->
                (type, level, x, y, z, vx, vy, vz) -> new Minnow(level, sprites, x, y, z, vx, vz));
    }

    @SubscribeEvent
    public static void tick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        var mc = Minecraft.getInstance();
        var level = mc.level;
        if (level == null || mc.player == null) {
            mist = flood = 0;
            return;
        }
        if (mc.isPaused()) return;
        var camera = mc.gameRenderer.getMainCamera();
        var pos = camera.getBlockPosition();
        boolean inSea = camera.isInitialized() && pos.getY() <= 48 && level.isLoaded(pos)
                && level.getBiome(pos).is(Caveexpansion.OSSUARY_SEA);
        boolean high = inSea && OssuarySea.highTide(level);
        mist = Mth.approach(mist, inSea ? 1 : 0, 0.055F);
        flood = Mth.approach(flood, high ? 1 : 0, 0.025F);
        if (!high || level.getGameTime() % 28 != 0) return;
        // 幽影鱼群只在本机绘制，借同一股横向水流游过，不生成可碰撞的实体。
        var random = level.getRandom();
        var eye = camera.getPosition();
        float angle = camera.getYRot() * Mth.DEG_TO_RAD;
        double dx = -Mth.cos(angle), dz = -Mth.sin(angle);
        double distance = 10 + random.nextDouble() * 14;
        double side = random.nextDouble() * 16 - 14;
        double x = eye.x + dz * distance + dx * side;
        double z = eye.z - dx * distance + dz * side;
        double y = eye.y + random.nextDouble() * 11 - 4;
        double speed = 0.12 + 0.065 * random.nextDouble();
        for (int i = 0; i < 6; i++) {
            double px = x - dx * i * 0.83 + random.nextDouble();
            double pz = z - dz * i * 0.83 + random.nextDouble();
            double py = y + random.nextDouble() * 1.6;
            if (level.isEmptyBlock(BlockPos.containing(px, py, pz))) {
                level.addParticle(Caveexpansion.TIDE_MINNOW.get(), px, py, pz, dx * speed, 0, dz * speed);
            }
        }
    }

    private static boolean visible() {
        var player = Minecraft.getInstance().player;
        return mist > 0 && player != null && !player.hasEffect(MobEffects.BLINDNESS) && !player.hasEffect(MobEffects.DARKNESS);
    }

    @SubscribeEvent
    public static void fog(ViewportEvent.RenderFog event) {
        if (event.getType() != FogType.NONE || !visible()) return;
        float far = event.getFarPlaneDistance();
        float near = event.getNearPlaneDistance();
        // 原版低于地平线时绘制一张距镜头四格的黑色天空圆盘，让它融进远处的海雾。
        if (event.getMode() == FogRenderer.FogMode.FOG_SKY) {
            event.setFarPlaneDistance(Mth.lerp(mist, far, Math.min(3.5F, far)));
            event.setNearPlaneDistance(Mth.lerp(mist, near, Math.min(0, near)));
            event.setCanceled(true);
            return;
        }
        // 只压缩空气中的远景，保留其他效果已经缩短的视距。
        event.setFarPlaneDistance(Mth.lerp(mist, far, Math.min(far, 122 - 22 * flood)));
        event.setNearPlaneDistance(Mth.lerp(mist, near, Math.min(near, 17 - 8 * flood)));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void color(ViewportEvent.ComputeFogColor event) {
        if (event.getCamera().getFluidInCamera() != FogType.NONE || !visible()) return;
        event.setRed(Mth.lerp(mist, event.getRed(), 0.058F + 0.012F * flood));
        event.setGreen(Mth.lerp(mist, event.getGreen(), 0.113F + 0.115F * flood));
        event.setBlue(Mth.lerp(mist, event.getBlue(), 0.166F + 0.135F * flood));
    }

    private static final class Minnow extends TextureSheetParticle {
        private static boolean loggedMirror;
        private final float phase;
        private final Vector3f normal = new Vector3f();
        private boolean mirrored;
        private float heading;

        Minnow(ClientLevel level, SpriteSet sprites, double x, double y, double z, double vx, double vz) {
            super(level, x, y, z);
            pickSprite(sprites);
            hasPhysics = false;
            friction = 1;
            lifetime = 90 + random.nextInt(35);
            quadSize = 0.33F + random.nextFloat() * 0.21F;
            phase = random.nextFloat() * Mth.TWO_PI;
            xd = vx;
            zd = vz;
            setAlpha(0);
        }

        @Override public void tick() {
            oRoll = roll;
            roll = 0.09F * Mth.sin(phase + age * 0.19F);
            yd = 0.02 * Mth.sin(phase + age * 0.1F);
            super.tick();
            setAlpha(Mth.clamp(Math.min(age, lifetime - age) / 20.0F, 0, 1) * flood * 0.62F);
        }

        @Override
        public void render(VertexConsumer buffer, Camera camera, float partialTick) {
            var eye = camera.getPosition();
            // 位移与视线的叉积同时计入透视缩短，鱼游向镜头时也能沿画面中的轨迹转向。
            normal.set((float)(x - xo), (float)(y - yo), (float)(z - zo))
                    .cross((float)(x - eye.x), (float)(y - eye.y), (float)(z - eye.z));
            float right = normal.dot(camera.getUpVector());
            float up = normal.dot(camera.getLeftVector());
            if (right * right + up * up > 1.0E-6F) {
                // 原图鱼头朝右。近乎竖直时保持上次的翻面，避免背鳍来回跳动。
                if (Math.abs(right) > 0.04F * Math.abs(up)) mirrored = right < 0;
                heading = (float)(mirrored ? Mth.atan2(-up, -right) : Mth.atan2(up, right));
                if (mirrored && !loggedMirror) {
                    loggedMirror = true;
                    LogUtils.getLogger().debug("[Cave Expansion] Mirrored tide minnow: right={}, up={}, heading={}", right, up, heading);
                }
            }
            // 旧版粒子贴图的横轴与新版相反，游向和摆动合成后要一起反转滚转角。
            float previous = oRoll;
            float current = roll;
            float sway = current == 0 ? 0 : Mth.lerp(partialTick, previous, current);
            oRoll = roll = -(heading + sway);
            try {
                super.render(buffer, camera, partialTick);
            } finally {
                oRoll = previous;
                roll = current;
            }
        }

        @Override protected float getU0() { return mirrored ? super.getU1() : super.getU0(); }
        @Override protected float getU1() { return mirrored ? super.getU0() : super.getU1(); }

        @Override public int getLightColor(float partialTick) { return LightTexture.FULL_BRIGHT; }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT; }
    }
}
