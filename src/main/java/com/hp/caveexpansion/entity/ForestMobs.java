package com.hp.caveexpansion.entity;

import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE;

public final class ForestMobs {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister.Items MOB_ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<StarMoth>> STAR_MOTH = TYPES.register("star_moth",
            id -> EntityType.Builder.of(StarMoth::new, MobCategory.AMBIENT)
                    .sized(0.48F, 0.37F).eyeHeight(0.19F).clientTrackingRange(6).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<Tuftail>> TUFTAIL = TYPES.register("tuftail",
            id -> EntityType.Builder.of(Tuftail::new, MobCategory.CREATURE)
                    .sized(0.64F, 0.67F).eyeHeight(0.415F).clientTrackingRange(7).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ParasolCrab>> PARASOL_CRAB = TYPES.register("parasol_crab",
            id -> EntityType.Builder.of(ParasolCrab::new, MobCategory.CREATURE)
                    .sized(0.94F, 0.76F).eyeHeight(0.43F).clientTrackingRange(7).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LanternLoach>> LANTERN_LOACH = TYPES.register("lantern_loach",
            id -> EntityType.Builder.of(LanternLoach::new, MobCategory.WATER_AMBIENT)
                    .sized(0.55F, 0.32F).eyeHeight(0.17F).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<AnglerSpider>> ANGLER_SPIDER = TYPES.register("angler_spider",
            id -> EntityType.Builder.of(AnglerSpider::new, MobCategory.MONSTER)
                    .sized(0.94F, 0.72F).eyeHeight(0.36F).clientTrackingRange(8).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<GloamClimber>> GLOAM_CLIMBER = TYPES.register("gloam_climber",
            id -> EntityType.Builder.of(GloamClimber::new, MobCategory.MONSTER)
                    .sized(0.84F, 0.58F).eyeHeight(0.32F).clientTrackingRange(8).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<LanternMimic>> LANTERN_MIMIC = TYPES.register("lantern_mimic",
            id -> EntityType.Builder.of(LanternMimic::new, MobCategory.MONSTER)
                    .sized(0.55F, 0.8F).eyeHeight(0.28F).clientTrackingRange(8).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<WaystationKeeper>> WAYSTATION_KEEPER = TYPES.register("waystation_keeper",
            id -> EntityType.Builder.of(WaystationKeeper::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.97F).eyeHeight(1.62F).clientTrackingRange(8).build(id.toString()));
    public static final DeferredItem<ParasiticBowItem> PARASITIC_BOW = MOB_ITEMS.registerItem("parasitic_bow", ParasiticBowItem::new);
    public static final DeferredItem<MobBucketItem> LOACH_BUCKET = MOB_ITEMS.registerItem("lantern_loach_bucket",
            props -> new MobBucketItem(LANTERN_LOACH.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH,
                    props.stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY)));

    private ForestMobs() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        MOB_ITEMS.registerItem("star_moth_spawn_egg", props -> new DeferredSpawnEggItem(STAR_MOTH, 0x24687A, 0x9DFFDD, props));
        MOB_ITEMS.registerItem("tuftail_spawn_egg", props -> new DeferredSpawnEggItem(TUFTAIL, 0xB95D3A, 0xFAD39C, props));
        MOB_ITEMS.registerItem("parasol_crab_spawn_egg", props -> new DeferredSpawnEggItem(PARASOL_CRAB, 0x893046, 0xFFC15C, props));
        MOB_ITEMS.registerItem("lantern_loach_spawn_egg", props -> new DeferredSpawnEggItem(LANTERN_LOACH, 0x234769, 0xFFCF65, props));
        MOB_ITEMS.registerItem("waystation_keeper_spawn_egg", props -> new DeferredSpawnEggItem(WAYSTATION_KEEPER, 0x174756, 0xF3B854, props));
        MOB_ITEMS.registerItem("angler_spider_spawn_egg", props -> new DeferredSpawnEggItem(ANGLER_SPIDER, 0x422D49, 0xF8AE54, props));
        MOB_ITEMS.registerItem("gloam_climber_spawn_egg", props -> new DeferredSpawnEggItem(GLOAM_CLIMBER, 0x18494B, 0xED8940, props));
        MOB_ITEMS.registerItem("lantern_mimic_spawn_egg", props -> new DeferredSpawnEggItem(LANTERN_MIMIC, 0x1D665D, 0x92F4D5, props));
        MOB_ITEMS.register(bus);
        ParasitismEffect.register(bus);
        bus.addListener(ForestMobs::attributes);
        bus.addListener(ForestMobs::placements);
        bus.addListener(ForestMobs::creativeTab);
        bus.addListener(ForestMobs::setupDispenser);
        NeoForge.EVENT_BUS.addListener(ForestFloorSpawner::attach);
    }

    private static void setupDispenser(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> DispenserBlock.registerBehavior(LOACH_BUCKET.get(),
                DispenserBlock.DISPENSER_REGISTRY.get(Items.COD_BUCKET)));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(STAR_MOTH.get(), StarMoth.createAttributes().build());
        event.put(TUFTAIL.get(), Tuftail.createAttributes().build());
        event.put(PARASOL_CRAB.get(), ParasolCrab.createAttributes().build());
        event.put(LANTERN_LOACH.get(), LanternLoach.createAttributes().build());
        event.put(ANGLER_SPIDER.get(), AnglerSpider.createAttributes().build());
        event.put(GLOAM_CLIMBER.get(), GloamClimber.createAttributes().build());
        event.put(LANTERN_MIMIC.get(), LanternMimic.createAttributes().build());
        event.put(WAYSTATION_KEEPER.get(), WaystationKeeper.createAttributes().build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        event.register(STAR_MOTH.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StarMoth::canSpawn, REPLACE);
        event.register(TUFTAIL.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Tuftail::canSpawn, REPLACE);
        event.register(PARASOL_CRAB.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ParasolCrab::canSpawn, REPLACE);
        event.register(LANTERN_LOACH.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternLoach::canSpawn, REPLACE);
        event.register(ANGLER_SPIDER.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AnglerSpider::canSpawn, REPLACE);
        event.register(GLOAM_CLIMBER.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GloamClimber::canSpawn, REPLACE);
        event.register(LANTERN_MIMIC.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternMimic::canSpawn, REPLACE);
    }

    public static void addToTab(CreativeModeTab.Output output) {
        MOB_ITEMS.getEntries().forEach(item -> output.accept(item.get()));
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            MOB_ITEMS.getEntries().forEach(item -> {
                if (item.get() instanceof DeferredSpawnEggItem egg) event.accept(egg);
            });
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(LOACH_BUCKET.get());
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(PARASITIC_BOW.get());
        }
    }
}
