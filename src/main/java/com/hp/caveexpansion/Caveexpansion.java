package com.hp.caveexpansion;

import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.TrapDoorBlock;
import com.hp.caveexpansion.mixin.FireBlockAccess;
import com.hp.caveexpansion.entity.BroodConfig;
import com.hp.caveexpansion.entity.MothPotions;
import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.TideLife;
import com.hp.caveexpansion.entity.TideEncounter;
import com.hp.caveexpansion.entity.RotwoodConfig;
import com.hp.caveexpansion.entity.StarsilverDrakeConfig;
import com.hp.caveexpansion.entity.TreantConfig;
import com.hp.caveexpansion.entity.VenomWeaverConfig;
import com.hp.caveexpansion.entity.WarriorConfig;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.RootsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

@Mod(Caveexpansion.MOD_ID)
public final class Caveexpansion {
    public static final String MOD_ID = "caveexpansion";
    public static final ResourceKey<Biome> FOREST = ResourceKey.create(Registries.BIOME,
            new ResourceLocation(MOD_ID, "inverted_forest"));
    public static final ResourceKey<Biome> OSSUARY_SEA = ResourceKey.create(Registries.BIOME,
            new ResourceLocation(MOD_ID, "ossuary_sea"));
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<RotatedPillarBlock> LOG = BLOCKS.register("gloam_log",
            () -> new RotatedPillarBlock(Properties.copy(Blocks.OAK_LOG)) {
                @Override
                public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction action, boolean simulate) {
                    if (action == ToolActions.AXE_STRIP && context.getItemInHand().canPerformAction(action)) {
                        return STRIPPED_GLOAM_LOG.get().withPropertiesOf(state);
                    }
                    return super.getToolModifiedState(state, context, action, simulate);
                }
            });
    public static final RegistryObject<Block> GLOAM_PLANKS = BLOCKS.register("gloam_planks",
            () -> new Block(Properties.copy(Blocks.SPRUCE_PLANKS)));
    public static final RegistryObject<RotatedPillarBlock> STRIPPED_GLOAM_LOG = BLOCKS.register("stripped_gloam_log",
            () -> new RotatedPillarBlock(Properties.copy(Blocks.STRIPPED_SPRUCE_LOG)));
    public static final RegistryObject<StairBlock> GLOAM_STAIRS = BLOCKS.register("gloam_stairs",
            () -> new StairBlock(() -> GLOAM_PLANKS.get().defaultBlockState(), Properties.copy(Blocks.SPRUCE_STAIRS)));
    public static final RegistryObject<SlabBlock> GLOAM_SLAB = BLOCKS.register("gloam_slab",
            () -> new SlabBlock(Properties.copy(Blocks.SPRUCE_SLAB)));
    public static final RegistryObject<FenceBlock> GLOAM_FENCE = BLOCKS.register("gloam_fence",
            () -> new FenceBlock(Properties.copy(Blocks.SPRUCE_FENCE)));
    public static final RegistryObject<FenceGateBlock> GLOAM_FENCE_GATE = BLOCKS.register("gloam_fence_gate",
            () -> new FenceGateBlock(Properties.copy(Blocks.SPRUCE_FENCE_GATE), WoodType.SPRUCE));
    public static final RegistryObject<DoorBlock> GLOAM_DOOR = BLOCKS.register("gloam_door",
            () -> new DoorBlock(Properties.copy(Blocks.SPRUCE_DOOR), BlockSetType.SPRUCE));
    public static final RegistryObject<TrapDoorBlock> GLOAM_TRAPDOOR = BLOCKS.register("gloam_trapdoor",
            () -> new TrapDoorBlock(Properties.copy(Blocks.SPRUCE_TRAPDOOR), BlockSetType.SPRUCE));
    public static final RegistryObject<Block> DECAYED_PLANKS = BLOCKS.register("decayed_planks",
            () -> new Block(Properties.copy(Blocks.SPRUCE_PLANKS)));
    private static final java.util.List<RegistryObject<? extends Block>> WOOD_SET = java.util.List.of(
            GLOAM_PLANKS, STRIPPED_GLOAM_LOG, GLOAM_STAIRS, GLOAM_SLAB, GLOAM_FENCE, GLOAM_FENCE_GATE,
            GLOAM_DOOR, GLOAM_TRAPDOOR, DECAYED_PLANKS);

    // 巨树冠远超原版树叶的支撑距离，使用常绿叶块，避免随机刻连锁检查。
    public static final RegistryObject<Block> LEAVES = BLOCKS.register("gloam_leaves",
            () -> new Block(Properties.of().strength(0.2F).sound(SoundType.AZALEA_LEAVES).noOcclusion()));
    public static final RegistryObject<Block> HUMUS = BLOCKS.register("leaf_mould",
            () -> new Block(Properties.copy(Blocks.ROOTED_DIRT)));
    public static final RegistryObject<CarpetBlock> LITTER = BLOCKS.register("gloam_litter",
            () -> new CarpetBlock(Properties.copy(Blocks.MOSS_CARPET)));
    public static final RegistryObject<SlabBlock> BANK = BLOCKS.register("leaf_mould_slab",
            () -> new SlabBlock(Properties.copy(Blocks.ROOTED_DIRT)));
    public static final RegistryObject<StarfruitBlock> FRUIT = BLOCKS.register("starfruit",
            () -> new StarfruitBlock(Properties.of().noCollission().noOcclusion().strength(0.1F)
                    .sound(SoundType.CAVE_VINES).lightLevel(state -> 12)));
    public static final RegistryObject<StarfruitBlock> ENCHANTED_FRUIT = BLOCKS.register("enchanted_starfruit",
            () -> new StarfruitBlock(Properties.of().noCollission().noOcclusion().strength(0.1F)
                    .sound(SoundType.CAVE_VINES).lightLevel(state -> 15)));

    public static final RegistryObject<Block> TIMBER_CRATE = BLOCKS.register("timber_crate",
            () -> new Block(Properties.copy(Blocks.OAK_PLANKS).strength(1.5F)));
    static final RegistryObject<BroodSacBlock> BROOD_SAC = BLOCKS.register("brood_sac",
            () -> new BroodSacBlock(Properties.of().sound(SoundType.SLIME_BLOCK).instabreak().noOcclusion()));
    public static final RegistryObject<BarrelBlock> GLOAM_BARREL = BLOCKS.register("gloam_barrel",
            () -> new BarrelBlock(Properties.copy(Blocks.BARREL)));
    static final RegistryObject<SilkRopeBlock> SILK_ROPE = BLOCKS.register("silk_rope",
            () -> new SilkRopeBlock(Properties.of().noOcclusion().strength(0.4F).sound(SoundType.WOOL)));
    static final RegistryObject<StarfruitGarlandBlock> STARFRUIT_GARLAND = BLOCKS.register("starfruit_garland",
            () -> new StarfruitGarlandBlock(Properties.of().noCollission().noOcclusion().strength(0.3F).sound(SoundType.CAVE_VINES).lightLevel(state -> 12)));
    public static final RegistryObject<LanternBlock> STARFRUIT_LANTERN = BLOCKS.register("starfruit_lantern",
            () -> new LanternBlock(Properties.copy(Blocks.LANTERN).lightLevel(state -> 15)));
    public static final RegistryObject<Block> GLOAM_TILES = BLOCKS.register("gloam_tiles",
            () -> new Block(Properties.copy(Blocks.DEEPSLATE_BRICKS)));
    public static final RegistryObject<StairBlock> GLOAM_TILE_STAIRS = BLOCKS.register("gloam_tile_stairs",
            () -> new StairBlock(() -> GLOAM_TILES.get().defaultBlockState(), Properties.copy(Blocks.DEEPSLATE_BRICK_STAIRS)));
    public static final RegistryObject<SlabBlock> GLOAM_TILE_SLAB = BLOCKS.register("gloam_tile_slab",
            () -> new SlabBlock(Properties.copy(Blocks.DEEPSLATE_BRICK_SLAB)));
    public static final RegistryObject<Block> STARSILVER_BRICKS = BLOCKS.register("starsilver_bricks",
            () -> new Block(Properties.copy(Blocks.DEEPSLATE_BRICKS)));
    public static final RegistryObject<StairBlock> STARSILVER_BRICK_STAIRS = BLOCKS.register("starsilver_brick_stairs",
            () -> new StairBlock(() -> STARSILVER_BRICKS.get().defaultBlockState(), Properties.copy(Blocks.DEEPSLATE_BRICK_STAIRS)));
    public static final RegistryObject<SlabBlock> STARSILVER_BRICK_SLAB = BLOCKS.register("starsilver_brick_slab",
            () -> new SlabBlock(Properties.copy(Blocks.DEEPSLATE_BRICK_SLAB)));
    public static final RegistryObject<WallBlock> STARSILVER_BRICK_WALL = BLOCKS.register("starsilver_brick_wall",
            () -> new WallBlock(Properties.copy(Blocks.DEEPSLATE_BRICK_WALL)));
    public static final RegistryObject<Block> CRACKED_STARSILVER_BRICKS = BLOCKS.register("cracked_starsilver_bricks",
            () -> new Block(Properties.copy(Blocks.CRACKED_DEEPSLATE_BRICKS)));
    public static final RegistryObject<Block> INSECT_NEST_WALL = BLOCKS.register("insect_nest_wall",
            () -> new Block(Properties.copy(Blocks.BROWN_TERRACOTTA)));
    public static final RegistryObject<Block> BROOD_CELLS = BLOCKS.register("brood_cells",
            () -> new Block(Properties.copy(Blocks.HONEYCOMB_BLOCK)));
    public static final RegistryObject<Block> SILK_COCOON = BLOCKS.register("silk_cocoon",
            () -> new Block(Properties.copy(Blocks.WHITE_WOOL)));
    private static final java.util.List<RegistryObject<? extends Block>> STRUCTURE_DECOR = java.util.List.of(
            GLOAM_TILES, GLOAM_TILE_STAIRS, GLOAM_TILE_SLAB,
            STARSILVER_BRICKS, STARSILVER_BRICK_STAIRS, STARSILVER_BRICK_SLAB, STARSILVER_BRICK_WALL,
            CRACKED_STARSILVER_BRICKS,
            INSECT_NEST_WALL, BROOD_CELLS, SILK_COCOON);

    public static final RegistryObject<RotatedPillarBlock> DECAYED = BLOCKS.register("decayed_log",
            () -> new RotatedPillarBlock(Properties.copy(Blocks.OAK_LOG).strength(0.9F)));
    public static final RegistryObject<RotatedPillarBlock> STIPE = BLOCKS.register("amber_stipe",
            () -> new RotatedPillarBlock(Properties.copy(Blocks.MUSHROOM_STEM).strength(0.5F)));
    public static final RegistryObject<Block> CAP = BLOCKS.register("amber_cap",
            () -> new Block(Properties.copy(Blocks.BROWN_MUSHROOM_BLOCK).sound(SoundType.SHROOMLIGHT)));
    public static final RegistryObject<Block> GILLS = BLOCKS.register("lantern_gills",
            () -> new Block(Properties.copy(Blocks.SHROOMLIGHT).lightLevel(state -> 13)));
    public static final RegistryObject<Block> ALGAE = BLOCKS.register("glow_algae_stone",
            () -> new Block(Properties.copy(Blocks.TUFF).lightLevel(state -> 13)));
    public static final RegistryObject<RootsBlock> MOONBELL = BLOCKS.register("moonbell",
            () -> new RootsBlock(plant(11)));
    public static final RegistryObject<RootsBlock> FERN = BLOCKS.register("ember_fern",
            () -> new RootsBlock(plant(7)));
    static final RegistryObject<HollowObsidian> HOLLOW_OBSIDIAN = BLOCKS.register("hollow_obsidian",
            () -> new HollowObsidian(Properties.copy(Blocks.OBSIDIAN).pushReaction(PushReaction.BLOCK)));
    static final RegistryObject<HollowPortal> HOLLOW_PORTAL = BLOCKS.register("hollow_portal",
            () -> new HollowPortal(Properties.of().noCollission().noOcclusion().strength(-1.0F).sound(SoundType.GLASS)
                    .lightLevel(state -> 11).pushReaction(PushReaction.BLOCK).noLootTable()));
    static final RegistryObject<TowerSeal> TOWER_SEAL = BLOCKS.register("tower_seal",
            () -> new TowerSeal(Properties.copy(Blocks.BEDROCK).noOcclusion()
                    .pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(TowerSeal.LIT) ? 13 : 0)));
    static final RegistryObject<LifeEssenceOre> LIFE_ORE = BLOCKS.register("life_essence_ore",
            () -> new LifeEssenceOre(Properties.copy(Blocks.DEEPSLATE_DIAMOND_ORE)
                    .pushReaction(PushReaction.BLOCK).lightLevel(state -> 6)));
    // 地下墓园主棺宝库（等价还原 1.21 Vault 机关，不加入创造栏，仅在结构中生成）。
    static final RegistryObject<CryptVaultBlock> CRYPT_VAULT = BLOCKS.register("crypt_vault",
            () -> new CryptVaultBlock(Properties.copy(Blocks.DEEPSLATE_BRICKS)
                    .strength(50.0F, 1200.0F).noOcclusion().pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> state.getValue(CryptVaultBlock.ACTIVE) ? 12 : 6)));

    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(ForgeRegistries.FEATURES, MOD_ID);
    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(ForgeRegistries.PARTICLE_TYPES, MOD_ID);
    public static final RegistryObject<SimpleParticleType> SPORE =
            PARTICLES.register("gloam_spore", () -> new SimpleParticleType(false));
    public static final RegistryObject<SimpleParticleType> TIDE_MINNOW =
            PARTICLES.register("tide_minnow", () -> new SimpleParticleType(false));

    private static Properties plant(int light) {
        return Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.SPORE_BLOSSOM)
                .pushReaction(PushReaction.DESTROY).lightLevel(state -> light);
    }

    public Caveexpansion() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext ctx = ModLoadingContext.get();
        ctx.registerConfig(ModConfig.Type.COMMON, HollowDepths.SPEC, "caveexpansion-worldgen.toml");
        MinecraftForge.EVENT_BUS.addListener(HollowPortal::tickPortal);
        ctx.registerConfig(ModConfig.Type.SERVER, RotwoodConfig.SPEC, "caveexpansion-rotwood.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, WarriorConfig.SPEC, "caveexpansion-warrior.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, TreantConfig.SPEC, "caveexpansion-treant.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, VenomWeaverConfig.SPEC, "caveexpansion-venom-weaver.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, BroodConfig.SPEC, "caveexpansion-broodmother.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, TideEncounter.SPEC, "caveexpansion-ossuary-combat.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, MothPotions.SPEC, "caveexpansion-giant-star-moth.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, StarsilverDrakeConfig.SPEC, "caveexpansion-starsilver-drake.toml");
        ctx.registerConfig(ModConfig.Type.CLIENT, BroodConfig.CLIENT_SPEC, "caveexpansion-broodmother-client.toml");

        for (var block : BLOCKS.getEntries()) {
            if (block.getId().equals(HOLLOW_OBSIDIAN.getId())) {
                ITEMS.register("hollow_obsidian", () -> new HollowObsidian.FrameItem(HOLLOW_OBSIDIAN.get(), new Item.Properties()));
                continue;
            }
            if (block.getId().equals(SILK_ROPE.getId())) {
                ITEMS.register("silk_rope", () -> new SilkRopeBlock.RopeItem(SILK_ROPE.get(), new Item.Properties()));
                continue;
            }
            if (block.getId().equals(GLOAM_DOOR.getId())) {
                ITEMS.register("gloam_door", () -> new DoubleHighBlockItem(GLOAM_DOOR.get(), new Item.Properties()));
                continue;
            }
            if (block.getId().equals(TOWER_SEAL.getId()) || block.getId().equals(HOLLOW_PORTAL.getId())) continue;
            if (block.getId().equals(CRYPT_VAULT.getId())) continue;
            var properties = new Item.Properties();
            if (block.getId().equals(FRUIT.getId())) properties.food(Foods.GLOW_BERRIES);
            if (block.getId().equals(ENCHANTED_FRUIT.getId())) {
                properties.rarity(Rarity.EPIC)
                        .food(new FoodProperties.Builder().nutrition(4).saturationMod(0.6F).alwaysEat()
                                .effect(() -> new MobEffectInstance(MobEffects.REGENERATION, 100, 1), 1.0F)
                                .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0), 1.0F)
                                .build());
                ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), properties) {
                    @Override
                    public boolean isFoil(ItemStack stack) {
                        return true;
                    }
                });
            } else {
                ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), properties));
            }
        }
        ITEMS.register("life_essence", () -> new LifeEssenceItem(new Item.Properties()));
        ITEMS.register("structure_test_stick", () -> new StructureTestStick(new Item.Properties()));

        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.registries.MissingMappingsEvent event) -> {
            for (var mapping : event.getMappings(Registries.ITEM, MOD_ID)) {
                if (mapping.getKey().getPath().equals("sailcloth")) mapping.remap(net.minecraft.world.item.Items.STRING);
            }
        });
        BLOCKS.register(bus);
        ITEMS.register(bus);
        LifeEssenceOre.ENTITIES.register(bus);
        TowerSeal.ENTITIES.register(bus);
        CryptVaultBlock.ENTITIES.register(bus);
        PARTICLES.register(bus);
        ForestMobs.register(bus);
        TideLife.register(bus);
        ForestCavern.register(bus);
        GloamWoodProcessor.TYPES.register(bus);
        LanternWaystation.register(bus);
        MosslightVillage.register(bus);
        MosskinRing.register(bus);
        ForestRuin.register(bus);
        OssuarySite.register(bus);
        OssuarySea.register(bus);
        Saltworks.register(bus);
        TideEquipment.register(bus);
        SeaArsenal.register(bus);
        SeaHarvest.register(bus);
        SeaRelics.register(bus);
        MosslightMine.register(bus);
        StarrootSkylight.register(bus);
        CanopyHamlet.register(bus);
        CanopySite.register(bus);
        GiantInsectNest.register(bus);
        StarvineSilver.register(bus);
        AetherAmber.register(bus);
        CaveNetwork.register();

        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.caveexpansion"))
                .icon(() -> new ItemStack(FRUIT.get()))
                .displayItems((parameters, output) -> {
                    ITEMS.getEntries().forEach(item -> {
                        if (item.get() instanceof StructureTestStick) return;
                        if (!item.getId().equals(HOLLOW_OBSIDIAN.getId()) || HollowDepths.enabled()) output.accept(item.get());
                    });
                    ForestMobs.addToTab(output);
                    TideLife.addToTab(output);
                    StarvineSilver.addToTab(output);
                    AetherAmber.addToTab(output);
                    OssuarySea.addToTab(output);
                    Saltworks.addToTab(output);
                    TideEquipment.addToTab(output);
                    SeaArsenal.addToTab(output);
                    SeaHarvest.addToTab(output);
                    SeaRelics.addToTab(output);
                }).build());
        TABS.register(bus);

        FEATURES.register("amber_mushroom", AmberMushroomFeature::new);
        FEATURES.register("hollow_log", HollowLogFeature::new);
        FEATURES.register("crystal_spring", CrystalSpringFeature::new);
        FEATURES.register("gloam_stump", GloamStumpFeature::new);
        FEATURES.register("starvine_silver_ore", StarvineSilverOreFeature::new);
        FEATURES.register("life_essence_ore", LifeEssenceFeature::new);
        FEATURES.register("aether_amber_ore", AmberOreFeature::new);
        FEATURES.register("ore_outcrops", OreOutcropFeature::new);
        FEATURES.register(bus);
        bus.addListener(this::creativeTab);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            HollowCondition.register();
            // 对齐原版木板和去皮原木的燃烧参数，门与活板门不引火。
            var fire = (FireBlockAccess) Blocks.FIRE;
            fire.caveexpansion$setFlammable(STRIPPED_GLOAM_LOG.get(), 5, 5);
            for (var wood : java.util.List.of(GLOAM_PLANKS, DECAYED_PLANKS, GLOAM_SLAB, GLOAM_STAIRS, GLOAM_FENCE, GLOAM_FENCE_GATE)) {
                fire.caveexpansion$setFlammable(wood.get(), 5, 20);
            }
        }));
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.BUILDING_BLOCKS) {
            WOOD_SET.forEach(block -> event.accept(block.get()));
            STRUCTURE_DECOR.forEach(block -> event.accept(block.get()));
        } else if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.accept(GLOAM_BARREL.get());
            event.accept(STARFRUIT_LANTERN.get());
            event.accept(STARFRUIT_GARLAND.get());
            event.accept(SILK_ROPE.get());
            if (HollowDepths.enabled()) event.accept(HOLLOW_OBSIDIAN.get());
        } else if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            for (var block : BLOCKS.getEntries()) {
                if (WOOD_SET.contains(block) || STRUCTURE_DECOR.contains(block)
                        || block.getId().equals(GLOAM_BARREL.getId())
                        || block.getId().equals(STARFRUIT_LANTERN.getId()) || block.getId().equals(STARFRUIT_GARLAND.getId())
                        || block.getId().equals(HOLLOW_OBSIDIAN.getId()) || block.getId().equals(SILK_ROPE.getId())) continue;
                if (block.getId().equals(TOWER_SEAL.getId()) || block.getId().equals(HOLLOW_PORTAL.getId())) continue;
                if (!block.getId().equals(FRUIT.getId()) && !block.getId().equals(ENCHANTED_FRUIT.getId())
                        && !block.getId().equals(CRYPT_VAULT.getId())) event.accept(block.get());
            }
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(FRUIT.get());
            event.accept(ENCHANTED_FRUIT.get());
        }
    }

    public static boolean isMaterial(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof LifeEssenceItem || item == OssuarySea.PEARL.get() || Saltworks.isMaterial(item)
                || item == TideEquipment.TEMPLATE.get()
                || SeaHarvest.isMaterial(item)
                || item == StarvineSilver.RAW.get() || item == StarvineSilver.INGOT.get()
                || AetherAmber.isMaterial(item)
                || item == ForestMobs.ANTLER_MOSS.get() || item == ForestMobs.AMBER_FUNGUS.get()
                || item == ForestMobs.MOTH_DUST.get() || item == ForestMobs.ECHO_MEMBRANE.get()
                || item == ForestMobs.CLIMBER_PAD.get() || item == ForestMobs.GLOAM_FEATHER.get()
                || item == ForestMobs.ROTWOOD_PLATE.get() || item == ForestMobs.BROKEN_MANDIBLE.get()
                || item == ForestMobs.VENOM_WEAVER_FANG.get() || item == ForestMobs.PARASITIC_CORE.get()
                || item == ForestMobs.ANGLER_SPIDER_SILK.get() || item == ForestMobs.BROODMOTHER_SILK.get();
    }
}
