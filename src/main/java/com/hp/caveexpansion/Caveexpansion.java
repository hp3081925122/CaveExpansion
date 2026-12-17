package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.RotwoodConfig;
import com.hp.caveexpansion.entity.WarriorConfig;
import com.hp.caveexpansion.entity.TreantConfig;
import com.hp.caveexpansion.entity.VenomWeaverConfig;
import com.hp.caveexpansion.entity.BroodConfig;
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
    public static final DeferredBlock<Block> STAR_TILE = BLOCKS.registerSimpleBlock("starlit_masonry",
            () -> Properties.ofFullCopy(Blocks.TUFF_BRICKS).lightLevel(state -> 8));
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
        container.registerConfig(ModConfig.Type.SERVER, RotwoodConfig.SPEC, "caveexpansion-rotwood.toml");
        container.registerConfig(ModConfig.Type.SERVER, WarriorConfig.SPEC, "caveexpansion-warrior.toml");
        container.registerConfig(ModConfig.Type.SERVER, TreantConfig.SPEC, "caveexpansion-treant.toml");
        container.registerConfig(ModConfig.Type.SERVER, VenomWeaverConfig.SPEC, "caveexpansion-venom-weaver.toml");
        container.registerConfig(ModConfig.Type.SERVER, BroodConfig.SPEC, "caveexpansion-broodmother.toml");
        container.registerConfig(ModConfig.Type.SERVER, StarsilverDrakeConfig.SPEC, "caveexpansion-starsilver-drake.toml");
        container.registerConfig(ModConfig.Type.CLIENT, BroodConfig.CLIENT_SPEC, "caveexpansion-broodmother-client.toml");
        for (var block : BLOCKS.getEntries()) {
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
        BLOCKS.register(bus);
        ITEMS.register(bus);
        LifeEssenceItem.COMPONENTS.register(bus);
        LifeEssenceOre.ENTITIES.register(bus);
        PARTICLES.register(bus);
        ForestMobs.register(bus);
        ForestCavern.register(bus);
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
                    ITEMS.getEntries().forEach(item -> output.accept(item.get()));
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
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            for (var block : BLOCKS.getEntries()) {
                if (block != FRUIT && block != ENCHANTED_FRUIT) event.accept(block.get());
            }
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(FRUIT.get());
            event.accept(ENCHANTED_FRUIT.get());
        }
    }
}
