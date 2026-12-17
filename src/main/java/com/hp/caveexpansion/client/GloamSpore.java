package com.hp.caveexpansion.client;

import com.hp.caveexpansion.Caveexpansion;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.SingleQuadParticle;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.LightCoordsUtil;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;

@EventBusSubscriber(modid = Caveexpansion.MOD_ID, value = Dist.CLIENT)
public final class GloamSpore extends SingleQuadParticle {
    private final double phase;

    private GloamSpore(ClientLevel level, double x, double y, double z, TextureAtlasSprite sprite) {
        super(level, x, y, z, sprite);
        hasPhysics = false;
        friction = 1;
        lifetime = 80 + random.nextInt(61);
        phase = random.nextDouble() * Math.PI * 2;
        quadSize = 0.035F + random.nextFloat() * 0.046F;
        yd = -0.006 - random.nextDouble() * 0.012;
        setAlpha(0);
    }

    @SubscribeEvent
    public static void register(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Caveexpansion.SPORE.get(), sprites ->
                (type, level, x, y, z, vx, vy, vz, random) -> new GloamSpore(level, x, y, z, sprites.get(random)));
    }

    @Override
    public void tick() {
        double angle = phase + age * 0.042;
        xd = 0.011 * Math.cos(angle);
        zd = 0.009 * Math.sin(angle);
        super.tick();
        float fade = Math.min(1, Math.max(0, Math.min(age, lifetime - age)) / 16.0F);
        setAlpha(fade * (0.76F + 0.21F * (float) Math.sin(2 * angle)));
    }

    @Override
    protected int getLightCoords(float partialTick) {
        return LightCoordsUtil.FULL_BRIGHT;
    }

    @Override
    protected SingleQuadParticle.Layer getLayer() {
        return SingleQuadParticle.Layer.TRANSLUCENT;
    }
}
