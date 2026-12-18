package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.FallingCrown;
import com.hp.caveexpansion.StarfruitBlock;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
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

    private static ResourceKey<EntityType<?>> entityKey(Identifier id) {
        return ResourceKey.create(Registries.ENTITY_TYPE, id);
    }

    public static final DeferredHolder<EntityType<?>, EntityType<StarMoth>> STAR_MOTH = TYPES.register("star_moth",
            id -> EntityType.Builder.of(StarMoth::new, MobCategory.AMBIENT)
                    .sized(0.48F, 0.37F).eyeHeight(0.19F).clientTrackingRange(6).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<BoughMonkey>> BOUGH_MONKEY = TYPES.register("bough_monkey",
            id -> EntityType.Builder.of(BoughMonkey::new, MobCategory.CREATURE)
                    .sized(0.62F, 0.94F).eyeHeight(0.76F).clientTrackingRange(8).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<GloamOwl>> GLOAM_OWL = TYPES.register("gloam_owl",
            id -> EntityType.Builder.of(GloamOwl::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.1F).eyeHeight(0.86F).clientTrackingRange(8).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<GiantStarMoth>> GIANT_STAR_MOTH = TYPES.register("giant_star_moth",
            id -> EntityType.Builder.of(GiantStarMoth::new, MobCategory.CREATURE)
                    .sized(1.55F, 1.2F).eyeHeight(0.8F).clientTrackingRange(8).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<MossAntlerDeer>> MOSS_ANTLER_DEER = TYPES.register("moss_antler_deer",
            id -> EntityType.Builder.of(MossAntlerDeer::new, MobCategory.CREATURE)
                    .sized(1.02F, 1.71F).eyeHeight(1.51F).clientTrackingRange(8).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Tuftail>> TUFTAIL = TYPES.register("tuftail",
            id -> EntityType.Builder.of(Tuftail::new, MobCategory.CREATURE)
                    .sized(0.64F, 0.67F).eyeHeight(0.415F).clientTrackingRange(7).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<ParasolCrab>> PARASOL_CRAB = TYPES.register("parasol_crab",
            id -> EntityType.Builder.of(ParasolCrab::new, MobCategory.CREATURE)
                    .sized(0.94F, 0.76F).eyeHeight(0.43F).clientTrackingRange(7).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<LanternLoach>> LANTERN_LOACH = TYPES.register("lantern_loach",
            id -> EntityType.Builder.of(LanternLoach::new, MobCategory.WATER_AMBIENT)
                    .sized(0.55F, 0.32F).eyeHeight(0.17F).clientTrackingRange(6).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<VenomWeaver>> VENOM_WEAVER = TYPES.register("venom_weaver",
            id -> EntityType.Builder.of(VenomWeaver::new, MobCategory.MONSTER)
                    .sized(1.65F, 1.2F).eyeHeight(0.6F).clientTrackingRange(8).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<WeaverSpit>> WEAVER_SPIT = TYPES.register("weaver_spit",
            id -> EntityType.Builder.<WeaverSpit>of(WeaverSpit::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.32F, 0.32F).clientTrackingRange(8).updateInterval(1).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<AnglerSpider>> ANGLER_SPIDER = TYPES.register("angler_spider",
            id -> EntityType.Builder.of(AnglerSpider::new, MobCategory.MONSTER)
                    .sized(0.94F, 0.72F).eyeHeight(0.36F).clientTrackingRange(8).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<GloamClimber>> GLOAM_CLIMBER = TYPES.register("gloam_climber",
            id -> EntityType.Builder.of(GloamClimber::new, MobCategory.MONSTER)
                    .sized(0.84F, 0.58F).eyeHeight(0.32F).clientTrackingRange(8).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<LanternTreant>> LANTERN_TREANT = TYPES.register("lantern_treant",
            id -> EntityType.Builder.of(LanternTreant::new, MobCategory.MONSTER)
                    .sized(1.85F, 3.45F).eyeHeight(2.72F).clientTrackingRange(10).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<RotwoodBeetle>> ROTWOOD_BEETLE = TYPES.register("rotwood_beetle",
            id -> EntityType.Builder.of(RotwoodBeetle::new, MobCategory.MONSTER)
                    .sized(1.75F, 1.15F).eyeHeight(0.69F).clientTrackingRange(9).updateInterval(1).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<ForestBroodmother>> BROODMOTHER = TYPES.register("forest_broodmother",
            id -> EntityType.Builder.of(ForestBroodmother::new, MobCategory.MONSTER)
                    .sized(2.85F, 2.55F).eyeHeight(1.45F).clientTrackingRange(10).updateInterval(1).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Broodling>> BROODLING = TYPES.register("broodling",
            id -> EntityType.Builder.of(Broodling::new, MobCategory.MONSTER).noSave().noSummon()
                    .sized(0.77F, 0.5F).eyeHeight(0.36F).clientTrackingRange(7).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<BroodWeb>> BROOD_WEB = TYPES.register("brood_web",
            id -> EntityType.Builder.<BroodWeb>of(BroodWeb::new, MobCategory.MISC).noSave().noSummon()
                    .sized(3.6F, 0.55F).clientTrackingRange(7).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<LanternMimic>> LANTERN_MIMIC = TYPES.register("lantern_mimic",
            id -> EntityType.Builder.of(LanternMimic::new, MobCategory.MONSTER)
                    .sized(0.55F, 0.8F).eyeHeight(0.28F).clientTrackingRange(8).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<EchoBat>> ECHO_BAT = TYPES.register("echo_bat",
            id -> EntityType.Builder.of(EchoBat::new, MobCategory.MONSTER)
                    .sized(0.82F, 0.62F).eyeHeight(0.37F).clientTrackingRange(8).updateInterval(2).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<WaystationKeeper>> WAYSTATION_KEEPER = TYPES.register("waystation_keeper",
            id -> EntityType.Builder.of(WaystationKeeper::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.97F).eyeHeight(1.62F).clientTrackingRange(8).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<MosskinWarrior>> WARRIOR = TYPES.register("mosskin_warrior",
            id -> EntityType.Builder.of(MosskinWarrior::new, MobCategory.CREATURE)
                    .sized(0.77F, 1.79F).eyeHeight(1.36F).clientTrackingRange(8).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<MosskinArcher>> ARCHER = TYPES.register("mosskin_archer",
            id -> EntityType.Builder.of(MosskinArcher::new, MobCategory.MONSTER)
                    .sized(0.65F, 1.65F).eyeHeight(1.26F).clientTrackingRange(8).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<FreedMosskinArcher>> FREED_ARCHER = TYPES.register("freed_mosskin_archer",
            id -> EntityType.Builder.of(FreedMosskinArcher::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.65F).eyeHeight(1.26F).clientTrackingRange(8).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<WarriorSpear>> WARRIOR_SPEAR = TYPES.register("warrior_spear",
            id -> EntityType.Builder.<WarriorSpear>of(WarriorSpear::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.24F, 0.24F).clientTrackingRange(8).updateInterval(1).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<Mosskin>> MOSSKIN = TYPES.register("mosskin",
            id -> EntityType.Builder.of(Mosskin::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.65F).eyeHeight(1.26F).clientTrackingRange(8).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<StarsilverGuard>> STARSILVER_GUARD = TYPES.register("starsilver_guard",
            id -> EntityType.Builder.of(StarsilverGuard::new, MobCategory.CREATURE)
                    .sized(1.12F, 2.25F).eyeHeight(1.87F).clientTrackingRange(8).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<StarsilverDrake>> STARSILVER_DRAKE = TYPES.register("starsilver_drake",
            id -> EntityType.Builder.of(StarsilverDrake::new, MobCategory.MONSTER)
                    .sized(2.75F, 2.3F).eyeHeight(1.9F).clientTrackingRange(10).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<SilkHook>> SILK_HOOK = TYPES.register("silk_hook",
            id -> EntityType.Builder.<SilkHook>of(SilkHook::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<RotwoodPulse>> ROTWOOD_PULSE = TYPES.register("rotwood_pulse",
            id -> EntityType.Builder.<RotwoodPulse>of(RotwoodPulse::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.1F, 0.1F).clientTrackingRange(6).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<AetherAxe>> AETHER_AXE = TYPES.register("aether_axe",
            id -> EntityType.Builder.<AetherAxe>of(AetherAxe::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.45F, 0.45F).clientTrackingRange(6).updateInterval(1).build(entityKey(id)));
    public static final DeferredHolder<EntityType<?>, EntityType<FallingCrown>> FALLING_CROWN = TYPES.register("falling_crown",
            id -> EntityType.Builder.<FallingCrown>of(FallingCrown::new, MobCategory.MISC).noSummon()
                    .sized(1, 1).clientTrackingRange(8).updateInterval(1).build(entityKey(id)));
    public static final DeferredItem<Item> ANTLER_MOSS = MOB_ITEMS.registerSimpleItem("antler_moss");
    public static final DeferredItem<Item> AMBER_FUNGUS = MOB_ITEMS.registerSimpleItem("amber_fungus");
    public static final DeferredItem<Item> MOTH_DUST = MOB_ITEMS.registerItem("moth_dust", StarfruitBlock.MothDust::new);
    public static final DeferredItem<Item> AMBER_STEW = MOB_ITEMS.registerItem("amber_stew",
            props -> new Item(props.stacksTo(16).food(net.minecraft.world.food.Foods.RABBIT_STEW).usingConvertsTo(Items.BOWL)));
    public static final DeferredItem<Item> ECHO_MEMBRANE = MOB_ITEMS.registerSimpleItem("echo_membrane");
    public static final DeferredItem<Item> CLIMBER_PAD = MOB_ITEMS.registerSimpleItem("climber_pad");
    public static final DeferredItem<EchoDetectorItem> ECHO_DETECTOR = MOB_ITEMS.registerItem("echo_detector", EchoDetectorItem::new);
    public static final DeferredItem<ClimbingGlovesItem> CLIMBING_GLOVES =
            MOB_ITEMS.registerItem("climbing_gloves", props -> new ClimbingGlovesItem(props, 1));
    public static final DeferredItem<ClimbingGlovesItem> BROODMOTHER_SILK_GLOVES =
            MOB_ITEMS.registerItem("broodmother_silk_gloves", props -> new ClimbingGlovesItem(props.rarity(Rarity.RARE), 2));
    public static final DeferredItem<MosskinQuiverItem> QUIVER = MOB_ITEMS.registerItem("mosskin_quiver", MosskinQuiverItem::new);
    public static final DeferredItem<Item> GLOAM_FEATHER = MOB_ITEMS.registerItem("gloam_feather", GloamFeatherItem::new);
    public static final DeferredItem<GloamMantleItem> GLOAM_MANTLE = MOB_ITEMS.registerItem("gloam_mantle", GloamMantleItem::new);
    public static final DeferredItem<GloamBootsItem> GLOAM_BOOTS = MOB_ITEMS.registerItem("gloam_boots", GloamBootsItem::new);
    public static final DeferredItem<UnceasingAnkletItem> UNCEASING_ANKLET = MOB_ITEMS.registerItem("unceasing_anklet", UnceasingAnkletItem::new);
    public static final DeferredItem<Item> TREANT_HEART =
            MOB_ITEMS.registerSimpleItem("treant_heart", props -> props.stacksTo(1));
    public static final DeferredItem<AetherweaveKnotItem> AETHERWEAVE_KNOT =
            MOB_ITEMS.registerItem("aetherweave_knot", AetherweaveKnotItem::new);
    public static final DeferredItem<AetherAnchorItem> AETHER_ANCHOR =
            MOB_ITEMS.registerItem("aether_anchor", AetherAnchorItem::new);
    public static final DeferredItem<Item> ROTWOOD_PLATE = MOB_ITEMS.registerSimpleItem("rotwood_plate");
    public static final DeferredItem<Item> BROKEN_MANDIBLE = MOB_ITEMS.registerSimpleItem("broken_mandible");
    public static final DeferredItem<Item> VENOM_WEAVER_FANG = MOB_ITEMS.registerSimpleItem("venom_weaver_fang");
    public static final DeferredItem<CaveSpearItem> VENOM_SPEAR = MOB_ITEMS.registerItem("venom_spear",
            props -> new CaveSpearItem(props, false));
    public static final DeferredItem<CaveSpearItem> STARSILVER_SPEAR = MOB_ITEMS.registerItem("starsilver_spear",
            props -> new CaveSpearItem(props.rarity(Rarity.RARE), true));
    public static final DeferredItem<Item> PARASITIC_CORE = MOB_ITEMS.registerSimpleItem("parasitic_core");
    public static final DeferredItem<RotwoodMandibleItem> ROTWOOD_MANDIBLE =
            MOB_ITEMS.registerItem("rotwood_mandible", RotwoodMandibleItem::new);
    public static final DeferredItem<RotwoodBulwarkItem> ROTWOOD_BULWARK =
            MOB_ITEMS.registerItem("rotwood_bulwark", RotwoodBulwarkItem::new);
    public static final DeferredItem<Item> ANGLER_SPIDER_SILK = MOB_ITEMS.registerSimpleItem("angler_spider_silk");
    public static final DeferredItem<Item> BROODMOTHER_SILK =
            MOB_ITEMS.registerSimpleItem("broodmother_silk", props -> props.rarity(Rarity.RARE));
    public static final DeferredItem<StarMothCocoonItem> STAR_MOTH_COCOON =
            MOB_ITEMS.registerItem("star_moth_cocoon", StarMothCocoonItem::new);
    public static final DeferredItem<SilkGrappleItem> SILK_GRAPPLE = MOB_ITEMS.registerItem("silk_grapple",
            props -> new SilkGrappleItem(props, false));
    public static final DeferredItem<SilkGrappleItem> LIVING_GRAPPLE = MOB_ITEMS.registerItem("living_grapple",
            props -> new SilkGrappleItem(props.rarity(Rarity.EPIC), true));
    public static final DeferredItem<ParasiticBowItem> PARASITIC_BOW = MOB_ITEMS.registerItem("parasitic_bow", ParasiticBowItem::new);
    public static final DeferredItem<MobBucketItem> LOACH_BUCKET = MOB_ITEMS.registerItem("lantern_loach_bucket",
            props -> new MobBucketItem(LANTERN_LOACH.get(), Fluids.WATER, SoundEvents.BUCKET_EMPTY_FISH,
                    props.stacksTo(1).component(DataComponents.BUCKET_ENTITY_DATA, CustomData.EMPTY)));

    public static final DeferredItem<SpawnEggItem> STAR_MOTH_EGG = MOB_ITEMS.registerItem("star_moth_spawn_egg",
            props -> new SpawnEggItem(props.spawnEgg(STAR_MOTH.get())));

    private ForestMobs() {}

    public static void register(IEventBus bus) {
        ForestSounds.EVENTS.register(bus);
        TYPES.register(bus);
        MOB_ITEMS.registerItem("bough_monkey_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(BOUGH_MONKEY.get())));
        MOB_ITEMS.registerItem("gloam_owl_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(GLOAM_OWL.get())));
        MOB_ITEMS.registerItem("giant_star_moth_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(GIANT_STAR_MOTH.get())));
        MOB_ITEMS.registerItem("moss_antler_deer_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(MOSS_ANTLER_DEER.get())));
        MOB_ITEMS.registerItem("tuftail_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(TUFTAIL.get())));
        MOB_ITEMS.registerItem("parasol_crab_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(PARASOL_CRAB.get())));
        MOB_ITEMS.registerItem("lantern_loach_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(LANTERN_LOACH.get())));
        MOB_ITEMS.registerItem("waystation_keeper_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(WAYSTATION_KEEPER.get())));
        MOB_ITEMS.registerItem("mosskin_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(MOSSKIN.get())));
        MOB_ITEMS.registerItem("mosskin_warrior_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(WARRIOR.get())));
        MOB_ITEMS.registerItem("mosskin_archer_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(ARCHER.get())));
        MOB_ITEMS.registerItem("freed_mosskin_archer_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(FREED_ARCHER.get())));
        MOB_ITEMS.registerItem("starsilver_guard_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(STARSILVER_GUARD.get())));
        MOB_ITEMS.registerItem("starsilver_drake_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(STARSILVER_DRAKE.get())));
        MOB_ITEMS.registerItem("angler_spider_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(ANGLER_SPIDER.get())));
        MOB_ITEMS.registerItem("venom_weaver_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(VENOM_WEAVER.get())));
        MOB_ITEMS.registerItem("gloam_climber_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(GLOAM_CLIMBER.get())));
        MOB_ITEMS.registerItem("rotwood_beetle_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(ROTWOOD_BEETLE.get())));
        MOB_ITEMS.registerItem("forest_broodmother_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(BROODMOTHER.get())));
        MOB_ITEMS.registerItem("lantern_mimic_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(LANTERN_MIMIC.get())));
        MOB_ITEMS.registerItem("echo_bat_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(ECHO_BAT.get())));
        MOB_ITEMS.registerItem("lantern_treant_spawn_egg", props -> new SpawnEggItem(props.spawnEgg(LANTERN_TREANT.get())));
        MOB_ITEMS.register(bus);
        RotwoodBulwarkItem.COMPONENTS.register(bus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, RotwoodBulwarkItem::onBlock);
        NeoForge.EVENT_BUS.addListener(AetherAnchorItem::onBreakSpeed);
        NeoForge.EVENT_BUS.addListener(ForestMerchant::hideLegacyMapHints);
        NeoForge.EVENT_BUS.addListener(SilkGrappleItem::onPlayerTick);
        NeoForge.EVENT_BUS.addListener(CaveSpearItem::checkInterruptedCharge);
        ParasitismEffect.register(bus);
        ParryStun.register(bus);
        bus.addListener(ForestMobs::attributes);
        bus.addListener(ForestMobs::placements);
        bus.addListener(ForestMobs::creativeTab);
        bus.addListener(ForestMobs::setupDispenser);
        NeoForge.EVENT_BUS.addListener(ForestFloorSpawner::attach);
        NeoForge.EVENT_BUS.addListener(MosskinQuiverItem::onDamage);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            GlovesCurio.register();
            QuiverCurio.register();
            TreantHeartCurio.register();
            BulwarkCurio.register();
        }));
    }

    private static void setupDispenser(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> DispenserBlock.registerBehavior(LOACH_BUCKET.get(),
                DispenserBlock.DISPENSER_REGISTRY.get(Items.COD_BUCKET)));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(STAR_MOTH.get(), StarMoth.createAttributes().build());
        event.put(GLOAM_OWL.get(), GloamOwl.createAttributes().build());
        event.put(GIANT_STAR_MOTH.get(), GiantStarMoth.createAttributes().build());
        event.put(BOUGH_MONKEY.get(), BoughMonkey.createAttributes().build());
        event.put(MOSS_ANTLER_DEER.get(), MossAntlerDeer.createAttributes().build());
        event.put(TUFTAIL.get(), Tuftail.createAttributes().build());
        event.put(PARASOL_CRAB.get(), ParasolCrab.createAttributes().build());
        event.put(LANTERN_LOACH.get(), LanternLoach.createAttributes().build());
        event.put(ANGLER_SPIDER.get(), AnglerSpider.createAttributes().build());
        event.put(VENOM_WEAVER.get(), VenomWeaver.createAttributes().build());
        event.put(GLOAM_CLIMBER.get(), GloamClimber.createAttributes().build());
        event.put(ROTWOOD_BEETLE.get(), RotwoodBeetle.createAttributes().build());
        event.put(BROODMOTHER.get(), ForestBroodmother.createAttributes().build());
        event.put(BROODLING.get(), Broodling.createAttributes().build());
        event.put(LANTERN_MIMIC.get(), LanternMimic.createAttributes().build());
        event.put(ECHO_BAT.get(), EchoBat.createAttributes().build());
        event.put(LANTERN_TREANT.get(), LanternTreant.createAttributes().build());
        event.put(WAYSTATION_KEEPER.get(), WaystationKeeper.createAttributes().build());
        event.put(MOSSKIN.get(), Mosskin.createAttributes().build());
        event.put(WARRIOR.get(), MosskinWarrior.createAttributes().build());
        event.put(ARCHER.get(), MosskinArcher.createAttributes().build());
        event.put(FREED_ARCHER.get(), FreedMosskinArcher.createAttributes().build());
        event.put(STARSILVER_GUARD.get(), StarsilverGuard.createAttributes().build());
        event.put(STARSILVER_DRAKE.get(), StarsilverDrake.createAttributes().build());
    }

    private static void placements(RegisterSpawnPlacementsEvent event) {
        event.register(STAR_MOTH.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StarMoth::canSpawn, REPLACE);
        event.register(BOUGH_MONKEY.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BoughMonkey::canSpawn, REPLACE);
        event.register(GLOAM_OWL.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GloamOwl::canSpawn, REPLACE);
        event.register(GIANT_STAR_MOTH.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GiantStarMoth::canSpawn, REPLACE);
        event.register(MOSS_ANTLER_DEER.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MossAntlerDeer::canSpawn, REPLACE);
        event.register(TUFTAIL.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Tuftail::canSpawn, REPLACE);
        event.register(PARASOL_CRAB.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ParasolCrab::canSpawn, REPLACE);
        event.register(LANTERN_LOACH.get(), SpawnPlacementTypes.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternLoach::canSpawn, REPLACE);
        event.register(VENOM_WEAVER.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VenomWeaver::canSpawn, REPLACE);
        event.register(ANGLER_SPIDER.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AnglerSpider::canSpawn, REPLACE);
        event.register(GLOAM_CLIMBER.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GloamClimber::canSpawn, REPLACE);
        event.register(ROTWOOD_BEETLE.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RotwoodBeetle::canSpawn, REPLACE);
        event.register(LANTERN_MIMIC.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternMimic::canSpawn, REPLACE);
        event.register(ECHO_BAT.get(), SpawnPlacementTypes.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EchoBat::canSpawn, REPLACE);
        event.register(LANTERN_TREANT.get(), SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternTreant::canSpawn, REPLACE);
    }

    public static void addToTab(CreativeModeTab.Output output) {
        MOB_ITEMS.getEntries().forEach(item -> output.accept(item.get()));
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            MOB_ITEMS.getEntries().forEach(item -> {
                if (item.get() instanceof SpawnEggItem egg) event.accept(egg);
            });
        } else if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(LOACH_BUCKET.get());
            event.accept(STAR_MOTH_COCOON.get());
            event.accept(SILK_GRAPPLE.get());
            event.accept(LIVING_GRAPPLE.get());
            event.accept(ECHO_DETECTOR.get());
            event.accept(CLIMBING_GLOVES.get());
            event.accept(BROODMOTHER_SILK_GLOVES.get());
            event.accept(QUIVER.get());
            event.accept(GLOAM_MANTLE.get());
            event.accept(GLOAM_BOOTS.get());
            event.accept(UNCEASING_ANKLET.get());
            event.accept(TREANT_HEART.get());
            event.accept(AETHERWEAVE_KNOT.get());
            event.accept(AETHER_ANCHOR.get());
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(AMBER_STEW.get());
        } else if (event.getTabKey() == CreativeModeTabs.INGREDIENTS) {
            event.accept(ANTLER_MOSS.get());
            event.accept(AMBER_FUNGUS.get());
            event.accept(MOTH_DUST.get());
            event.accept(GLOAM_FEATHER.get());
            event.accept(ANGLER_SPIDER_SILK.get());
            event.accept(BROODMOTHER_SILK.get());
            event.accept(ECHO_MEMBRANE.get());
            event.accept(CLIMBER_PAD.get());
            event.accept(ROTWOOD_PLATE.get());
            event.accept(BROKEN_MANDIBLE.get());
            event.accept(VENOM_WEAVER_FANG.get());
            event.accept(PARASITIC_CORE.get());
        } else if (event.getTabKey() == CreativeModeTabs.COMBAT) {
            event.accept(PARASITIC_BOW.get());
            event.accept(ROTWOOD_MANDIBLE.get());
            event.accept(VENOM_SPEAR.get());
            event.accept(STARSILVER_SPEAR.get());
            event.accept(ROTWOOD_BULWARK.get());
        }
    }
}
