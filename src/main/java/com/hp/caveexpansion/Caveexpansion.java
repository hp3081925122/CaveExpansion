package com.hp.caveexpansion;

import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import com.hp.caveexpansion.mixin.FireBlockAccess;
import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.RotwoodConfig;
import com.hp.caveexpansion.entity.WarriorConfig;
import com.hp.caveexpansion.entity.TreantConfig;
import com.hp.caveexpansion.entity.VenomWeaverConfig;
import com.hp.caveexpansion.entity.BroodConfig;
import com.hp.caveexpansion.entity.MothPotions;
import com.hp.caveexpansion.entity.StarsilverDrakeConfig;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.event.BlockEntityTypeAddBlocksEvent;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Caveexpansion.MOD_ID)
public final class Caveexpansion {
    public static final String MOD_ID = "caveexpansion";
    public static final ResourceKey<Biome> FOREST = ResourceKey.create(Registries.BIOME,
            Identifier.fromNamespaceAndPath(MOD_ID, "inverted_forest"));
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredBlock<RotatedPillarBlock> LOG = BLOCKS.registerBlock("gloam_log",
            RotatedPillarBlock::new, () -> Properties.ofFullCopy(Blocks.OAK_LOG));
    public static final DeferredBlock<Block> GLOAM_PLANKS = BLOCKS.registerBlock("gloam_planks",
            Block::new, () -> Properties.ofFullCopy(Blocks.SPRUCE_PLANKS));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED_GLOAM_LOG = BLOCKS.registerBlock("stripped_gloam_log",
            RotatedPillarBlock::new, () -> Properties.ofFullCopy(Blocks.STRIPPED_SPRUCE_LOG));
    public static final DeferredBlock<StairBlock> GLOAM_STAIRS = BLOCKS.registerBlock("gloam_stairs",
            p -> new StairBlock(GLOAM_PLANKS.get().defaultBlockState(), p), () -> Properties.ofFullCopy(Blocks.SPRUCE_STAIRS));
    public static final DeferredBlock<SlabBlock> GLOAM_SLAB = BLOCKS.registerBlock("gloam_slab",
            SlabBlock::new, () -> Properties.ofFullCopy(Blocks.SPRUCE_SLAB));
    public static final DeferredBlock<FenceBlock> GLOAM_FENCE = BLOCKS.registerBlock("gloam_fence",
            FenceBlock::new, () -> Properties.ofFullCopy(Blocks.SPRUCE_FENCE));
    public static final DeferredBlock<FenceGateBlock> GLOAM_FENCE_GATE = BLOCKS.registerBlock("gloam_fence_gate",
            p -> new FenceGateBlock(WoodType.SPRUCE, p), () -> Properties.ofFullCopy(Blocks.SPRUCE_FENCE_GATE));
    public static final DeferredBlock<DoorBlock> GLOAM_DOOR = BLOCKS.registerBlock("gloam_door",
            p -> new DoorBlock(BlockSetType.SPRUCE, p), () -> Properties.ofFullCopy(Blocks.SPRUCE_DOOR));
    public static final DeferredBlock<TrapDoorBlock> GLOAM_TRAPDOOR = BLOCKS.registerBlock("gloam_trapdoor",
            p -> new TrapDoorBlock(BlockSetType.SPRUCE, p), () -> Properties.ofFullCopy(Blocks.SPRUCE_TRAPDOOR));
    public static final DeferredBlock<Block> DECAYED_PLANKS = BLOCKS.registerBlock("decayed_planks",
            Block::new, () -> Properties.ofFullCopy(Blocks.SPRUCE_PLANKS));
    private static final java.util.List<DeferredBlock<? extends Block>> WOOD_SET = java.util.List.of(
            GLOAM_PLANKS, STRIPPED_GLOAM_LOG, GLOAM_STAIRS, GLOAM_SLAB, GLOAM_FENCE, GLOAM_FENCE_GATE,
            GLOAM_DOOR, GLOAM_TRAPDOOR, DECAYED_PLANKS);

    // 巨树冠远超原版树叶的支撑距离，使用常绿叶块，避免随机刻连锁检查。
    public static final DeferredBlock<Block> LEAVES = BLOCKS.registerSimpleBlock("gloam_leaves",
            p -> p.strength(0.2F).sound(SoundType.AZALEA_LEAVES).noOcclusion());
    public static final DeferredBlock<Block> HUMUS = BLOCKS.registerSimpleBlock("leaf_mould",
            () -> Properties.ofFullCopy(Blocks.ROOTED_DIRT));
    public static final DeferredBlock<CarpetBlock> LITTER = BLOCKS.registerBlock("gloam_litter",
            CarpetBlock::new, () -> Properties.ofFullCopy(Blocks.MOSS_CARPET));
    public static final DeferredBlock<SlabBlock> BANK = BLOCKS.registerBlock("leaf_mould_slab",
            SlabBlock::new, () -> Properties.ofFullCopy(Blocks.ROOTED_DIRT));
    public static final DeferredBlock<StarfruitBlock> FRUIT = BLOCKS.registerBlock("starfruit",
            StarfruitBlock::new, p -> p.noCollision().noOcclusion().strength(0.1F)
                    .sound(SoundType.CAVE_VINES).lightLevel(state -> 12));
    public static final DeferredBlock<StarfruitBlock> ENCHANTED_FRUIT = BLOCKS.registerBlock("enchanted_starfruit",
            StarfruitBlock::new, p -> p.noCollision().noOcclusion().strength(0.1F)
                    .sound(SoundType.CAVE_VINES).lightLevel(state -> 15));

    public static final DeferredBlock<Block> TIMBER_CRATE = BLOCKS.registerSimpleBlock("timber_crate",
            () -> Properties.ofFullCopy(Blocks.OAK_PLANKS).strength(1.5F));
    static final DeferredBlock<BroodSacBlock> BROOD_SAC = BLOCKS.registerBlock("brood_sac",
            BroodSacBlock::new, () -> Properties.of().sound(SoundType.SLIME_BLOCK).instabreak().noOcclusion());
    public static final DeferredBlock<BarrelBlock> GLOAM_BARREL = BLOCKS.registerBlock("gloam_barrel",
            BarrelBlock::new, () -> Properties.ofFullCopy(Blocks.BARREL));
    static final DeferredBlock<SilkRopeBlock> SILK_ROPE = BLOCKS.registerBlock("silk_rope",
            SilkRopeBlock::new, () -> Properties.of().noOcclusion().strength(0.4F).sound(SoundType.WOOL));
    static final DeferredBlock<StarfruitGarlandBlock> STARFRUIT_GARLAND = BLOCKS.registerBlock("starfruit_garland",
            StarfruitGarlandBlock::new, () -> Properties.of().noCollision().noOcclusion().strength(0.3F).sound(SoundType.CAVE_VINES).lightLevel(state -> 12));
    public static final DeferredBlock<LanternBlock> STARFRUIT_LANTERN = BLOCKS.registerBlock("starfruit_lantern",
            LanternBlock::new, () -> Properties.ofFullCopy(Blocks.LANTERN).lightLevel(state -> 15));
    public static final DeferredBlock<Block> GLOAM_TILES = BLOCKS.registerBlock("gloam_tiles",
            Block::new, () -> Properties.ofFullCopy(Blocks.DEEPSLATE_BRICKS));
    public static final DeferredBlock<StairBlock> GLOAM_TILE_STAIRS = BLOCKS.registerBlock("gloam_tile_stairs",
            p -> new StairBlock(GLOAM_TILES.get().defaultBlockState(), p), () -> Properties.ofFullCopy(Blocks.DEEPSLATE_BRICK_STAIRS));
    public static final DeferredBlock<SlabBlock> GLOAM_TILE_SLAB = BLOCKS.registerBlock("gloam_tile_slab",
            SlabBlock::new, () -> Properties.ofFullCopy(Blocks.DEEPSLATE_BRICK_SLAB));
    public static final DeferredBlock<Block> STARSILVER_BRICKS = BLOCKS.registerBlock("starsilver_bricks",
            Block::new, () -> Properties.ofFullCopy(Blocks.DEEPSLATE_BRICKS));
    public static final DeferredBlock<StairBlock> STARSILVER_BRICK_STAIRS = BLOCKS.registerBlock("starsilver_brick_stairs",
            p -> new StairBlock(STARSILVER_BRICKS.get().defaultBlockState(), p), () -> Properties.ofFullCopy(Blocks.DEEPSLATE_BRICK_STAIRS));
    public static final DeferredBlock<SlabBlock> STARSILVER_BRICK_SLAB = BLOCKS.registerBlock("starsilver_brick_slab",
            SlabBlock::new, () -> Properties.ofFullCopy(Blocks.DEEPSLATE_BRICK_SLAB));
    public static final DeferredBlock<WallBlock> STARSILVER_BRICK_WALL = BLOCKS.registerBlock("starsilver_brick_wall",
            WallBlock::new, () -> Properties.ofFullCopy(Blocks.DEEPSLATE_BRICK_WALL));
    public static final DeferredBlock<Block> CRACKED_STARSILVER_BRICKS = BLOCKS.registerBlock("cracked_starsilver_bricks",
            Block::new, () -> Properties.ofFullCopy(Blocks.CRACKED_DEEPSLATE_BRICKS));
    public static final DeferredBlock<Block> INSECT_NEST_WALL = BLOCKS.registerBlock("insect_nest_wall",
            Block::new, () -> Properties.ofFullCopy(Blocks.BROWN_TERRACOTTA));
    public static final DeferredBlock<Block> BROOD_CELLS = BLOCKS.registerBlock("brood_cells",
            Block::new, () -> Properties.ofFullCopy(Blocks.HONEYCOMB_BLOCK));
    public static final DeferredBlock<Block> SILK_COCOON = BLOCKS.registerBlock("silk_cocoon",
            Block::new, () -> Properties.ofFullCopy(Blocks.WHITE_WOOL));
    private static final java.util.List<DeferredBlock<? extends Block>> STRUCTURE_DECOR = java.util.List.of(
            GLOAM_TILES, GLOAM_TILE_STAIRS, GLOAM_TILE_SLAB,
            STARSILVER_BRICKS, STARSILVER_BRICK_STAIRS, STARSILVER_BRICK_SLAB, STARSILVER_BRICK_WALL,
            CRACKED_STARSILVER_BRICKS,
            INSECT_NEST_WALL, BROOD_CELLS, SILK_COCOON);

    public static final DeferredBlock<RotatedPillarBlock> DECAYED = BLOCKS.registerBlock("decayed_log",
            RotatedPillarBlock::new, () -> Properties.ofFullCopy(Blocks.OAK_LOG).strength(0.9F));
    public static final DeferredBlock<RotatedPillarBlock> STIPE = BLOCKS.registerBlock("amber_stipe",
            RotatedPillarBlock::new, () -> Properties.ofFullCopy(Blocks.MUSHROOM_STEM).strength(0.5F));
    public static final DeferredBlock<Block> CAP = BLOCKS.registerSimpleBlock("amber_cap",
            () -> Properties.ofFullCopy(Blocks.BROWN_MUSHROOM_BLOCK).sound(SoundType.SHROOMLIGHT));
    public static final DeferredBlock<Block> GILLS = BLOCKS.registerSimpleBlock("lantern_gills",
            () -> Properties.ofFullCopy(Blocks.SHROOMLIGHT).lightLevel(state -> 13));
    public static final DeferredBlock<Block> ALGAE = BLOCKS.registerSimpleBlock("glow_algae_stone",
            () -> Properties.ofFullCopy(Blocks.TUFF).lightLevel(state -> 13));
    public static final DeferredBlock<NetherRootsBlock> MOONBELL = BLOCKS.registerBlock("moonbell",
            p -> new NetherRootsBlock(BlockTags.SUPPORTS_CRIMSON_ROOTS, p), () -> plant(11));
    public static final DeferredBlock<NetherRootsBlock> FERN = BLOCKS.registerBlock("ember_fern",
            p -> new NetherRootsBlock(BlockTags.SUPPORTS_CRIMSON_ROOTS, p), () -> plant(7));
    static final DeferredBlock<HollowObsidian> HOLLOW_OBSIDIAN = BLOCKS.registerBlock("hollow_obsidian",
            HollowObsidian::new, () -> Properties.ofFullCopy(Blocks.OBSIDIAN).pushReaction(PushReaction.BLOCK));
    static final DeferredBlock<HollowPortal> HOLLOW_PORTAL = BLOCKS.registerBlock("hollow_portal",
            HollowPortal::new, () -> Properties.of().noCollision().noOcclusion().strength(-1.0F).sound(SoundType.GLASS)
                    .lightLevel(state -> 11).pushReaction(PushReaction.BLOCK).noLootTable());
    static final DeferredBlock<TowerSeal> TOWER_SEAL = BLOCKS.registerBlock("tower_seal",
            TowerSeal::new, () -> Properties.ofFullCopy(Blocks.BEDROCK).noOcclusion()
                    .pushReaction(PushReaction.BLOCK).lightLevel(state -> state.getValue(TowerSeal.LIT) ? 13 : 0));
    static final DeferredBlock<LifeEssenceOre> LIFE_ORE = BLOCKS.registerBlock("life_essence_ore",
            LifeEssenceOre::new, () -> Properties.ofFullCopy(Blocks.DEEPSLATE_DIAMOND_ORE)
                    .pushReaction(PushReaction.BLOCK).lightLevel(state -> 6));

    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MOD_ID);

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, MOD_ID);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPORE =
            PARTICLES.register("gloam_spore", () -> new SimpleParticleType(false));

    private static Properties plant(int light) {
        return Properties.of().noCollision().noOcclusion().instabreak().sound(SoundType.SPORE_BLOSSOM)
                .pushReaction(PushReaction.DESTROY).lightLevel(state -> light);
    }

    public Caveexpansion(IEventBus bus, ModContainer container) {
        container.registerConfig(ModConfig.Type.STARTUP, HollowDepths.SPEC, "caveexpansion-worldgen.toml");
        container.registerConfig(ModConfig.Type.SERVER, RotwoodConfig.SPEC, "caveexpansion-rotwood.toml");
        container.registerConfig(ModConfig.Type.SERVER, WarriorConfig.SPEC, "caveexpansion-warrior.toml");
        container.registerConfig(ModConfig.Type.SERVER, TreantConfig.SPEC, "caveexpansion-treant.toml");
        container.registerConfig(ModConfig.Type.SERVER, VenomWeaverConfig.SPEC, "caveexpansion-venom-weaver.toml");
        container.registerConfig(ModConfig.Type.SERVER, BroodConfig.SPEC, "caveexpansion-broodmother.toml");
        container.registerConfig(ModConfig.Type.SERVER, MothPotions.SPEC, "caveexpansion-giant-star-moth.toml");
        container.registerConfig(ModConfig.Type.SERVER, StarsilverDrakeConfig.SPEC, "caveexpansion-starsilver-drake.toml");
        container.registerConfig(ModConfig.Type.CLIENT, BroodConfig.CLIENT_SPEC, "caveexpansion-broodmother-client.toml");
        for (var block : BLOCKS.getEntries()) {
            if (block.getId().equals(HOLLOW_OBSIDIAN.getId())) {
                ITEMS.registerItem("hollow_obsidian", p -> new HollowObsidian.FrameItem(HOLLOW_OBSIDIAN.get(), p), p -> p.useBlockDescriptionPrefix());
                continue;
            }
            if (block.getId().equals(SILK_ROPE.getId())) {
                ITEMS.registerItem("silk_rope", p -> new SilkRopeBlock.RopeItem(SILK_ROPE.get(), p), p -> p.useBlockDescriptionPrefix());
                continue;
            }
            if (block == GLOAM_DOOR) {
                ITEMS.registerItem("gloam_door", p -> new DoubleHighBlockItem(GLOAM_DOOR.get(), p), p -> p.useBlockDescriptionPrefix());
                continue;
            }
            if (block == TOWER_SEAL || block == HOLLOW_PORTAL) continue;
            if (block == FRUIT) {
                ITEMS.registerSimpleBlockItem(block, p -> p.food(Foods.GLOW_BERRIES));
            } else if (block == ENCHANTED_FRUIT) {
                // 26.1.2 移除 Block#appendHoverText，附魔星灯果的提示改为挂在对应的 BlockItem 上。
                ITEMS.registerItem(block.getId().getPath(), p -> new BlockItem(block.get(), p) {
                    @Override
                    @SuppressWarnings("deprecation")
                    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                                Consumer<Component> lines, TooltipFlag flag) {
                        StarfruitBlock.appendEnchantedTooltip(lines);
                    }
                }, p -> p.useBlockDescriptionPrefix()
                        .rarity(Rarity.EPIC)
                        .component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true)
                        .food(new FoodProperties.Builder().nutrition(4).saturationModifier(0.6F).alwaysEdible().build(),
                                Consumables.defaultFood()
                                        .onConsume(new ApplyStatusEffectsConsumeEffect(List.of(
                                                new MobEffectInstance(MobEffects.REGENERATION, 100, 1),
                                                new MobEffectInstance(MobEffects.NIGHT_VISION, 1200, 0)), 1.0F))
                                        .build()));
            } else {
                ITEMS.registerSimpleBlockItem(block);
            }
        }
        ITEMS.registerItem("life_essence", LifeEssenceItem::new);
        ITEMS.registerItem("structure_test_stick", StructureTestStick::new);
        // 将旧存档中已移除的方块和对应物品映射到现有方块。
        var oldPillar = Identifier.fromNamespaceAndPath(MOD_ID, "gloam_pillar");
        var oldMasonry = Identifier.fromNamespaceAndPath(MOD_ID, "starlit_masonry");
        var oldChiseledBricks = Identifier.fromNamespaceAndPath(MOD_ID, "chiseled_starsilver_bricks");
        var oldWallLamp = Identifier.fromNamespaceAndPath(MOD_ID, "starsilver_wall_lamp");
        BLOCKS.addAlias(oldPillar, LOG.getId());
        ITEMS.addAlias(oldPillar, LOG.getId());
        BLOCKS.addAlias(oldMasonry, ALGAE.getId());
        ITEMS.addAlias(oldMasonry, ALGAE.getId());
        BLOCKS.addAlias(oldChiseledBricks, STARSILVER_BRICKS.getId());
        ITEMS.addAlias(oldChiseledBricks, STARSILVER_BRICKS.getId());
        BLOCKS.addAlias(oldWallLamp, Identifier.withDefaultNamespace("soul_wall_torch"));
        ITEMS.addAlias(oldWallLamp, Identifier.withDefaultNamespace("soul_torch"));
        HollowCondition.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        LifeEssenceItem.COMPONENTS.register(bus);
        LifeEssenceOre.ENTITIES.register(bus);
        TowerSeal.ENTITIES.register(bus);
        PARTICLES.register(bus);
        ForestMobs.register(bus);
        ForestCavern.register(bus);
        GloamWoodProcessor.TYPES.register(bus);
        LanternWaystation.register(bus);
        MosslightVillage.register(bus);
        MosskinRing.register(bus);
        ForestRuin.register(bus);
        MosslightMine.register(bus);
        StarrootSkylight.register(bus);
        CanopyHamlet.register(bus);
        CanopySite.register(bus);
        GiantInsectNest.register(bus);
        StarvineSilver.register(bus);
        AetherAmber.register(bus);
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.caveexpansion"))
                .icon(() -> new ItemStack(FRUIT.get()))
                .displayItems((parameters, output) -> {
                    ITEMS.getEntries().forEach(item -> {
                        if (item.get() instanceof StructureTestStick) return;
                        if (!item.getId().equals(HOLLOW_OBSIDIAN.getId()) || HollowDepths.enabled()) output.accept(item.get());
                    });
                    ForestMobs.addToTab(output);
                    StarvineSilver.addToTab(output);
                    AetherAmber.addToTab(output);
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
        bus.addListener((BlockEntityTypeAddBlocksEvent event) -> event.modify(BlockEntityType.BARREL, GLOAM_BARREL.get()));
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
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
                if (block == TOWER_SEAL || block == HOLLOW_PORTAL) continue;
                if (block != FRUIT && block != ENCHANTED_FRUIT) event.accept(block.get());
            }
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(FRUIT.get());
            event.accept(ENCHANTED_FRUIT.get());
        }
    }

    public static boolean isMaterial(ItemStack stack) {
        Item item = stack.getItem();
        return item instanceof LifeEssenceItem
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
