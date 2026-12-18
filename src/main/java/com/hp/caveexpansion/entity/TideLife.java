package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;
import static net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent.Operation.REPLACE;

public final class TideLife {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(Registries.ENTITY_TYPE, MOD_ID);
    private static final DeferredRegister.Items EGGS = DeferredRegister.createItems(MOD_ID);
    private static final List<Consumer<EntityAttributeCreationEvent>> ATTRIBUTES = new ArrayList<>();

    public static final DeferredHolder<EntityType<?>, EntityType<Saltback>> SALTBACK = mob("saltback",
            Saltback::new, MobCategory.CREATURE, 1.15F, 0.85F, Saltback::attributes, 0x52676C, 0xFFE8C6);
    public static final DeferredHolder<EntityType<?>, EntityType<Sailfox>> FOX = mob("sailfox",
            Sailfox::new, MobCategory.CREATURE, 0.69F, 0.79F, Sailfox::attributes, 0xBD633B, 0xFFE3B3);
    public static final DeferredHolder<EntityType<?>, EntityType<PearlSnail>> SNAIL = mob("pearl_snail",
            PearlSnail::new, MobCategory.CREATURE, 0.73F, 0.72F, PearlSnail::attributes, 0xAB74A6, 0x9EF2DC);
    public static final DeferredHolder<EntityType<?>, EntityType<DuneEel>> EEL = mob("dune_eel",
            DuneEel::new, MobCategory.CREATURE, 0.64F, 0.37F, DuneEel::attributes, 0xCA8F3B, 0x343A55);
    public static final DeferredHolder<EntityType<?>, EntityType<DriftJelly>> JELLY = mob("drift_jelly",
            DriftJelly::new, MobCategory.AMBIENT, 0.86F, 1.26F, DriftJelly::attributes, 0x626BC5, 0xFFA7BC);
    public static final DeferredHolder<EntityType<?>, EntityType<HymnWhale>> WHALE = mob("hymn_whale",
            HymnWhale::new, MobCategory.AMBIENT, 3.3F, 2.6F, HymnWhale::attributes, 0x1E355E, 0x85FFDE);

    private TideLife() {}

    private static <T extends Mob> DeferredHolder<EntityType<?>, EntityType<T>> mob(String name,
            EntityType.EntityFactory<T> factory, MobCategory category, float width, float height,
            Supplier<AttributeSupplier.Builder> attributes, int base, int accents) {
        var type = TYPES.register(name, id -> EntityType.Builder.of(factory, category)
                .sized(width, height).build(id.toString()));
        ATTRIBUTES.add(event -> event.put(type.get(), attributes.get().build()));
        EGGS.registerItem(name + "_spawn_egg", props -> new DeferredSpawnEggItem(type, base, accents, props));
        return type;
    }

    public static void register(IEventBus bus) {
        TYPES.register(bus);
        EGGS.register(bus);
        bus.addListener((EntityAttributeCreationEvent event) -> ATTRIBUTES.forEach(entry -> entry.accept(event)));
        bus.addListener(TideLife::placements);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) EGGS.getEntries().forEach(egg -> event.accept(egg.get()));
        });
    }

    public static void addToTab(CreativeModeTab.Output output) {
        EGGS.getEntries().forEach(egg -> output.accept(egg.get()));
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        var surface = Heightmap.Types.MOTION_BLOCKING_NO_LEAVES;
        event.register(SALTBACK.get(), SpawnPlacementTypes.ON_GROUND, surface, TideLife::seabed, REPLACE);
        event.register(FOX.get(), SpawnPlacementTypes.ON_GROUND, surface, TideLife::seabed, REPLACE);
        event.register(SNAIL.get(), SpawnPlacementTypes.ON_GROUND, surface, TideLife::seabed, REPLACE);
        event.register(EEL.get(), SpawnPlacementTypes.ON_GROUND, surface, TideLife::seabed, REPLACE);
        event.register(JELLY.get(), SpawnPlacementTypes.NO_RESTRICTIONS, surface, Pelagic::openSea, REPLACE);
        event.register(WHALE.get(), SpawnPlacementTypes.NO_RESTRICTIONS, surface, HymnWhale::canDrift, REPLACE);
    }

    static boolean seabed(EntityType<?> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getBiome(pos).is(OSSUARY_SEA) && OssuarySea.isSeabed(level.getBlockState(pos.below()));
    }

    static boolean shoreAnimal(EntityType<?> type) {
        return type == ForestMobs.BONE_HERMIT.get() || type == SALTBACK.get() || type == FOX.get()
                || type == SNAIL.get() || type == EEL.get();
    }
}
