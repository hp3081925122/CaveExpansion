package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.DrakeSkill;
import com.hp.caveexpansion.entity.StarsilverDrake;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import org.hp.hpslib.camera.HpsCameraShake;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class StarsilverDrakeEffects {
    private static final Map<StarsilverDrake, Long> ACTIVE = new WeakHashMap<>();
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/effect/starsilver_drake.png");
    // 利用粒子着色器保留像素贴图的彩色暗边，光影下也走粒子目标。
    private static final RenderType SILVER = RenderType.create("starsilver_drake_vfx", DefaultVertexFormat.PARTICLE,
            VertexFormat.Mode.QUADS, 65536, RenderType.CompositeState.builder()
                    .setShaderState(new RenderStateShard.ShaderStateShard(GameRenderer::getParticleShader))
                    .setTextureState(new RenderStateShard.TextureStateShard(ATLAS, false, false))
                    .setTransparencyState(RenderStateShard.TRANSLUCENT_TRANSPARENCY)
                    .setCullState(RenderStateShard.NO_CULL).setLightmapState(RenderStateShard.LIGHTMAP)
                    .setWriteMaskState(RenderStateShard.COLOR_WRITE).setOutputState(RenderStateShard.PARTICLES_TARGET)
                    .createCompositeState(false));

    @SubscribeEvent
    public static void join(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof StarsilverDrake drake) ACTIVE.put(drake, -1L);
    }

    @SubscribeEvent
    public static void leave(EntityLeaveLevelEvent event) {
        if (event.getLevel().isClientSide && event.getEntity() instanceof StarsilverDrake drake) ACTIVE.remove(drake);
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || ACTIVE.isEmpty()) return;
        var mc = Minecraft.getInstance();
        var eye = event.getCamera().getPosition();
        var buffers = mc.renderBuffers().bufferSource();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        for (var entry : ACTIVE.entrySet()) {
            var boss = entry.getKey();
            if (boss.level() != mc.level || !boss.isAlive() || boss.isInvisible() || boss.isNoAi()
                    || boss.skill() == DrakeSkill.IDLE || boss.distanceToSqr(eye) > 56 * 56) continue;
            var move = boss.skill();
            float t = boss.elapsed(partial);
            if (t >= move.duration) continue;
            var origin = boss.getPosition(partial);
            long cast = boss.level().getGameTime() - (long) boss.elapsed(0);
            if (t >= move.hit && t < move.hit + 2 && entry.getValue() != cast) {
                entry.setValue(cast);
                switch (move) {
                    case BITE -> HpsCameraShake.shakeAt(origin, 9, 0.34F, 5);
                    case SWEEP -> HpsCameraShake.shakeAt(origin, 12, 0.42F, 6);
                    case SPIRES -> HpsCameraShake.shakeAt(origin, 17, 0.72F, 8);
                    case BREATH -> HpsCameraShake.shakeAt(origin, 17, 0.54F, 6);
                    case STARFALL -> HpsCameraShake.shakeAt(origin.add(boss.mark()), 16, 0.78F, 8);
                }
            } else if (move == DrakeSkill.STARFALL
                    && t >= move.hit + DrakeSkill.FALL_DELAY && t < move.hit + DrakeSkill.FALL_DELAY + 2
                    && entry.getValue() != cast + 1) {
                entry.setValue(cast + 1);
                HpsCameraShake.shakeAt(origin.add(boss.mark()), 18, 0.58F, 7);
            }
            new DrakeVfx(event.getPoseStack().last(), buffers.getBuffer(SILVER),
                    origin.subtract(eye).add(0, 0.055, 0), boss.forward())
                    .draw(move, t, boss.mask(), boss.reach(), boss.mark());
        }
        buffers.endBatch(SILVER);
    }
}
