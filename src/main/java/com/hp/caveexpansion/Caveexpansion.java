package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.BroodConfig;
import com.hp.caveexpansion.entity.ForestMobs;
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
import net.minecraft.world.level.block.CarpetBlock;
import net.minecraft.world.level.block.RootsBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.material.PushReaction;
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
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);

    public static final RegistryObject<RotatedPillarBlock> LOG = BLOCKS.register("gloam_log",
            () -> new RotatedPillarBlock(Properties.copy(Blocks.OAK_LOG)));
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
    public static final RegistryObject<Block> STAR_TILE = BLOCKS.register("starlit_masonry",
            () -> new Block(Properties.copy(Blocks.TUFF).lightLevel(state -> 8)));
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

    private static Properties plant(int light) {
        return Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.SPORE_BLOSSOM)
                .pushReaction(PushReaction.DESTROY).lightLevel(state -> light);
    }

    public Caveexpansion() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ModLoadingContext ctx = ModLoadingContext.get();
        ctx.registerConfig(ModConfig.Type.SERVER, RotwoodConfig.SPEC, "caveexpansion-rotwood.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, WarriorConfig.SPEC, "caveexpansion-warrior.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, TreantConfig.SPEC, "caveexpansion-treant.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, VenomWeaverConfig.SPEC, "caveexpansion-venom-weaver.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, BroodConfig.SPEC, "caveexpansion-broodmother.toml");
        ctx.registerConfig(ModConfig.Type.SERVER, StarsilverDrakeConfig.SPEC, "caveexpansion-starsilver-drake.toml");
        ctx.registerConfig(ModConfig.Type.CLIENT, BroodConfig.CLIENT_SPEC, "caveexpansion-broodmother-client.toml");

        for (var block : BLOCKS.getEntries()) {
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

        BLOCKS.register(bus);
        ITEMS.register(bus);
        LifeEssenceOre.ENTITIES.register(bus);
        CryptVaultBlock.ENTITIES.register(bus);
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
        CaveNetwork.register();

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
                if (!block.getId().equals(FRUIT.getId()) && !block.getId().equals(ENCHANTED_FRUIT.getId())
                        && !block.getId().equals(CRYPT_VAULT.getId())) event.accept(block.get());
            }
        } else if (event.getTabKey() == CreativeModeTabs.FOOD_AND_DRINKS) {
            event.accept(FRUIT.get());
            event.accept(ENCHANTED_FRUIT.get());
        }
    }
}
