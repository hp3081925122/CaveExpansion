package com.hp.caveexpansion.client;

import com.hp.caveexpansion.Caveexpansion;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterParticleProvidersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Caveexpansion.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class GloamSpore extends TextureSheetParticle {
    private final double phase;

    private GloamSpore(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
        super(level, x, y, z);
        pickSprite(sprites);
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
                (type, level, x, y, z, vx, vy, vz) -> new GloamSpore(level, x, y, z, sprites));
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
    public int getLightColor(float partialTick) {
        return LightTexture.FULL_BRIGHT;
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
