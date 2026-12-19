package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.FallingCrown;
import com.hp.caveexpansion.StarfruitBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockSource;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.DispensibleContainerItem;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MobBucketItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.Fluids;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.event.entity.SpawnPlacementRegisterEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static net.minecraftforge.event.entity.SpawnPlacementRegisterEvent.Operation.REPLACE;

public final class ForestMobs {
    private static final DeferredRegister<EntityType<?>> TYPES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, MOD_ID);
    private static final DeferredRegister<Item> MOB_ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<EntityType<SkyRay>> SKY_RAY = TYPES.register("sky_ray",
            () -> EntityType.Builder.of(SkyRay::new, MobCategory.AMBIENT)
                    .sized(1.9F, 0.58F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":sky_ray"));
    public static final RegistryObject<EntityType<BoneHermit>> BONE_HERMIT = TYPES.register("bone_hermit",
            () -> EntityType.Builder.of(BoneHermit::new, MobCategory.CREATURE)
                    .sized(0.92F, 0.87F).clientTrackingRange(7).build(MOD_ID + ":bone_hermit"));

    public static final RegistryObject<EntityType<StarMoth>> STAR_MOTH = TYPES.register("star_moth",
            () -> EntityType.Builder.of(StarMoth::new, MobCategory.AMBIENT)
                    .sized(0.48F, 0.37F).clientTrackingRange(6).updateInterval(2).build(MOD_ID + ":star_moth"));
    public static final RegistryObject<EntityType<BoughMonkey>> BOUGH_MONKEY = TYPES.register("bough_monkey",
            () -> EntityType.Builder.of(BoughMonkey::new, MobCategory.CREATURE)
                    .sized(0.62F, 0.94F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":bough_monkey"));
    public static final RegistryObject<EntityType<GloamOwl>> GLOAM_OWL = TYPES.register("gloam_owl",
            () -> EntityType.Builder.of(GloamOwl::new, MobCategory.CREATURE)
                    .sized(0.78F, 1.1F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":gloam_owl"));
    public static final RegistryObject<EntityType<GiantStarMoth>> GIANT_STAR_MOTH = TYPES.register("giant_star_moth",
            () -> EntityType.Builder.of(GiantStarMoth::new, MobCategory.CREATURE)
                    .sized(1.55F, 1.2F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":giant_star_moth"));
    public static final RegistryObject<EntityType<MossAntlerDeer>> MOSS_ANTLER_DEER = TYPES.register("moss_antler_deer",
            () -> EntityType.Builder.of(MossAntlerDeer::new, MobCategory.CREATURE)
                    .sized(1.02F, 1.71F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":moss_antler_deer"));
    public static final RegistryObject<EntityType<Tuftail>> TUFTAIL = TYPES.register("tuftail",
            () -> EntityType.Builder.of(Tuftail::new, MobCategory.CREATURE)
                    .sized(0.64F, 0.67F).clientTrackingRange(7).build(MOD_ID + ":tuftail"));
    public static final RegistryObject<EntityType<ParasolCrab>> PARASOL_CRAB = TYPES.register("parasol_crab",
            () -> EntityType.Builder.of(ParasolCrab::new, MobCategory.CREATURE)
                    .sized(0.94F, 0.76F).clientTrackingRange(7).build(MOD_ID + ":parasol_crab"));
    public static final RegistryObject<EntityType<LanternLoach>> LANTERN_LOACH = TYPES.register("lantern_loach",
            () -> EntityType.Builder.of(LanternLoach::new, MobCategory.WATER_AMBIENT)
                    .sized(0.55F, 0.32F).clientTrackingRange(6).build(MOD_ID + ":lantern_loach"));
    public static final RegistryObject<EntityType<VenomWeaver>> VENOM_WEAVER = TYPES.register("venom_weaver",
            () -> EntityType.Builder.of(VenomWeaver::new, MobCategory.MONSTER)
                    .sized(1.65F, 1.2F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":venom_weaver"));
    public static final RegistryObject<EntityType<WeaverSpit>> WEAVER_SPIT = TYPES.register("weaver_spit",
            () -> EntityType.Builder.<WeaverSpit>of(WeaverSpit::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.32F, 0.32F).clientTrackingRange(8).updateInterval(1).build(MOD_ID + ":weaver_spit"));
    public static final RegistryObject<EntityType<AnglerSpider>> ANGLER_SPIDER = TYPES.register("angler_spider",
            () -> EntityType.Builder.of(AnglerSpider::new, MobCategory.MONSTER)
                    .sized(0.94F, 0.72F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":angler_spider"));
    public static final RegistryObject<EntityType<GloamClimber>> GLOAM_CLIMBER = TYPES.register("gloam_climber",
            () -> EntityType.Builder.of(GloamClimber::new, MobCategory.MONSTER)
                    .sized(0.84F, 0.58F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":gloam_climber"));
    public static final RegistryObject<EntityType<LanternTreant>> LANTERN_TREANT = TYPES.register("lantern_treant",
            () -> EntityType.Builder.of(LanternTreant::new, MobCategory.MONSTER)
                    .sized(1.85F, 3.45F).clientTrackingRange(10).updateInterval(2).build(MOD_ID + ":lantern_treant"));
    public static final RegistryObject<EntityType<RotwoodBeetle>> ROTWOOD_BEETLE = TYPES.register("rotwood_beetle",
            () -> EntityType.Builder.of(RotwoodBeetle::new, MobCategory.MONSTER)
                    .sized(1.75F, 1.15F).clientTrackingRange(9).updateInterval(1).build(MOD_ID + ":rotwood_beetle"));
    public static final RegistryObject<EntityType<ForestBroodmother>> BROODMOTHER = TYPES.register("forest_broodmother",
            () -> EntityType.Builder.of(ForestBroodmother::new, MobCategory.MONSTER)
                    .sized(2.85F, 2.55F).clientTrackingRange(10).updateInterval(1).build(MOD_ID + ":forest_broodmother"));
    public static final RegistryObject<EntityType<Broodling>> BROODLING = TYPES.register("broodling",
            () -> EntityType.Builder.of(Broodling::new, MobCategory.MONSTER).noSave().noSummon()
                    .sized(0.77F, 0.5F).clientTrackingRange(7).build(MOD_ID + ":broodling"));
    public static final RegistryObject<EntityType<BroodWeb>> BROOD_WEB = TYPES.register("brood_web",
            () -> EntityType.Builder.<BroodWeb>of(BroodWeb::new, MobCategory.MISC).noSave().noSummon()
                    .sized(3.6F, 0.55F).clientTrackingRange(7).build(MOD_ID + ":brood_web"));
    public static final RegistryObject<EntityType<LanternMimic>> LANTERN_MIMIC = TYPES.register("lantern_mimic",
            () -> EntityType.Builder.of(LanternMimic::new, MobCategory.MONSTER)
                    .sized(0.55F, 0.8F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":lantern_mimic"));
    public static final RegistryObject<EntityType<EchoBat>> ECHO_BAT = TYPES.register("echo_bat",
            () -> EntityType.Builder.of(EchoBat::new, MobCategory.MONSTER)
                    .sized(0.902F, 0.682F).clientTrackingRange(8).updateInterval(2).build(MOD_ID + ":echo_bat"));
    public static final RegistryObject<EntityType<WaystationKeeper>> WAYSTATION_KEEPER = TYPES.register("waystation_keeper",
            () -> EntityType.Builder.of(WaystationKeeper::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.97F).clientTrackingRange(8).build(MOD_ID + ":waystation_keeper"));
    public static final RegistryObject<EntityType<MosskinWarrior>> WARRIOR = TYPES.register("mosskin_warrior",
            () -> EntityType.Builder.of(MosskinWarrior::new, MobCategory.CREATURE)
                    .sized(0.77F, 1.79F).clientTrackingRange(8).build(MOD_ID + ":mosskin_warrior"));
    public static final RegistryObject<EntityType<MosskinArcher>> ARCHER = TYPES.register("mosskin_archer",
            () -> EntityType.Builder.of(MosskinArcher::new, MobCategory.MONSTER)
                    .sized(0.65F, 1.65F).clientTrackingRange(8).build(MOD_ID + ":mosskin_archer"));
    public static final RegistryObject<EntityType<FreedMosskinArcher>> FREED_ARCHER = TYPES.register("freed_mosskin_archer",
            () -> EntityType.Builder.of(FreedMosskinArcher::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.65F).clientTrackingRange(8).build(MOD_ID + ":freed_mosskin_archer"));
    public static final RegistryObject<EntityType<WarriorSpear>> WARRIOR_SPEAR = TYPES.register("warrior_spear",
            () -> EntityType.Builder.<WarriorSpear>of(WarriorSpear::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.24F, 0.24F).clientTrackingRange(8).updateInterval(1).build(MOD_ID + ":warrior_spear"));
    public static final RegistryObject<EntityType<Mosskin>> MOSSKIN = TYPES.register("mosskin",
            () -> EntityType.Builder.of(Mosskin::new, MobCategory.CREATURE)
                    .sized(0.65F, 1.65F).clientTrackingRange(8).build(MOD_ID + ":mosskin"));
    public static final RegistryObject<EntityType<StarsilverGuard>> STARSILVER_GUARD = TYPES.register("starsilver_guard",
            () -> EntityType.Builder.of(StarsilverGuard::new, MobCategory.CREATURE)
                    .sized(1.12F, 2.25F).clientTrackingRange(8).build(MOD_ID + ":starsilver_guard"));
    public static final RegistryObject<EntityType<StarsilverDrake>> STARSILVER_DRAKE = TYPES.register("starsilver_drake",
            () -> EntityType.Builder.of(StarsilverDrake::new, MobCategory.MONSTER)
                    .sized(2.75F, 2.3F).clientTrackingRange(10).build(MOD_ID + ":starsilver_drake"));
    public static final RegistryObject<EntityType<SilkHook>> SILK_HOOK = TYPES.register("silk_hook",
            () -> EntityType.Builder.<SilkHook>of(SilkHook::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.25F, 0.25F).clientTrackingRange(8).updateInterval(1).build(MOD_ID + ":silk_hook"));
    public static final RegistryObject<EntityType<RotwoodPulse>> ROTWOOD_PULSE = TYPES.register("rotwood_pulse",
            () -> EntityType.Builder.<RotwoodPulse>of(RotwoodPulse::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.1F, 0.1F).clientTrackingRange(6).build(MOD_ID + ":rotwood_pulse"));
    public static final RegistryObject<EntityType<AetherAxe>> AETHER_AXE = TYPES.register("aether_axe",
            () -> EntityType.Builder.<AetherAxe>of(AetherAxe::new, MobCategory.MISC).noSave().noSummon()
                    .sized(0.45F, 0.45F).clientTrackingRange(6).updateInterval(1).build(MOD_ID + ":aether_axe"));
    public static final RegistryObject<EntityType<FallingCrown>> FALLING_CROWN = TYPES.register("falling_crown",
            () -> EntityType.Builder.<FallingCrown>of(FallingCrown::new, MobCategory.MISC).noSummon()
                    .sized(1, 1).clientTrackingRange(8).updateInterval(1).build(MOD_ID + ":falling_crown"));

    public static final RegistryObject<Item> ANTLER_MOSS = MOB_ITEMS.register("antler_moss", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> AMBER_FUNGUS = MOB_ITEMS.register("amber_fungus", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> MOTH_DUST = MOB_ITEMS.register("moth_dust", () -> new StarfruitBlock.MothDust(new Item.Properties()));
    // 1.20.1 堆叠 16 的碗装食物需在 finishUsingItem 单独返还空碗，避免覆盖整组堆叠。
    public static final RegistryObject<Item> AMBER_STEW = MOB_ITEMS.register("amber_stew",
            () -> new Item(new Item.Properties().stacksTo(16).food(Foods.RABBIT_STEW)) {
                @Override
                public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
                    ItemStack remaining = super.finishUsingItem(stack, level, entity);
                    if (entity instanceof Player player && !player.getAbilities().instabuild) {
                        ItemStack bowl = new ItemStack(Items.BOWL);
                        if (remaining.isEmpty()) return bowl;
                        if (!player.getInventory().add(bowl)) player.drop(bowl, false);
                    }
                    return remaining;
                }
            });
    public static final RegistryObject<Item> ECHO_MEMBRANE = MOB_ITEMS.register("echo_membrane", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> CLIMBER_PAD = MOB_ITEMS.register("climber_pad", () -> new Item(new Item.Properties()));
    public static final RegistryObject<EchoDetectorItem> ECHO_DETECTOR = MOB_ITEMS.register("echo_detector",
            () -> new EchoDetectorItem(new Item.Properties()));
    public static final RegistryObject<ClimbingGlovesItem> CLIMBING_GLOVES = MOB_ITEMS.register("climbing_gloves",
            () -> new ClimbingGlovesItem(new Item.Properties(), 1));
    public static final RegistryObject<ClimbingGlovesItem> BROODMOTHER_SILK_GLOVES = MOB_ITEMS.register("broodmother_silk_gloves",
            () -> new ClimbingGlovesItem(new Item.Properties().rarity(Rarity.RARE), 2));
    public static final RegistryObject<MosskinQuiverItem> QUIVER = MOB_ITEMS.register("mosskin_quiver",
            () -> new MosskinQuiverItem(new Item.Properties()));
    public static final RegistryObject<Item> GLOAM_FEATHER = MOB_ITEMS.register("gloam_feather", () -> new GloamFeatherItem(new Item.Properties()));
    public static final RegistryObject<GloamMantleItem> GLOAM_MANTLE = MOB_ITEMS.register("gloam_mantle", () -> new GloamMantleItem(new Item.Properties()));
    public static final RegistryObject<GloamBootsItem> GLOAM_BOOTS = MOB_ITEMS.register("gloam_boots", () -> new GloamBootsItem(new Item.Properties()));
    public static final RegistryObject<UnceasingAnkletItem> UNCEASING_ANKLET = MOB_ITEMS.register("unceasing_anklet", () -> new UnceasingAnkletItem(new Item.Properties()));
    public static final RegistryObject<Item> TREANT_HEART = MOB_ITEMS.register("treant_heart",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<AetherweaveKnotItem> AETHERWEAVE_KNOT = MOB_ITEMS.register("aetherweave_knot",
            () -> new AetherweaveKnotItem(new Item.Properties()));
    public static final RegistryObject<AetherAnchorItem> AETHER_ANCHOR = MOB_ITEMS.register("aether_anchor",
            () -> new AetherAnchorItem(new Item.Properties()));
    public static final RegistryObject<Item> ROTWOOD_PLATE = MOB_ITEMS.register("rotwood_plate", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BROKEN_MANDIBLE = MOB_ITEMS.register("broken_mandible", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> VENOM_WEAVER_FANG = MOB_ITEMS.register("venom_weaver_fang", () -> new Item(new Item.Properties()));
    public static final RegistryObject<CaveSpearItem> VENOM_SPEAR = MOB_ITEMS.register("venom_spear",
            () -> new CaveSpearItem(new Item.Properties(), false));
    public static final RegistryObject<CaveSpearItem> STARSILVER_SPEAR = MOB_ITEMS.register("starsilver_spear",
            () -> new CaveSpearItem(new Item.Properties().rarity(Rarity.RARE), true));
    public static final RegistryObject<Item> PARASITIC_CORE = MOB_ITEMS.register("parasitic_core", () -> new Item(new Item.Properties()));
    public static final RegistryObject<RotwoodMandibleItem> ROTWOOD_MANDIBLE = MOB_ITEMS.register("rotwood_mandible",
            () -> new RotwoodMandibleItem(new Item.Properties()));
    public static final RegistryObject<RotwoodBulwarkItem> ROTWOOD_BULWARK = MOB_ITEMS.register("rotwood_bulwark",
            () -> new RotwoodBulwarkItem(new Item.Properties()));
    public static final RegistryObject<Item> ANGLER_SPIDER_SILK = MOB_ITEMS.register("angler_spider_silk", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> BROODMOTHER_SILK = MOB_ITEMS.register("broodmother_silk",
            () -> new Item(new Item.Properties().rarity(Rarity.RARE)));
    public static final RegistryObject<StarMothCocoonItem> STAR_MOTH_COCOON = MOB_ITEMS.register("star_moth_cocoon",
            () -> new StarMothCocoonItem(new Item.Properties()));
    public static final RegistryObject<SilkGrappleItem> SILK_GRAPPLE = MOB_ITEMS.register("silk_grapple",
            () -> new SilkGrappleItem(new Item.Properties(), false));
    public static final RegistryObject<SilkGrappleItem> LIVING_GRAPPLE = MOB_ITEMS.register("living_grapple",
            () -> new SilkGrappleItem(new Item.Properties().rarity(Rarity.EPIC), true));
    public static final RegistryObject<ParasiticBowItem> PARASITIC_BOW = MOB_ITEMS.register("parasitic_bow",
            () -> new ParasiticBowItem(new Item.Properties()));
    public static final RegistryObject<MobBucketItem> LOACH_BUCKET = MOB_ITEMS.register("lantern_loach_bucket",
            () -> new MobBucketItem(LANTERN_LOACH, () -> Fluids.WATER, () -> SoundEvents.BUCKET_EMPTY_FISH,
                    new Item.Properties().stacksTo(1)));

    public static final RegistryObject<ForgeSpawnEggItem> STAR_MOTH_EGG = MOB_ITEMS.register("star_moth_spawn_egg",
            () -> new ForgeSpawnEggItem(STAR_MOTH, 0x24687A, 0x9DFFDD, new Item.Properties()));

    private ForestMobs() {}

    public static void register(IEventBus bus) {
        ForestSounds.EVENTS.register(bus);
        TYPES.register(bus);
        MOB_ITEMS.register("bough_monkey_spawn_egg", () -> new ForgeSpawnEggItem(BOUGH_MONKEY, 0x36394D, 0xB6F0B9, new Item.Properties()));
        MOB_ITEMS.register("gloam_owl_spawn_egg", () -> new ForgeSpawnEggItem(GLOAM_OWL, 0x183B46, 0xFFB841, new Item.Properties()));
        MOB_ITEMS.register("giant_star_moth_spawn_egg", () -> new ForgeSpawnEggItem(GIANT_STAR_MOTH, 0x19576D, 0xFEE084, new Item.Properties()));
        MOB_ITEMS.register("sky_ray_spawn_egg",
            () -> new ForgeSpawnEggItem(SKY_RAY, 0x315185, 0x62E7D7, new Item.Properties()));
        MOB_ITEMS.register("bone_hermit_spawn_egg",
            () -> new ForgeSpawnEggItem(BONE_HERMIT, 0xE7D5B1, 0xAE4535, new Item.Properties()));
        MOB_ITEMS.register("moss_antler_deer_spawn_egg", () -> new ForgeSpawnEggItem(MOSS_ANTLER_DEER, 0x965334, 0x919851, new Item.Properties()));
        MOB_ITEMS.register("tuftail_spawn_egg", () -> new ForgeSpawnEggItem(TUFTAIL, 0xB95D3A, 0xFAD39C, new Item.Properties()));
        MOB_ITEMS.register("parasol_crab_spawn_egg", () -> new ForgeSpawnEggItem(PARASOL_CRAB, 0x893046, 0xFFC15C, new Item.Properties()));
        MOB_ITEMS.register("lantern_loach_spawn_egg", () -> new ForgeSpawnEggItem(LANTERN_LOACH, 0x234769, 0xFFCF65, new Item.Properties()));
        MOB_ITEMS.register("waystation_keeper_spawn_egg", () -> new ForgeSpawnEggItem(WAYSTATION_KEEPER, 0x174756, 0xF3B854, new Item.Properties()));
        MOB_ITEMS.register("mosskin_spawn_egg", () -> new ForgeSpawnEggItem(MOSSKIN, 0x29625F, 0xF5B560, new Item.Properties()));
        MOB_ITEMS.register("mosskin_warrior_spawn_egg", () -> new ForgeSpawnEggItem(WARRIOR, 0x21434A, 0xEF9341, new Item.Properties()));
        MOB_ITEMS.register("mosskin_archer_spawn_egg", () -> new ForgeSpawnEggItem(ARCHER, 0x472E53, 0xD6DAEA, new Item.Properties()));
        MOB_ITEMS.register("freed_mosskin_archer_spawn_egg", () -> new ForgeSpawnEggItem(FREED_ARCHER, 0x305B51, 0xF5B560, new Item.Properties()));
        MOB_ITEMS.register("starsilver_guard_spawn_egg", () -> new ForgeSpawnEggItem(STARSILVER_GUARD, 0x204351, 0xA0F1DB, new Item.Properties()));
        MOB_ITEMS.register("starsilver_drake_spawn_egg", () -> new ForgeSpawnEggItem(STARSILVER_DRAKE, 0x243E58, 0x52EFD4, new Item.Properties()));
        MOB_ITEMS.register("angler_spider_spawn_egg", () -> new ForgeSpawnEggItem(ANGLER_SPIDER, 0x422D49, 0xF8AE54, new Item.Properties()));
        MOB_ITEMS.register("venom_weaver_spawn_egg", () -> new ForgeSpawnEggItem(VENOM_WEAVER, 0x302342, 0xB1EF49, new Item.Properties()));
        MOB_ITEMS.register("gloam_climber_spawn_egg", () -> new ForgeSpawnEggItem(GLOAM_CLIMBER, 0x18494B, 0xED8940, new Item.Properties()));
        MOB_ITEMS.register("rotwood_beetle_spawn_egg", () -> new ForgeSpawnEggItem(ROTWOOD_BEETLE, 0x493240, 0x9ABA55, new Item.Properties()));
        MOB_ITEMS.register("forest_broodmother_spawn_egg", () -> new ForgeSpawnEggItem(BROODMOTHER, 0x2A1A38, 0xFF9D43, new Item.Properties()));
        MOB_ITEMS.register("lantern_mimic_spawn_egg", () -> new ForgeSpawnEggItem(LANTERN_MIMIC, 0x1D665D, 0x92F4D5, new Item.Properties()));
        MOB_ITEMS.register("echo_bat_spawn_egg", () -> new ForgeSpawnEggItem(ECHO_BAT, 0x413351, 0xE98D52, new Item.Properties()));
        MOB_ITEMS.register("lantern_treant_spawn_egg", () -> new ForgeSpawnEggItem(LANTERN_TREANT, 0x30474A, 0x58DFC1, new Item.Properties()));
        MOB_ITEMS.register(bus);
        MinecraftForge.EVENT_BUS.addListener(EventPriority.LOWEST, RotwoodBulwarkItem::onBlock);
        MinecraftForge.EVENT_BUS.addListener(AetherAnchorItem::onBreakSpeed);
        MinecraftForge.EVENT_BUS.addListener(ForestMerchant::hideLegacyMapHints);
        MinecraftForge.EVENT_BUS.addListener(SilkGrappleItem::onPlayerTick);
        MinecraftForge.EVENT_BUS.addListener(CaveSpearItem::checkInterruptedCharge);
        ParasitismEffect.register(bus);
        ParryStun.register(bus);
        bus.addListener(ForestMobs::attributes);
        bus.addListener(ForestMobs::placements);
        bus.addListener(ForestMobs::creativeTab);
        bus.addListener(ForestMobs::setupDispenser);
        MinecraftForge.EVENT_BUS.addListener(ForestFloorSpawner::onLevelTick);
        MinecraftForge.EVENT_BUS.addListener(MosskinQuiverItem::onDamage);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            ForestTriggers.register();
            GlovesCurio.register();
            QuiverCurio.register();
            TreantHeartCurio.register();
            BulwarkCurio.register();
        }));
    }

    private static void setupDispenser(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> DispenserBlock.registerBehavior(LOACH_BUCKET.get(), new DefaultDispenseItemBehavior() {
            private final DefaultDispenseItemBehavior fallback = new DefaultDispenseItemBehavior();

            @Override
            public ItemStack execute(BlockSource source, ItemStack stack) {
                DispensibleContainerItem bucket = (DispensibleContainerItem) stack.getItem();
                BlockPos target = source.getPos().relative(source.getBlockState().getValue(DispenserBlock.FACING));
                Level level = source.getLevel();
                if (bucket.emptyContents(null, level, target, null, stack)) {
                    bucket.checkExtraContent(null, level, stack, target);
                    return new ItemStack(Items.BUCKET);
                }
                return fallback.dispense(source, stack);
            }
        }));
    }

    private static void attributes(EntityAttributeCreationEvent event) {
        event.put(SKY_RAY.get(), SkyRay.createAttributes().build());
        event.put(BONE_HERMIT.get(), BoneHermit.createAttributes().build());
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

    private static void placements(SpawnPlacementRegisterEvent event) {
        event.register(SKY_RAY.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, SkyRay::canSpawn, REPLACE);
        event.register(BONE_HERMIT.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BoneHermit::canSpawn, REPLACE);
        event.register(STAR_MOTH.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, StarMoth::canSpawn, REPLACE);
        event.register(BOUGH_MONKEY.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, BoughMonkey::canSpawn, REPLACE);
        event.register(GLOAM_OWL.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GloamOwl::canSpawn, REPLACE);
        event.register(GIANT_STAR_MOTH.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GiantStarMoth::canSpawn, REPLACE);
        event.register(MOSS_ANTLER_DEER.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, MossAntlerDeer::canSpawn, REPLACE);
        event.register(TUFTAIL.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Tuftail::canSpawn, REPLACE);
        event.register(PARASOL_CRAB.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, ParasolCrab::canSpawn, REPLACE);
        event.register(LANTERN_LOACH.get(), SpawnPlacements.Type.IN_WATER,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternLoach::canSpawn, REPLACE);
        event.register(VENOM_WEAVER.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, VenomWeaver::canSpawn, REPLACE);
        event.register(ANGLER_SPIDER.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, AnglerSpider::canSpawn, REPLACE);
        event.register(GLOAM_CLIMBER.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, GloamClimber::canSpawn, REPLACE);
        event.register(ROTWOOD_BEETLE.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, RotwoodBeetle::canSpawn, REPLACE);
        event.register(LANTERN_MIMIC.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternMimic::canSpawn, REPLACE);
        event.register(ECHO_BAT.get(), SpawnPlacements.Type.NO_RESTRICTIONS,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, EchoBat::canSpawn, REPLACE);
        event.register(LANTERN_TREANT.get(), SpawnPlacements.Type.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, LanternTreant::canSpawn, REPLACE);
    }

    public static void addToTab(CreativeModeTab.Output output) {
        MOB_ITEMS.getEntries().forEach(item -> output.accept(item.get()));
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.SPAWN_EGGS) {
            MOB_ITEMS.getEntries().forEach(item -> {
                if (item.get() instanceof ForgeSpawnEggItem egg) event.accept(egg);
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
