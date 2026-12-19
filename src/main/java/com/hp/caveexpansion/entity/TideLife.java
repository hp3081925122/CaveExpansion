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
    public static final DeferredHolder<EntityType<?>, EntityType<TidalCast>> CAST = TYPES.register("tidal_cast",
            id -> EntityType.Builder.<TidalCast>of(TidalCast::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.1F, 0.1F).clientTrackingRange(6).build(id.toString()));
    public static final DeferredHolder<EntityType<?>, EntityType<SkyHook>> HOOK = TYPES.register("sky_hook",
            id -> EntityType.Builder.<SkyHook>of(SkyHook::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.26F, 0.3F).clientTrackingRange(6).build(id.toString()));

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
    public static final DeferredHolder<EntityType<?>, EntityType<TideMerchant>> SALTFARER =
            merchant("saltfarer", null, 1.43F, 0x85503B, 0xFFCE7D);
    public static final DeferredHolder<EntityType<?>, EntityType<TideMerchant>> KEEPER =
            merchant("beacon_keeper", TideMerchant.Job.KEEPER, 1.73F, 0x232940, 0xF7983B);
    public static final DeferredHolder<EntityType<?>, EntityType<TideMerchant>> DIVER =
            merchant("bone_diver", TideMerchant.Job.DIVER, 1.85F, 0xB46736, 0x58BDC1);
    public static final DeferredHolder<EntityType<?>, EntityType<TideMerchant>> SURVIVOR =
            merchant("castaway", TideMerchant.Job.SURVIVOR, 1.41F, 0xB28975, 0x812D39);
    public static final DeferredHolder<EntityType<?>, EntityType<HarborGuard>> GUARD = mob("harbor_guard",
            HarborGuard::new, MobCategory.MISC, 0.92F, 1.97F, HarborGuard::attributes, 0x294453, 0xF4D395);
    public static final DeferredHolder<EntityType<?>, EntityType<RustMariner>> MARINER = mob("rust_mariner",
            RustMariner::new, MobCategory.MONSTER, 0.73F, 1.9F, RustMariner::attributes, 0x995439, 0x77C7AB);
    public static final DeferredHolder<EntityType<?>, EntityType<MastArbalist>> ARBALIST = mob("mast_arbalist",
            MastArbalist::new, MobCategory.MONSTER, 0.67F, 1.78F, MastArbalist::attributes, 0x4F2942, 0xFFC160);
    public static final DeferredHolder<EntityType<?>, EntityType<SaltMimic>> MIMIC = mob("salt_mimic",
            SaltMimic::new, MobCategory.MONSTER, 0.98F, 0.93F, SaltMimic::attributes, 0xDED4AD, 0x773A40);
    public static final DeferredHolder<EntityType<?>, EntityType<ShatterUrchin>> URCHIN = mob("shatter_urchin",
            ShatterUrchin::new, MobCategory.MONSTER, 0.88F, 0.83F, ShatterUrchin::attributes, 0x403050, 0xEC8086);
    public static final DeferredHolder<EntityType<?>, EntityType<BoneBorer>> BORER = mob("bone_borer",
            BoneBorer::new, MobCategory.MONSTER, 0.82F, 0.68F, BoneBorer::attributes, 0xC49B70, 0x5F3D36);
    public static final DeferredHolder<EntityType<?>, EntityType<RiptideShark>> SHARK = mob("riptide_shark",
            RiptideShark::new, MobCategory.MONSTER, 1.52F, 1.08F, RiptideShark::attributes, 0x1D324F, 0x78F1D3);
    public static final DeferredHolder<EntityType<?>, EntityType<LureAngler>> ANGLER = mob("lure_angler",
            LureAngler::new, MobCategory.MONSTER, 1.04F, 1.22F, LureAngler::attributes, 0x544078, 0xFFDD74);
    public static final DeferredHolder<EntityType<?>, EntityType<SeaChampion>> CAPTAIN = champion(
            TideEncounter.CAPTAIN, 0.96F, 2.29F, 0x842F34, 0xFFBB4B);
    public static final DeferredHolder<EntityType<?>, EntityType<SeaChampion>> WARDEN = champion(
            TideEncounter.WARDEN, 1.72F, 2.76F, 0x9B542A, 0x83D7B3);
    public static final DeferredHolder<EntityType<?>, EntityType<SeaChampion>> CROWN = champion(
            TideEncounter.CROWN, 2.9F, 2.25F, 0xA13452, 0xFFC77C);
    public static final DeferredHolder<EntityType<?>, EntityType<SeaChampion>> NAVIGATOR = champion(
            TideEncounter.NAVIGATOR, 2.32F, 3.25F, 0x26516F, 0x74FDE2);
    public static final DeferredHolder<EntityType<?>, EntityType<SeaChampion>> LEVIATHAN = champion(
            TideEncounter.LEVIATHAN, 3.9F, 3.68F, 0xD5C59A, 0x6253A7);

    private TideLife() {}

    private static DeferredHolder<EntityType<?>, EntityType<SeaChampion>> champion(
            TideEncounter kind, float width, float height, int base, int accents) {
        return mob(kind.id, (type, level) -> new SeaChampion(type, level, kind), MobCategory.MONSTER,
                width, height, () -> SeaChampion.attributes(kind), base, accents);
    }

    public static EntityType<SeaChampion> champion(TideEncounter kind) {
        return switch (kind) {
            case CAPTAIN -> CAPTAIN.get();
            case WARDEN -> WARDEN.get();
            case CROWN -> CROWN.get();
            case NAVIGATOR -> NAVIGATOR.get();
            case LEVIATHAN -> LEVIATHAN.get();
        };
    }

    private static DeferredHolder<EntityType<?>, EntityType<TideMerchant>> merchant(
            String name, TideMerchant.Job role, float height, int base, int accents) {
        return mob(name, (type, level) -> new TideMerchant(type, level, role), MobCategory.MISC, 0.7F, height,
                TideMerchant::attributes, base, accents);
    }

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
        event.register(MARINER.get(), SpawnPlacementTypes.ON_GROUND, surface, SeaFoe::ground, REPLACE);
        event.register(ARBALIST.get(), SpawnPlacementTypes.ON_GROUND, surface, SeaFoe::ground, REPLACE);
        event.register(MIMIC.get(), SpawnPlacementTypes.ON_GROUND, surface, SeaFoe::ground, REPLACE);
        event.register(URCHIN.get(), SpawnPlacementTypes.ON_GROUND, surface, SeaFoe::ground, REPLACE);
        event.register(BORER.get(), SpawnPlacementTypes.ON_GROUND, surface, SeaFoe::ground, REPLACE);
        event.register(SHARK.get(), SpawnPlacementTypes.NO_RESTRICTIONS, surface, TideHunter::hunt, REPLACE);
        event.register(ANGLER.get(), SpawnPlacementTypes.NO_RESTRICTIONS, surface, TideHunter::hunt, REPLACE);
    }

    static boolean seabed(EntityType<?> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getBiome(pos).is(OSSUARY_SEA) && OssuarySea.isSeabed(level.getBlockState(pos.below()));
    }

    static boolean shoreAnimal(EntityType<?> type) {
        return type == ForestMobs.BONE_HERMIT.get() || type == SALTBACK.get() || type == FOX.get()
                || type == SNAIL.get() || type == EEL.get();
    }
}
