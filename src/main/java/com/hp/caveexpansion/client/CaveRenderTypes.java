package com.hp.caveexpansion.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderStateShard;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/** 1.20.1 RenderType.create 与 RenderStateShard 常量为 protected，通过同继承链工厂统一暴露给客户端特效类。 */
final class CaveRenderTypes extends RenderType {
    private CaveRenderTypes() {
        super("", DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS, 256, false, false, () -> {}, () -> {});
    }

    static RenderType particleTranslucent(String name, ResourceLocation atlas, int bufferSize) {
        return RenderType.create(name, DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS, bufferSize,
                false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(GameRenderer::getParticleShader))
                        .setTextureState(new TextureStateShard(atlas, false, false))
                        .setTransparencyState(TRANSLUCENT_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(PARTICLES_TARGET)
                        .createCompositeState(false));
    }

    static RenderType particleAdditive(String name, ResourceLocation atlas, int bufferSize) {
        return RenderType.create(name, DefaultVertexFormat.PARTICLE, VertexFormat.Mode.QUADS, bufferSize,
                false, true,
                CompositeState.builder()
                        .setShaderState(new ShaderStateShard(GameRenderer::getParticleShader))
                        .setTextureState(new TextureStateShard(atlas, false, false))
                        .setTransparencyState(LIGHTNING_TRANSPARENCY)
                        .setCullState(NO_CULL)
                        .setLightmapState(LIGHTMAP)
                        .setWriteMaskState(COLOR_WRITE)
                        .setOutputState(PARTICLES_TARGET)
                        .createCompositeState(false));
    }
}
