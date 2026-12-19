package com.hp.caveexpansion;

import com.hp.caveexpansion.mixin.FireBlockAccess;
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
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.WoodType;
import net.minecraft.world.level.material.PushReaction;
import net.minecraftforge.common.ToolAction;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class Saltworks {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);

    public static final RegistryObject<Block> ORE = BLOCKS.register("brine_iron_ore",
            () -> new BrineIronOre(Properties.copy(Blocks.DEEPSLATE_IRON_ORE)));
    public static final RegistryObject<Block> NACRE_ROCK = BLOCKS.register("pearlstone",
            () -> new Pearlstone(Properties.copy(Blocks.CALCITE).lightLevel(s -> 4)));
    public static final RegistryObject<Block> MARROW = BLOCKS.register("resonant_whalebone",
            () -> new Block(Properties.copy(Blocks.BONE_BLOCK).lightLevel(s -> 12)));
    public static final RegistryObject<Block> VENT = BLOCKS.register("brine_vent",
            () -> new Vent(Properties.copy(Blocks.DEEPSLATE).lightLevel(s -> 11)));
    public static final RegistryObject<OssuarySea.SeaFan> FLOWER = plant("salt_blossom", 4);
    public static final RegistryObject<OssuarySea.SeaFan> REED = plant("whistle_reed", 1);
    public static final RegistryObject<OssuarySea.SeaFan> LACE = plant("ghost_lace", 10);
    static final RegistryObject<Block> LOG = BLOCKS.register("driftwood_log", () -> new Driftwood(Properties.copy(Blocks.SPRUCE_LOG)));
    public static final RegistryObject<RotatedPillarBlock> STRIPPED = BLOCKS.register("stripped_driftwood_log",
            () -> new RotatedPillarBlock(Properties.copy(Blocks.STRIPPED_SPRUCE_LOG)));
    public static final RegistryObject<Block> PLANKS = BLOCKS.register("driftwood_planks", () -> new Block(Properties.copy(Blocks.SPRUCE_PLANKS)));
    private static final RegistryObject<StairBlock> STAIRS = BLOCKS.register("driftwood_stairs",
            () -> new StairBlock(PLANKS.get().defaultBlockState(), Properties.copy(Blocks.SPRUCE_STAIRS)));
    private static final RegistryObject<SlabBlock> SLAB = BLOCKS.register("driftwood_slab", () -> new SlabBlock(Properties.copy(Blocks.SPRUCE_SLAB)));
    private static final RegistryObject<FenceBlock> FENCE = BLOCKS.register("driftwood_fence", () -> new FenceBlock(Properties.copy(Blocks.SPRUCE_FENCE)));
    private static final RegistryObject<FenceGateBlock> GATE = BLOCKS.register("driftwood_fence_gate",
            () -> new FenceGateBlock(Properties.copy(Blocks.SPRUCE_FENCE_GATE), WoodType.SPRUCE));
    private static final RegistryObject<DoorBlock> DOOR = BLOCKS.register("driftwood_door",
            () -> new DoorBlock(Properties.copy(Blocks.SPRUCE_DOOR), BlockSetType.SPRUCE));
    private static final RegistryObject<TrapDoorBlock> HATCH = BLOCKS.register("driftwood_trapdoor",
            () -> new TrapDoorBlock(Properties.copy(Blocks.SPRUCE_TRAPDOOR), BlockSetType.SPRUCE));
    public static final RegistryObject<Block> LAMP = BLOCKS.register("harbor_lamp",
            () -> new Block(Properties.copy(Blocks.SEA_LANTERN).lightLevel(s -> 15)));
    public static final RegistryObject<Block> CASE = BLOCKS.register("brine_steel_block", () -> new Block(Properties.copy(Blocks.IRON_BLOCK)));
    public static final RegistryObject<Block> RAW_BLOCK = BLOCKS.register("raw_brine_iron_block", () -> new Block(Properties.copy(Blocks.RAW_IRON_BLOCK)));
    public static final RegistryObject<Block> CHIME = BLOCKS.register("whalesong_block",
            () -> new Block(Properties.copy(Blocks.AMETHYST_BLOCK).lightLevel(s -> 6)));

    public static final RegistryObject<Item> RAW = ITEMS.register("raw_brine_iron", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> STEEL = ITEMS.register("brine_steel_ingot", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> NACRE = ITEMS.register("nacre", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> ECHO = ITEMS.register("whale_echo", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> SONG = ITEMS.register("whalesong_ingot", () -> new Item(new Item.Properties().fireResistant()));
    public static final RegistryObject<Item> SALT = ITEMS.register("sea_salt", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> TOKEN = ITEMS.register("tide_token", () -> new Item(new Item.Properties()));
    public static final RegistryObject<Item> KELP = ITEMS.register("salted_kelp", () -> new Item(food(3, 0.6F)));
    public static final RegistryObject<Item> FISH = ITEMS.register("cured_cod", () -> new Item(food(7, 0.75F)));
    public static final RegistryObject<Item> RATION = ITEMS.register("sailors_biscuit",
            () -> new Item(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(6).saturationMod(0.84F)
                    .effect(() -> new MobEffectInstance(MobEffects.DIG_SPEED, 900, 0), 1).build())));
    public static final RegistryObject<Item> BONBON = ITEMS.register("pearl_candy",
            () -> new Item(new Item.Properties()
            .food(new FoodProperties.Builder().nutrition(3).saturationMod(0.5F).alwaysEat()
                    .effect(() -> new MobEffectInstance(MobEffects.NIGHT_VISION, 2400, 0), 1)
                    .effect(() -> new MobEffectInstance(MobEffects.WATER_BREATHING, 2400, 0), 1).build())));

    private static final List<RegistryObject<Item>> MATERIALS = List.of(RAW, STEEL, NACRE, ECHO, SONG, SALT, TOKEN);
    private static final List<RegistryObject<Item>> FOOD = List.of(KELP, FISH, RATION, BONBON);
    private static final List<RegistryObject<? extends Block>> NATURAL = List.of(ORE, NACRE_ROCK, MARROW, VENT, FLOWER, REED, LACE, LOG, RAW_BLOCK);

    private Saltworks() {}

    private static RegistryObject<OssuarySea.SeaFan> plant(String name, int light) {
        return BLOCKS.register(name,
            () -> new OssuarySea.SeaFan(Properties.of().noCollission().noOcclusion()
                .instabreak().sound(SoundType.SPORE_BLOSSOM).pushReaction(PushReaction.DESTROY).lightLevel(s -> light)));
    }

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationMod(saturation).build());
    }

    private static void masonry(String id, Block source) {
        var bricks = BLOCKS.register(id + "s", () -> new Block(Properties.copy(source)));
        BLOCKS.register(id + "_stairs",
            () -> new StairBlock(bricks.get().defaultBlockState(), Properties.copy(Blocks.DEEPSLATE_BRICK_STAIRS)));
        BLOCKS.register(id + "_slab", () -> new SlabBlock(Properties.copy(Blocks.DEEPSLATE_BRICK_SLAB)));
        BLOCKS.register(id + "_wall", () -> new WallBlock(Properties.copy(Blocks.DEEPSLATE_BRICK_WALL)));
    }

    static void register(IEventBus bus) {
        masonry("salt_brick", Blocks.SMOOTH_SANDSTONE);
        masonry("abyssal_tile", Blocks.DEEPSLATE_TILES);
        masonry("nacre_brick", Blocks.PRISMARINE_BRICKS);
        for (var block : BLOCKS.getEntries()) {
            if (block.getId().equals(DOOR.getId())) ITEMS.register("driftwood_door", () -> new DoubleHighBlockItem(DOOR.get(), new Item.Properties()));
            else ITEMS.register(block.getId().getPath(),
            () -> new BlockItem(block.get(), new Item.Properties()));
        }
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener(Saltworks::tabs);
        bus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            var fire = (FireBlockAccess) Blocks.FIRE;
            fire.caveexpansion$setFlammable(LOG.get(), 5, 5);
            fire.caveexpansion$setFlammable(STRIPPED.get(), 5, 5);
            for (var wood : List.of(PLANKS, STAIRS, SLAB, FENCE, GATE)) fire.caveexpansion$setFlammable(wood.get(), 5, 20);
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

        @Override public BlockState getToolModifiedState(BlockState state, UseOnContext context, ToolAction ability, boolean simulate) {
            if (ability == ToolActions.AXE_STRIP && context.getItemInHand().canPerformAction(ability)) {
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
