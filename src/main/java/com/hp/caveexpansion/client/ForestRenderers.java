package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestMobs;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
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
    static final ModelLayerLocation LANTERN_LOACH = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "lantern_loach"), "main");
    static final ModelLayerLocation ANGLER_SPIDER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "angler_spider"), "main");
    static final ModelLayerLocation GLOAM_CLIMBER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "gloam_climber"), "main");
    static final ModelLayerLocation LANTERN_MIMIC = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "lantern_mimic"), "main");
    static final ModelLayerLocation WAYSTATION_KEEPER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "waystation_keeper"), "main");

    @SubscribeEvent
    public static void bowProperties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            var bow = ForestMobs.PARASITIC_BOW.get();
            ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, user, seed) ->
                    user != null && user.isUsingItem() && user.getUseItem() == stack ? 1 : 0);
            ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pull"), (stack, level, user, seed) ->
                    user != null && user.getUseItem() == stack ? user.getTicksUsingItem() / 20.0F : 0);
        });
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(STAR_MOTH, StarMothModel::layer);
        event.registerLayerDefinition(TUFTAIL, TuftailModel::layer);
        event.registerLayerDefinition(PARASOL_CRAB, ParasolCrabModel::layer);
        event.registerLayerDefinition(LANTERN_LOACH, LanternLoachModel::layer);
        event.registerLayerDefinition(ANGLER_SPIDER, AnglerSpiderModel::layer);
        event.registerLayerDefinition(GLOAM_CLIMBER, GloamClimberModel::layer);
        event.registerLayerDefinition(LANTERN_MIMIC, LanternMimicModel::layer);
        event.registerLayerDefinition(WAYSTATION_KEEPER, WaystationKeeperModel::layer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ForestMobs.STAR_MOTH.get(), StarMothRenderer::new);
        event.registerEntityRenderer(ForestMobs.TUFTAIL.get(), TuftailRenderer::new);
        event.registerEntityRenderer(ForestMobs.PARASOL_CRAB.get(), ParasolCrabRenderer::new);
        event.registerEntityRenderer(ForestMobs.LANTERN_LOACH.get(), LanternLoachRenderer::new);
        event.registerEntityRenderer(ForestMobs.ANGLER_SPIDER.get(), AnglerSpiderRenderer::new);
        event.registerEntityRenderer(ForestMobs.GLOAM_CLIMBER.get(), GloamClimberRenderer::new);
        event.registerEntityRenderer(ForestMobs.LANTERN_MIMIC.get(), LanternMimicRenderer::new);
        event.registerEntityRenderer(ForestMobs.WAYSTATION_KEEPER.get(), WaystationKeeperRenderer::new);
    }
}
