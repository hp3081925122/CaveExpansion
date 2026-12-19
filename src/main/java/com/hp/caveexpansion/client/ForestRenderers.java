package com.hp.caveexpansion.client;

import com.hp.caveexpansion.AetherAmber;
import com.hp.caveexpansion.Caveexpansion;
import com.hp.caveexpansion.OssuarySea;
import com.hp.caveexpansion.SeaArsenal;
import com.hp.caveexpansion.SeaHarvest;
import com.hp.caveexpansion.HollowDepths;
import com.hp.caveexpansion.StarvineSilver;
import com.hp.caveexpansion.entity.AetherAxe;
import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.RotwoodBulwarkItem;
import com.hp.caveexpansion.entity.RotwoodMandibleItem;
import java.util.List;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;
import org.hp.hpslib.creative.HpsCreativeTabFilters;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class ForestRenderers {
    static final ModelLayerLocation SKY_RAY = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "sky_ray"), "main");
    static final ModelLayerLocation BONE_HERMIT = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "bone_hermit"), "main");
    static final ModelLayerLocation STAR_MOTH = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "star_moth"), "main");
    static final ModelLayerLocation BOUGH_MONKEY = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "bough_monkey"), "main");
    static final ModelLayerLocation GLOAM_OWL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "gloam_owl"), "main");
    static final ModelLayerLocation GIANT_STAR_MOTH = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "giant_star_moth"), "main");
    static final ModelLayerLocation MOSS_ANTLER_DEER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "moss_antler_deer"), "main");
    static final ModelLayerLocation TUFTAIL = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "tuftail"), "main");
    static final ModelLayerLocation PARASOL_CRAB = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "parasol_crab"), "main");
    static final ModelLayerLocation LANTERN_LOACH = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "lantern_loach"), "main");
    static final ModelLayerLocation VENOM_WEAVER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "venom_weaver"), "main");
    static final ModelLayerLocation ANGLER_SPIDER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "angler_spider"), "main");
    static final ModelLayerLocation GLOAM_CLIMBER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "gloam_climber"), "main");
    static final ModelLayerLocation ROTWOOD_BEETLE = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "rotwood_beetle"), "main");
    static final ModelLayerLocation BROODMOTHER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "forest_broodmother"), "main");
    static final ModelLayerLocation LANTERN_MIMIC = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "lantern_mimic"), "main");
    static final ModelLayerLocation ECHO_BAT = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "echo_bat"), "main");
    static final ModelLayerLocation LANTERN_TREANT = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "lantern_treant"), "main");
    static final ModelLayerLocation WAYSTATION_KEEPER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "waystation_keeper"), "main");
    static final ModelLayerLocation MOSSKIN = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "mosskin"), "main");
    static final ModelLayerLocation ARCHER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "mosskin_archer"), "main");
    static final ModelLayerLocation WARRIOR = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "mosskin_warrior"), "main");
    static final ModelLayerLocation STARSILVER_GUARD = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "starsilver_guard"), "main");
    static final ModelLayerLocation STARSILVER_DRAKE = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "starsilver_drake"), "main");

    @SubscribeEvent
    public static void hollowSky(RegisterDimensionSpecialEffectsEvent event) {
        // 保留无天空的洞穴光照，按正常视距显示远处的树冠和洞顶。
        event.register(HollowDepths.LEVEL.location(), new DimensionSpecialEffects.NetherEffects() {
            @Override
            public boolean isFoggyAt(int x, int z) {
                return false;
            }
        });
    }

    @SubscribeEvent
    public static void creativeFilters(FMLClientSetupEvent event) {
        event.enqueueWork(() -> top.theillusivec4.curios.api.client.CuriosRendererRegistry.register(
                ForestMobs.GLOAM_MANTLE.get(), GloamMantleRenderer::new));
        event.enqueueWork(ForestRenderers::registerCreativeFilters);
    }

    private static void registerCreativeFilters() {
        var sea = OssuarySea.creativeItems();
        var ocean = new HpsCreativeTabFilters.Filter(Component.translatable("biome.caveexpansion.ossuary_sea"),
                new ItemStack(OssuarySea.PEARL.get()), stack -> sea.contains(stack.getItem()));
        var forest = new HpsCreativeTabFilters.Filter(Component.translatable("biome.caveexpansion.inverted_forest"),
                new ItemStack(Caveexpansion.FRUIT.get()), stack -> !sea.contains(stack.getItem())
                        && MOD_ID.equals(BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace()));
        HpsCreativeTabFilters.registerGrouped(ResourceLocation.fromNamespaceAndPath(MOD_ID, "main"),
                Component.translatable("caveexpansion.creative.biome"), List.of(ocean, forest),
                HpsCreativeTabFilters.spawnEggs(ForestMobs.STAR_MOTH_EGG.get()),
                HpsCreativeTabFilters.tools(StarvineSilver.PICKAXE.get(), ForestMobs.SILK_GRAPPLE.get(),
                        ForestMobs.LIVING_GRAPPLE.get(), ForestMobs.STAR_MOTH_COCOON.get(),
                        ForestMobs.VENOM_SPEAR.get(), ForestMobs.STARSILVER_SPEAR.get(),
                        ForestMobs.ECHO_DETECTOR.get(), OssuarySea.HORN.get(), ForestMobs.CLIMBING_GLOVES.get(),
                        SeaArsenal.CHARM.get(), SeaArsenal.LAMP.get(), SeaArsenal.SEXTANT.get(), SeaHarvest.CHART.get(), SeaHarvest.ROD.get(),
                        ForestMobs.BROODMOTHER_SILK_GLOVES.get(), ForestMobs.QUIVER.get(), ForestMobs.GLOAM_MANTLE.get(),
                        ForestMobs.GLOAM_BOOTS.get(), ForestMobs.UNCEASING_ANKLET.get(),
                        ForestMobs.TREANT_HEART.get(), ForestMobs.ROTWOOD_BULWARK.get(),
                        ForestMobs.AETHERWEAVE_KNOT.get(), ForestMobs.AETHER_ANCHOR.get()),
                new HpsCreativeTabFilters.Filter(Component.translatable("itemGroup.ingredients"),
                        new ItemStack(StarvineSilver.INGOT.get()), Caveexpansion::isMaterial));
    }

    @SubscribeEvent
    public static void itemProperties(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemProperties.register(SeaHarvest.ROD.get(), ResourceLocation.withDefaultNamespace("cast"), (stack, level, user, seed) -> {
                if (!(user instanceof Player player) || player.fishing == null) return 0;
                boolean main = player.getMainHandItem().getItem() instanceof FishingRodItem;
                return (main ? player.getMainHandItem() : player.getOffhandItem()) == stack ? 1 : 0;
            });
            for (var bow : java.util.List.of(ForestMobs.PARASITIC_BOW.get(), AetherAmber.BOW.get())) {
                ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pulling"), (stack, level, user, seed) ->
                        user != null && user.isUsingItem() && user.getUseItem() == stack ? 1 : 0);
                ItemProperties.register(bow, ResourceLocation.withDefaultNamespace("pull"), (stack, level, user, seed) ->
                        user != null && user.getUseItem() == stack ? user.getTicksUsingItem() / 20.0F : 0);
            }
            ItemProperties.register(ForestMobs.ROTWOOD_BULWARK.get(), ResourceLocation.fromNamespaceAndPath(MOD_ID, "resin"),
                    (stack, level, user, seed) -> RotwoodBulwarkItem.charge(stack) / 3.0F);
            for (var mandible : java.util.List.of(ForestMobs.ROTWOOD_MANDIBLE.get(), AetherAmber.MANDIBLE.get())) {
                ItemProperties.register(mandible, ResourceLocation.fromNamespaceAndPath(MOD_ID, "primed"),
                        (stack, level, user, seed) -> stack.getEntityRepresentation() instanceof AetherAxe
                                || user != null && user.getUseItem() == stack
                                && user.getTicksUsingItem() >= RotwoodMandibleItem.WINDUP ? 1 : 0);
            }
        });
    }

    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(STAR_MOTH, StarMothModel::layer);
        event.registerLayerDefinition(SKY_RAY, SkyRayModel::layer);
        event.registerLayerDefinition(BONE_HERMIT, BoneHermitModel::layer);
        event.registerLayerDefinition(BOUGH_MONKEY, BoughMonkeyModel::layer);
        event.registerLayerDefinition(GLOAM_OWL, GloamOwlModel::layer);
        event.registerLayerDefinition(GIANT_STAR_MOTH, GiantStarMothModel::layer);
        event.registerLayerDefinition(MOSS_ANTLER_DEER, MossAntlerDeerModel::layer);
        event.registerLayerDefinition(TUFTAIL, TuftailModel::layer);
        event.registerLayerDefinition(PARASOL_CRAB, ParasolCrabModel::layer);
        event.registerLayerDefinition(LANTERN_LOACH, LanternLoachModel::layer);
        event.registerLayerDefinition(ANGLER_SPIDER, AnglerSpiderModel::layer);
        event.registerLayerDefinition(VENOM_WEAVER, VenomWeaverModel::layer);
        event.registerLayerDefinition(GLOAM_CLIMBER, GloamClimberModel::layer);
        event.registerLayerDefinition(ROTWOOD_BEETLE, RotwoodBeetleModel::layer);
        event.registerLayerDefinition(BROODMOTHER, ForestBroodmotherModel::layer);
        event.registerLayerDefinition(LANTERN_MIMIC, LanternMimicModel::layer);
        event.registerLayerDefinition(ECHO_BAT, EchoBatModel::layer);
        event.registerLayerDefinition(LANTERN_TREANT, LanternTreantModel::layer);
        event.registerLayerDefinition(WAYSTATION_KEEPER, WaystationKeeperModel::layer);
        event.registerLayerDefinition(MOSSKIN, MosskinModel::layer);
        event.registerLayerDefinition(ARCHER, MosskinArcherModel::layer);
        event.registerLayerDefinition(STARSILVER_GUARD, StarsilverGuardModel::layer);
        event.registerLayerDefinition(STARSILVER_DRAKE, StarsilverDrakeModel::layer);
        event.registerLayerDefinition(WARRIOR, MosskinWarriorModel::layer);
    }

    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ForestMobs.FALLING_CROWN.get(), FallingCrownRenderer::new);
        event.registerEntityRenderer(ForestMobs.STAR_MOTH.get(), StarMothRenderer::new);
        event.registerEntityRenderer(ForestMobs.SKY_RAY.get(), SkyRayRenderer::new);
        event.registerEntityRenderer(ForestMobs.BONE_HERMIT.get(), BoneHermitRenderer::new);
        event.registerEntityRenderer(ForestMobs.BOUGH_MONKEY.get(), BoughMonkeyRenderer::new);
        event.registerEntityRenderer(ForestMobs.GLOAM_OWL.get(), GloamOwlRenderer::new);
        event.registerEntityRenderer(ForestMobs.GIANT_STAR_MOTH.get(), GiantStarMothRenderer::new);
        event.registerEntityRenderer(ForestMobs.MOSS_ANTLER_DEER.get(), MossAntlerDeerRenderer::new);
        event.registerEntityRenderer(ForestMobs.TUFTAIL.get(), TuftailRenderer::new);
        event.registerEntityRenderer(ForestMobs.PARASOL_CRAB.get(), ParasolCrabRenderer::new);
        event.registerEntityRenderer(ForestMobs.LANTERN_LOACH.get(), LanternLoachRenderer::new);
        event.registerEntityRenderer(ForestMobs.ANGLER_SPIDER.get(), AnglerSpiderRenderer::new);
        event.registerEntityRenderer(ForestMobs.VENOM_WEAVER.get(), VenomWeaverRenderer::new);
        event.registerEntityRenderer(ForestMobs.WEAVER_SPIT.get(), VenomWeaverRenderer.Spit::new);
        event.registerEntityRenderer(ForestMobs.SILK_HOOK.get(), SilkHookRenderer::new);
        event.registerEntityRenderer(ForestMobs.GLOAM_CLIMBER.get(), GloamClimberRenderer::new);
        event.registerEntityRenderer(ForestMobs.ROTWOOD_BEETLE.get(), RotwoodBeetleRenderer::new);
        event.registerEntityRenderer(ForestMobs.ROTWOOD_PULSE.get(), NoopRenderer::new);
        event.registerEntityRenderer(ForestMobs.AETHER_AXE.get(), AetherAxeRenderer::new);
        event.registerEntityRenderer(ForestMobs.BROODMOTHER.get(), ForestBroodmotherRenderer::new);
        event.registerEntityRenderer(ForestMobs.BROODLING.get(), ForestBroodmotherRenderer.Young::new);
        event.registerEntityRenderer(ForestMobs.BROOD_WEB.get(), BroodWebRenderer::new);
        event.registerEntityRenderer(ForestMobs.LANTERN_MIMIC.get(), LanternMimicRenderer::new);
        event.registerEntityRenderer(ForestMobs.ECHO_BAT.get(), EchoBatRenderer::new);
        event.registerEntityRenderer(ForestMobs.LANTERN_TREANT.get(), LanternTreantRenderer::new);
        event.registerEntityRenderer(ForestMobs.WAYSTATION_KEEPER.get(), WaystationKeeperRenderer::new);
        event.registerEntityRenderer(ForestMobs.MOSSKIN.get(), MosskinRenderer::new);
        event.registerEntityRenderer(ForestMobs.ARCHER.get(), context -> new MosskinArcherRenderer<>(context, true));
        event.registerEntityRenderer(ForestMobs.FREED_ARCHER.get(), context -> new MosskinArcherRenderer<>(context, false));
        event.registerEntityRenderer(ForestMobs.STARSILVER_GUARD.get(), StarsilverGuardRenderer::new);
        event.registerEntityRenderer(ForestMobs.STARSILVER_DRAKE.get(), StarsilverDrakeRenderer::new);
        event.registerEntityRenderer(ForestMobs.WARRIOR.get(), MosskinWarriorRenderer::new);
        event.registerEntityRenderer(ForestMobs.WARRIOR_SPEAR.get(), MosskinWarriorRenderer.Flying::new);
    }
}
