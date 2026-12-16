package com.hp.caveexpansion.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE;

public final class ForestMobs {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister.Items EGGS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<StarMoth>> STAR_MOTH = TYPES.register("star_moth",
            id -> EntityType.Builder.of(StarMoth::new, MobCategory.AMBIENT)
                    .sized(0.48F, 0.37F).eyeHeight(0.19F).clientTrackingRange(6).updateInterval(2).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<Tuftail>> TUFTAIL = TYPES.register("tuftail",
            id -> EntityType.Builder.of(Tuftail::new, MobCategory.CREATURE)
                    .sized(0.64F, 0.67F).eyeHeight(0.415F).clientTrackingRange(7).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<ParasolCrab>> PARASOL_CRAB = TYPES.register("parasol_crab",
            id -> EntityType.Builder.of(ParasolCrab::new, MobCategory.CREATURE)
                    .sized(0.94F, 0.76F).eyeHeight(0.43F).clientTrackingRange(7).build(id.toString()));

    private ForestMobs() {}

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        EGGS.registerItem("star_moth_spawn_egg", props -> new DeferredSpawnEggItem(STAR_MOTH, 0x24687A, 0x9DFFDD, props));
        EGGS.registerItem("tuftail_spawn_egg", props -> new DeferredSpawnEggItem(TUFTAIL, 0xB95D3A, 0xFAD39C, props));
        EGGS.registerItem("parasol_crab_spawn_egg", props -> new DeferredSpawnEggItem(PARASOL_CRAB, 0x893046, 0xFFC15C, props));
        EGGS.register(bus);
        bus.addListener(ForestMobs::attributes);
        bus.addListener(ForestMobs::placements);
        bus.addListener(ForestMobs::creativeTab);
        NeoForge.EVENT_BUS.addListener(ForestFloorSpawner::attach);
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(STAR_MOTH.get(), StarMoth.createAttributes().build());
        event.put(TUFTAIL.get(), Tuftail.createAttributes().build());
        event.put(PARASOL_CRAB.get(), ParasolCrab.createAttributes().build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        event.register(STAR_MOTH.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StarMoth::canSpawn, REPLACE);
        event.register(TUFTAIL.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Tuftail::canSpawn, REPLACE);
        event.register(PARASOL_CRAB.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ParasolCrab::canSpawn, REPLACE);
    }

    public static void addToTab(CreativeModeTab.Output output) {
        EGGS.getEntries().forEach(egg -> output.accept(egg.get()));
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            addToTab(event);
        }
    }
}
