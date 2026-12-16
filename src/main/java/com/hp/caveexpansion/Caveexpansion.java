package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.food.Foods;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(Caveexpansion.MOD_ID)
public final class Caveexpansion {
    public static final String MOD_ID = "caveexpansion";
    public static final ResourceKey<Biome> FOREST = ResourceKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "inverted_forest"));
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final DeferredBlock<RotatedPillarBlock> LOG = BLOCKS.registerBlock("gloam_log",
            RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.OAK_LOG));
    // 巨树冠远超原版树叶的支撑距离，使用常绿叶块，避免随机刻连锁检查。
    public static final DeferredBlock<Block> LEAVES = BLOCKS.registerSimpleBlock("gloam_leaves",
            Properties.of().strength(0.2F).sound(SoundType.AZALEA_LEAVES).noOcclusion());
    public static final DeferredBlock<Block> HUMUS = BLOCKS.registerSimpleBlock("leaf_mould",
            Properties.ofFullCopy(Blocks.ROOTED_DIRT));
    public static final DeferredBlock<CarpetBlock> LITTER = BLOCKS.registerBlock("gloam_litter",
            CarpetBlock::new, Properties.ofFullCopy(Blocks.MOSS_CARPET));
    public static final DeferredBlock<SlabBlock> BANK = BLOCKS.registerBlock("leaf_mould_slab",
            SlabBlock::new, Properties.ofFullCopy(Blocks.ROOTED_DIRT));
    public static final DeferredBlock<StarfruitBlock> FRUIT = BLOCKS.registerBlock("starfruit",
            StarfruitBlock::new, Properties.of().noCollission().noOcclusion().strength(0.1F)
                    .sound(SoundType.CAVE_VINES).lightLevel(state -> 12));

    public static final DeferredBlock<RotatedPillarBlock> DECAYED = BLOCKS.registerBlock("decayed_log",
            RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.OAK_LOG).strength(0.9F));
    public static final DeferredBlock<RotatedPillarBlock> STIPE = BLOCKS.registerBlock("amber_stipe",
            RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.MUSHROOM_STEM).strength(0.5F));
    public static final DeferredBlock<Block> CAP = BLOCKS.registerSimpleBlock("amber_cap",
            Properties.ofFullCopy(Blocks.BROWN_MUSHROOM_BLOCK).sound(SoundType.SHROOMLIGHT));
    public static final DeferredBlock<Block> GILLS = BLOCKS.registerSimpleBlock("lantern_gills",
            Properties.ofFullCopy(Blocks.SHROOMLIGHT).lightLevel(state -> 13));
    public static final DeferredBlock<Block> ALGAE = BLOCKS.registerSimpleBlock("glow_algae_stone",
            Properties.ofFullCopy(Blocks.TUFF).lightLevel(state -> 13));
    public static final DeferredBlock<RootsBlock> MOONBELL = BLOCKS.registerBlock("moonbell",
            RootsBlock::new, plant(11));
    public static final DeferredBlock<RootsBlock> FERN = BLOCKS.registerBlock("ember_fern",
            RootsBlock::new, plant(7));

    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MOD_ID);

    private static final DeferredRegister<ParticleType<?>> PARTICLES = DeferredRegister.create(Registries.PARTICLE_TYPE, MOD_ID);
    public static final DeferredHolder<ParticleType<?>, SimpleParticleType> SPORE =
            PARTICLES.register("gloam_spore", () -> new SimpleParticleType(false));

    private static Properties plant(int light) {
        return Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.SPORE_BLOSSOM)
                .pushReaction(PushReaction.DESTROY).lightLevel(state -> light);
    }

    public Caveexpansion(IEventBus bus) {
        for (var block : BLOCKS.getEntries()) {
            var properties = new Item.Properties();
            if (block == FRUIT) properties.food(Foods.GLOW_BERRIES);
            ITEMS.registerSimpleBlockItem(block, properties);
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        PARTICLES.register(bus);
        ForestMobs.register(bus);
        LanternWaystation.register(bus);
        StarvineSilver.register(bus);
        TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.caveexpansion"))
                .icon(() -> new ItemStack(FRUIT.get()))
                .displayItems((parameters, output) -> {
                    ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                    ForestMobs.addToTab(output);
                    StarvineSilver.addToTab(output);
                }).build());
        TABS.register(bus);
        FEATURES.register("amber_mushroom", AmberMushroomFeature::new);
        FEATURES.register("hollow_log", HollowLogFeature::new);
        FEATURES.register("crystal_spring", CrystalSpringFeature::new);
        FEATURES.register("gloam_stump", GloamStumpFeature::new);
        FEATURES.register("starvine_silver_ore", StarvineSilverOreFeature::new);
        FEATURES.register(bus);
        bus.addListener(this::creativeTab);
    }

    private void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.NATURAL_BLOCKS) {
            for (var block : BLOCKS.getEntries()) {
                if (block != FRUIT) event.accept(block.get());
            }
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(FRUIT.get());
        }
    }
}
