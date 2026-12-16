package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestMobs;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class ForestRenderers {
    static final ModelLayerLocation STAR_MOTH = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "star_moth"), "main");
    static final ModelLayerLocation TUFTAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "tuftail"), "main");
    static final ModelLayerLocation PARASOL_CRAB = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "parasol_crab"), "main");

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(STAR_MOTH, StarMothModel::layer);
        event.registerLayerDefinition(TUFTAIL, TuftailModel::layer);
        event.registerLayerDefinition(PARASOL_CRAB, ParasolCrabModel::layer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ForestMobs.STAR_MOTH.get(), StarMothRenderer::new);
        event.registerEntityRenderer(ForestMobs.TUFTAIL.get(), TuftailRenderer::new);
        event.registerEntityRenderer(ForestMobs.PARASOL_CRAB.get(), ParasolCrabRenderer::new);
    }
}
