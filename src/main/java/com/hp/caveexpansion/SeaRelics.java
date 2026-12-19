package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.TideEncounter;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;
import static com.hp.caveexpansion.entity.TideEncounter.*;

public final class SeaRelics {
    private static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    static final IntegerProperty STAGE = IntegerProperty.create("stage", 0, 2);
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    static final BooleanProperty READY = BlockStateProperties.LIT;
    private static final int[][] SEQUENCES = {{0,1,2}, {0,2,1}, {1,0,2}, {1,2,0}, {2,0,1}, {2,1,0}};

    static final RegistryObject<SaltPan> PAN = BLOCKS.register("brine_pan",
            () -> new SaltPan(Properties.copy(Blocks.COPPER_BLOCK).noOcclusion().pushReaction(PushReaction.BLOCK)));
    static final RegistryObject<Font> FONT = BLOCKS.register("moon_font",
            () -> new Font(Properties.copy(Blocks.PRISMARINE).noOcclusion().lightLevel(state -> state.getValue(READY) ? 13 : 2)
                    .pushReaction(PushReaction.BLOCK)));
    static final RegistryObject<Chime> CHIME = BLOCKS.register("tide_chime",
            () -> new Chime(Properties.copy(Blocks.COPPER_BLOCK).noOcclusion().sound(SoundType.AMETHYST)));
    static final RegistryObject<Vault> VAULT = BLOCKS.register("tide_lock",
            () -> new Vault(Properties.copy(Blocks.DEEPSLATE_TILES).noOcclusion().strength(20, 1200).pushReaction(PushReaction.BLOCK)
                    .lightLevel(state -> 4 + state.getValue(STAGE) * 4)));
    static final RegistryObject<TideAltar> HELM = altar("corsair_helm", CAPTAIN);
    static final RegistryObject<TideAltar> BELL = altar("bell_plinth", WARDEN);
    static final RegistryObject<TideAltar> THRONE = altar("reef_throne", CROWN);
    static final RegistryObject<TideAltar> STAR = altar("star_altar", NAVIGATOR);
    static final RegistryObject<TideAltar> BONE = altar("bone_altar", LEVIATHAN);

    private static RegistryObject<TideAltar> altar(String id, TideEncounter kind) {
        return BLOCKS.register(id,
            () -> new TideAltar(Properties.copy(Blocks.DEEPSLATE_TILES).noOcclusion()
                .strength(7, 1200).lightLevel(state -> kind.boss() ? 12 : 8).pushReaction(PushReaction.BLOCK), kind));
    }

    static final RegistryObject<OfferingPot> OFFERING_POT = BLOCKS.register("moon_offering_pot", OfferingPot::new);

    private SeaRelics() {}

    static void register(IEventBus bus) {
        for (var block : BLOCKS.getEntries()) {
            if (block.getId().equals(OFFERING_POT.getId())) continue;
            ITEMS.register(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
        }
        OfferingPot.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) ITEMS.getEntries().forEach(i -> event.accept(i.get()));
        });
    }

    static void addToTab(CreativeModeTab.Output output) {
        ITEMS.getEntries().forEach(i -> output.accept(i.get()));
    }

    static int note(long seed, BlockPos center, int index) {
        long key = new ForestTerrain(seed).hash(center.getX(), center.getZ());
        return SEQUENCES[Math.floorMod(key, SEQUENCES.length)][index];
    }

    static Block inlay(int tone) {
        return switch (tone) {
            case 0 -> OssuarySea.BONE.get();
            case 1 -> OssuarySea.REEF.get();
            default -> OssuarySea.GLASS.get();
        };
    }

    private static void tell(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.caveexpansion.ossuary." + key, args), true);
    }

    static final class Chime extends Block {
        private static final VoxelShape SHAPE = Block.box(2, 0, 2, 14, 15, 14);

        Chime(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(FACING);
        }

        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        }

        @Override public BlockState rotate(BlockState state, Rotation turn) {
            return state.setValue(FACING, turn.rotate(state.getValue(FACING)));
        }

        @Override public BlockState mirror(BlockState state, Mirror mirror) {
            return state.rotate(mirror.getRotation(state.getValue(FACING)));
        }

        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SHAPE;
        }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
            if (!(level instanceof ServerLevel server)) return InteractionResult.SUCCESS;
            var base = level.getBlockState(pos.below());
            int tone = base.is(inlay(0)) ? 0 : base.is(inlay(1)) ? 1 : base.is(inlay(2)) ? 2 : -1;
            float pitch = switch (tone) { case 0 -> 0.75F; case 1 -> 1; case 2 -> 1.5F; default -> 0.55F; };
            server.playSound(null, pos, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.BLOCKS, 1.5F, pitch);
            var center = pos.relative(state.getValue(FACING), 4);
            if (tone >= 0 && level.isLoaded(center) && level.mayInteract(player, center)) {
                var lock = server.getBlockState(center);
                if (lock.is(VAULT.get())) Vault.ring(server, player, center, lock, tone);
            }
            return InteractionResult.CONSUME;
        }
    }

    static final class Vault extends Block {
        Vault(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(STAGE);
        }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!level.isClientSide) tell(player, "lock", state.getValue(STAGE));
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        static void ring(ServerLevel level, Player player, BlockPos pos, BlockState state, int tone) {
            int done = state.getValue(STAGE);
            // 按住右键重复敲同一只钟时，不把延音计作下一声。
            if (done > 0 && note(level.getSeed(), pos, done - 1) == tone) return;
            if (tone != note(level.getSeed(), pos, done)) {
                level.setBlock(pos, state.setValue(STAGE, 0), Block.UPDATE_ALL);
                level.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 1, 0.8F);
                tell(player, "miss");
            } else if (done < 2) {
                level.setBlock(pos, state.setValue(STAGE, done + 1), Block.UPDATE_ALL);
                tell(player, "strike", done + 1);
            } else if (level.setBlock(pos, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), Block.UPDATE_ALL)) {
                if (level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
                    barrel.setLootTable(new ResourceLocation(MOD_ID, "chests/tide_vault_prize"), level.random.nextLong());
                    barrel.setChanged();
                }
                level.playSound(null, pos, SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.BLOCKS, 1.1F, 1);
                tell(player, "unsealed");
            }
        }
    }

    static final class SaltPan extends Block {
        SaltPan(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(STAGE, 0));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(STAGE);
        }

        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SeaRelicShapes.BRINE_PAN;
        }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(Items.WATER_BUCKET)) return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
            if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
            if (!level.isClientSide) {
                if (state.getValue(STAGE) != 0) {
                    tell(player, "pan_busy");
                } else if (level.setBlock(pos, state.setValue(STAGE, 1), Block.UPDATE_ALL)) {
                    if (!player.isCreative()) {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.BUCKET)));
                    }
                    level.scheduleTick(pos, this, level.getBiome(pos).is(OSSUARY_SEA) ? 600 : 1200);
                    level.playSound(null, pos, SoundEvents.BUCKET_EMPTY, SoundSource.BLOCKS, 1, 1);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            if (state.getValue(STAGE) == 1) level.setBlock(pos, state.setValue(STAGE, 2), Block.UPDATE_ALL);
        }

        private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
            if (!level.isClientSide) {
                int stage = state.getValue(STAGE);
                if (stage != 2) tell(player, stage == 0 ? "pan_empty" : "pan_busy");
                else if (level.setBlock(pos, state.setValue(STAGE, 0), Block.UPDATE_ALL)) {
                    popResource(level, pos.above(), new ItemStack(Saltworks.SALT.get(), 3));
                    level.playSound(null, pos, SoundEvents.CALCITE_BREAK, SoundSource.BLOCKS, 1, 1.15F);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    static final class Font extends Block {
        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return SeaRelicShapes.MOON_FONT;
        }

        Font(Properties properties) {
            super(properties);
            registerDefaultState(stateDefinition.any().setValue(READY, true));
        }

        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
            builder.add(READY);
        }

        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            ItemStack stack = player.getItemInHand(hand);
            if (!stack.is(OssuarySea.PEARL.get())) return hand == InteractionHand.MAIN_HAND ? useWithoutItem(state, level, pos, player, hit) : InteractionResult.PASS;
            if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
            if (!level.isClientSide) {
                if (!state.getValue(READY)) tell(player, "font_empty");
                else if (!OssuarySea.highTide(level) || stack.getCount() < 4) tell(player, "font");
                else if (level.setBlock(pos, state.setValue(READY, false), Block.UPDATE_ALL)) {
                    if (!player.getAbilities().instabuild) stack.shrink(4);
                    level.scheduleTick(pos, this, OssuarySea.PERIOD);
                    popResource(level, pos.above(), new ItemStack(SeaHarvest.TEAR.get()));
                    level.playSound(null, pos, SoundEvents.CONDUIT_ACTIVATE, SoundSource.BLOCKS, 1, 0.8F);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        private InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
            if (!level.isClientSide) tell(player, state.getValue(READY) ? "font" : "font_empty");
            return InteractionResult.sidedSuccess(level.isClientSide);
        }

        @Override public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
            level.setBlock(pos, state.setValue(READY, true), Block.UPDATE_ALL);
        }
    }
}
