package com.hp.caveexpansion;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class Saltworks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);

    public static final DeferredBlock<Block> ORE = BLOCKS.registerBlock("brine_iron_ore", BrineIronOre::new,
            Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE));
    public static final DeferredBlock<Block> NACRE_ROCK = BLOCKS.registerBlock("pearlstone", Pearlstone::new,
            Properties.ofFullCopy(Blocks.CALCITE).lightLevel(s -> 4));
    public static final DeferredBlock<Block> MARROW = BLOCKS.registerSimpleBlock("resonant_whalebone",
            Properties.ofFullCopy(Blocks.BONE_BLOCK).lightLevel(s -> 12));
    public static final DeferredBlock<Block> VENT = BLOCKS.registerBlock("brine_vent", Vent::new,
            Properties.ofFullCopy(Blocks.DEEPSLATE).lightLevel(s -> 11));
    public static final DeferredBlock<OssuarySea.SeaFan> FLOWER = plant("salt_blossom", 4);
    public static final DeferredBlock<OssuarySea.SeaFan> REED = plant("whistle_reed", 1);
    public static final DeferredBlock<OssuarySea.SeaFan> LACE = plant("ghost_lace", 10);
    static final DeferredBlock<Block> LOG = BLOCKS.registerBlock("driftwood_log", Driftwood::new,
            Properties.ofFullCopy(Blocks.SPRUCE_LOG));
    public static final DeferredBlock<RotatedPillarBlock> STRIPPED = BLOCKS.registerBlock("stripped_driftwood_log",
            RotatedPillarBlock::new, Properties.ofFullCopy(Blocks.STRIPPED_SPRUCE_LOG));
    public static final DeferredBlock<Block> PLANKS = BLOCKS.registerSimpleBlock("driftwood_planks", Properties.ofFullCopy(Blocks.SPRUCE_PLANKS));
    private static final DeferredBlock<StairBlock> STAIRS = BLOCKS.registerBlock("driftwood_stairs",
            p -> new StairBlock(PLANKS.get().defaultBlockState(), p), Properties.ofFullCopy(Blocks.SPRUCE_STAIRS));
    private static final DeferredBlock<SlabBlock> SLAB = BLOCKS.registerBlock("driftwood_slab",
            SlabBlock::new, Properties.ofFullCopy(Blocks.SPRUCE_SLAB));
    private static final DeferredBlock<FenceBlock> FENCE = BLOCKS.registerBlock("driftwood_fence",
            FenceBlock::new, Properties.ofFullCopy(Blocks.SPRUCE_FENCE));
    private static final DeferredBlock<FenceGateBlock> GATE = BLOCKS.registerBlock("driftwood_fence_gate",
            p -> new FenceGateBlock(WoodType.SPRUCE, p), Properties.ofFullCopy(Blocks.SPRUCE_FENCE_GATE));
    private static final DeferredBlock<DoorBlock> DOOR = BLOCKS.registerBlock("driftwood_door",
            p -> new DoorBlock(BlockSetType.SPRUCE, p), Properties.ofFullCopy(Blocks.SPRUCE_DOOR));
    private static final DeferredBlock<TrapDoorBlock> HATCH = BLOCKS.registerBlock("driftwood_trapdoor",
            p -> new TrapDoorBlock(BlockSetType.SPRUCE, p), Properties.ofFullCopy(Blocks.SPRUCE_TRAPDOOR));
    public static final DeferredBlock<Block> LAMP = BLOCKS.registerSimpleBlock("harbor_lamp",
            Properties.ofFullCopy(Blocks.SEA_LANTERN).lightLevel(s -> 15));
    public static final DeferredBlock<Block> CASE = BLOCKS.registerSimpleBlock("brine_steel_block", Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final DeferredBlock<Block> RAW_BLOCK = BLOCKS.registerSimpleBlock("raw_brine_iron_block", Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK));
    public static final DeferredBlock<Block> CHIME = BLOCKS.registerSimpleBlock("whalesong_block",
            Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).lightLevel(s -> 6));

    public static final DeferredItem<Item> RAW = ITEMS.registerSimpleItem("raw_brine_iron");
    public static final DeferredItem<Item> STEEL = ITEMS.registerSimpleItem("brine_steel_ingot");
    public static final DeferredItem<Item> NACRE = ITEMS.registerSimpleItem("nacre");
    public static final DeferredItem<Item> ECHO = ITEMS.registerSimpleItem("whale_echo");
    public static final DeferredItem<Item> SONG = ITEMS.registerSimpleItem("whalesong_ingot", new Item.Properties().fireResistant());
    public static final DeferredItem<Item> SALT = ITEMS.registerSimpleItem("sea_salt");
    public static final DeferredItem<Item> TOKEN = ITEMS.registerSimpleItem("tide_token");
    public static final DeferredItem<Item> KELP = ITEMS.registerSimpleItem("salted_kelp", food(3, 0.6F));
    public static final DeferredItem<Item> FISH = ITEMS.registerSimpleItem("cured_cod", food(7, 0.75F));
    public static final DeferredItem<Item> RATION = ITEMS.registerSimpleItem("sailors_biscuit", new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(6).saturationModifier(0.84F)
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 900, 0), 1).build()));
    public static final DeferredItem<Item> BONBON = ITEMS.registerSimpleItem("pearl_candy", new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.5F).alwaysEdible()
                    .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0), 1)
                    .effect(() -> new MobEffectInstance(MobEffects.WATER_BREATHING, 2400, 0), 1).build()));

    private static final List<DeferredItem<Item>> MATERIALS = List.of(RAW, STEEL, NACRE, ECHO, SONG, SALT, TOKEN);
    private static final List<DeferredItem<Item>> FOOD = List.of(KELP, FISH, RATION, BONBON);
    private static final List<DeferredBlock<?>> NATURAL = List.of(ORE, NACRE_ROCK, MARROW, VENT, FLOWER, REED, LACE, LOG, RAW_BLOCK);

    private Saltworks() {}

    private static DeferredBlock<OssuarySea.SeaFan> plant(String name, int light) {
        return BLOCKS.registerBlock(name, OssuarySea.SeaFan::new, Properties.of().noCollission().noOcclusion()
                .instabreak().sound(SoundType.SPORE_BLOSSOM).pushReaction(PushReaction.DESTROY).lightLevel(s -> light));
    }

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build());
    }

    private static void masonry(String id, Block source) {
        var bricks = BLOCKS.registerSimpleBlock(id + "s", Properties.ofFullCopy(source));
        BLOCKS.registerBlock(id + "_stairs", p -> new StairBlock(bricks.get().defaultBlockState(), p),
                Properties.ofFullCopy(Blocks.DEEPSLATE_BRICK_STAIRS));
        BLOCKS.registerBlock(id + "_slab", SlabBlock::new, Properties.ofFullCopy(Blocks.DEEPSLATE_BRICK_SLAB));
        BLOCKS.registerBlock(id + "_wall", WallBlock::new, Properties.ofFullCopy(Blocks.DEEPSLATE_BRICK_WALL));
    }

    static void register(IEventBus bus) {
        masonry("salt_brick", Blocks.SMOOTH_SANDSTONE);
        masonry("abyssal_tile", Blocks.DEEPSLATE_TILES);
        masonry("nacre_brick", Blocks.PRISMARINE_BRICKS);
        for (var block : BLOCKS.getEntries()) {
            if (block == DOOR) ITEMS.registerItem("driftwood_door", p -> new DoubleHighBlockItem(DOOR.get(), p));
            else ITEMS.registerSimpleBlockItem(block, new Item.Properties());
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(Saltworks::tabs);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            var fire = (FireBlock) Blocks.FIRE;
            fire.setFlammable(LOG.get(), 5, 5);
            fire.setFlammable(STRIPPED.get(), 5, 5);
            for (var wood : List.of(PLANKS, STAIRS, SLAB, FENCE, GATE)) fire.setFlammable(wood.get(), 5, 20);
        }));
    }

    static void addToTab(CreativeModeTab.Output output) {
        BLOCKS.getEntries().forEach(b -> output.accept(b.get()));
        MATERIALS.forEach(i -> output.accept(i.get()));
        FOOD.forEach(i -> output.accept(i.get()));
    }

    static boolean isMaterial(Item item) {
        for (var entry : MATERIALS) if (entry.get() == item) return true;
        return false;
    }

    private static void tabs(BuildCreativeModeTabContentsEvent event) {
        var tab = event.getTabKey();
        if (tab == CreativeModeTabs.INGREDIENTS) MATERIALS.forEach(i -> event.accept(i.get()));
        if (tab == CreativeModeTabs.FOOD_AND_DRINKS) FOOD.forEach(i -> event.accept(i.get()));
        if (tab == CreativeModeTabs.NATURAL_BLOCKS) NATURAL.forEach(b -> event.accept(b.get()));
        if (tab == CreativeModeTabs.BUILDING_BLOCKS) {
            BLOCKS.getEntries().forEach(b -> {
                if (!NATURAL.contains(b)) event.accept(b.get());
            });
        }
    }

    enum Host implements StringRepresentable {
        SHALE("shale"), CHALK("chalk"), SILT("silt"), SALT("salt");

        private final String id;
        Host(String id) { this.id = id; }
        @Override public String getSerializedName() { return id; }
    }

    static final class BrineIronOre extends Block {
        static final EnumProperty<Host> HOST = EnumProperty.create("host", Host.class, Host.SHALE, Host.CHALK, Host.SILT);

        private BrineIronOre(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(HOST, Host.SHALE));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(HOST);
        }
    }

    static final class Pearlstone extends Block {
        static final EnumProperty<Host> HOST = EnumProperty.create("host", Host.class, Host.CHALK, Host.SHALE, Host.SALT);

        private Pearlstone(Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(HOST, Host.CHALK));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(HOST);
        }
    }

    private static final class Driftwood extends RotatedPillarBlock {
        private Driftwood(Properties properties) { super(properties); }

        @Override public BlockState getToolModifiedState(BlockState state, UseOnContext context, ItemAbility ability, boolean simulate) {
            if (ability == ItemAbilities.AXE_STRIP && context.getItemInHand().canPerformAction(ability)) {
                return STRIPPED.get().defaultBlockState().setValue(AXIS, state.getValue(AXIS));
            }
            return super.getToolModifiedState(state, context, ability, simulate);
        }
    }

    private static final class Vent extends Block {
        private Vent(Properties properties) { super(properties); }

        @Override public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
            if (!(entity instanceof ServerPlayer player) || player.isSteppingCarefully() || player.isPassenger()
                    || player.getDeltaMovement().y > 0.1 || !level.isEmptyBlock(pos.above(2))) return;
            var motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, OssuarySea.highTide(level) ? 1.36 : 0.94, motion.z);
            player.resetFallDistance();
            player.hurtMarked = true;
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 110, 0, true, false, false));
            player.playSound(SoundEvents.BUBBLE_COLUMN_UPWARDS_INSIDE, 0.6F, 0.85F);
        }

        @Override public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
            level.addParticle(ParticleTypes.END_ROD, pos.getX() + 0.35 + 0.3 * random.nextDouble(),
                    pos.getY() + 1.02, pos.getZ() + 0.35 + 0.3 * random.nextDouble(), 0, 0.14, 0);
        }
    }
}
