package com.hp.caveexpansion.client;

import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class CaveVfxPipelines {
    // 复用原版粒子着色器与 PARTICLE 顶点格式，确保 Iris 等光影下保留像素贴图暗边与顶点染色。
    private static final RenderPipeline TRANSLUCENT_PIPELINE = RenderPipelines.TRANSLUCENT_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/vfx_translucent"))
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();

    private static final RenderPipeline GLOW_PIPELINE = RenderPipelines.TRANSLUCENT_PARTICLE.toBuilder()
            .withLocation(Identifier.fromNamespaceAndPath(MOD_ID, "pipeline/vfx_glow"))
            .withColorTargetState(new ColorTargetState(BlendFunction.LIGHTNING))
            .withDepthStencilState(new DepthStencilState(CompareOp.LESS_THAN_OR_EQUAL, false))
            .withCull(false)
            .build();

    private CaveVfxPipelines() {}

    @SubscribeEvent
    public static void registerPipelines(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(TRANSLUCENT_PIPELINE);
        event.registerPipeline(GLOW_PIPELINE);
    }

    static RenderType translucent(String name, Identifier texture, int bufferSize) {
        return create(name, TRANSLUCENT_PIPELINE, texture, bufferSize);
    }

    static RenderType glow(String name, Identifier texture, int bufferSize) {
        return create(name, GLOW_PIPELINE, texture, bufferSize);
    }

    private static RenderType create(String name, RenderPipeline pipeline, Identifier texture, int bufferSize) {
        return RenderType.create(
                name,
                RenderSetup.builder(pipeline)
                        .withTexture("Sampler0", texture)
                        .useLightmap()
                        .setOutputTarget(OutputTarget.ITEM_ENTITY_TARGET)
                        .bufferSize(bufferSize)
                        .createRenderSetup()
        );
    }
}
