package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.WaystationKeeper;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class WaystationKeeperRenderer extends HumanoidMobRenderer<WaystationKeeper, WaystationKeeperModel> {
    private static final ResourceLocation SKIN = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/waystation_keeper.png");
    private static final ResourceLocation LIGHTS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/entity/waystation_keeper_glowmask.png");

    WaystationKeeperRenderer(EntityRendererProvider.Context context) {
        super(context, new WaystationKeeperModel(context.bakeLayer(ForestRenderers.WAYSTATION_KEEPER)), 0.42F);
        addLayer(new Lights(this));
    }

    @Override
    public ResourceLocation getTextureLocation(WaystationKeeper keeper) {
        return SKIN;
    }

    private static final class Lights extends RenderLayer<WaystationKeeper, WaystationKeeperModel> {
        Lights(WaystationKeeperRenderer renderer) {
            super(renderer);
        }

        @Override
        public void render(PoseStack pose, MultiBufferSource buffers, int light, WaystationKeeper keeper,
                           float stride, float amount, float partialTick, float age, float yaw, float pitch) {
            if (keeper.isInvisible()) return;
            getParentModel().renderToBuffer(pose, buffers.getBuffer(RenderType.entityTranslucent(LIGHTS)),
                    LightTexture.FULL_BRIGHT, getOverlayCoords(keeper, 0));
        }
    }
}
