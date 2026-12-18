package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import com.mojang.serialization.MapCodec;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.Caveexpansion.TOWER_SEAL;

final class TowerSeal extends BaseEntityBlock {
    private static final MapCodec<TowerSeal> CODEC = simpleCodec(TowerSeal::new);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Trial>> TYPE =
            ENTITIES.register("tower_seal", () -> new BlockEntityType<>(Trial::new, TOWER_SEAL.get()));
    static final BooleanProperty LIT = RedstoneLampBlock.LIT;
    // 旧存档内已经放置的战印仍按原塔的六格层高和较小的房间处理。
    private static final BooleanProperty EXPANDED = BooleanProperty.create("expanded");
    private static final IntegerProperty FLOOR = IntegerProperty.create("floor", 1, 7);

    TowerSeal(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FLOOR, 1).setValue(LIT, false).setValue(EXPANDED, false));
    }

    @Override protected MapCodec<TowerSeal> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Trial(pos, state); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FLOOR, LIT, EXPANDED);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide() || !state.getValue(LIT) ? null : createTickerHelper(type, TYPE.get(), Trial::tick);
    }

    // 每层阵容同时决定守卫数量和各位置的类型。
    private enum Guard {
        CLIMBER, ARCHER, WEAVER, BEETLE, TREANT;

        EntityType<? extends Mob> type() {
            return switch (this) {
                case CLIMBER -> ForestMobs.GLOAM_CLIMBER.get();
                case ARCHER -> ForestMobs.ARCHER.get();
                case WEAVER -> ForestMobs.VENOM_WEAVER.get();
                case BEETLE -> ForestMobs.ROTWOOD_BEETLE.get();
                case TREANT -> ForestMobs.LANTERN_TREANT.get();
            };
        }
    }

    private static final Guard[][] WAVES = {
            {Guard.CLIMBER, Guard.CLIMBER, Guard.CLIMBER, Guard.CLIMBER},
            {Guard.ARCHER, Guard.CLIMBER, Guard.CLIMBER, Guard.CLIMBER},
            {Guard.WEAVER, Guard.CLIMBER, Guard.CLIMBER, Guard.CLIMBER, Guard.CLIMBER},
            {Guard.BEETLE, Guard.ARCHER, Guard.CLIMBER, Guard.CLIMBER, Guard.CLIMBER},
            {Guard.ARCHER, Guard.ARCHER, Guard.WEAVER, Guard.CLIMBER, Guard.CLIMBER, Guard.CLIMBER},
            {Guard.BEETLE, Guard.WEAVER, Guard.ARCHER, Guard.ARCHER, Guard.CLIMBER, Guard.CLIMBER},
            {Guard.TREANT, Guard.CLIMBER, Guard.CLIMBER, Guard.ARCHER, Guard.ARCHER, Guard.CLIMBER, Guard.CLIMBER}
    };

    private static final class Trial extends BlockEntity {
        private static final int[][] SPAWNS = {
                {-3, -4}, {3, 4}, {-3, 4}, {3, -4}, {0, -5}, {0, 5}, {-4, 0}, {4, 0},
                {-2, -2}, {2, 2}, {-2, 2}, {2, -2}
        };
        private static final int[][] OLD_SPAWNS = {{-2, -2}, {2, 2}, {-2, 2}, {2, -2}, {0, -3}, {0, 3}};
        private int clearChecks;

        Trial(BlockPos pos, BlockState state) {
            super(TYPE.get(), pos, state);
        }

        private static void tick(Level level, BlockPos pos, BlockState state, Trial trial) {
            if (!(level instanceof ServerLevel server) || level.getGameTime() % 10 != 0) return;
            int floor = state.getValue(FLOOR);
            boolean peaceful = server.getDifficulty() == Difficulty.PEACEFUL;
            var data = trial.getPersistentData();
            boolean expanded = state.getValue(EXPANDED);
            int height = expanded ? 7 : 6;
            int wall = expanded ? 9 : 6;
            double radius = wall - (data.contains("Guard0") ? 0.5 : 1.5);
            Guard[] wave = WAVES[floor - 1];
            int[][] spawns = expanded ? SPAWNS : OLD_SPAWNS;
            Player challenger = null;
            for (Player player : server.players()) {
                if (player.isAlive() && !player.isSpectator() && !player.isCreative()
                        && player.getY() >= pos.getY() - 0.1 && player.getY() < pos.getY() + height - 1
                        && Math.abs(player.getX() - pos.getX() - 0.5) <= radius
                        && Math.abs(player.getZ() - pos.getZ() - 0.5) <= radius) {
                    challenger = player;
                    break;
                }
            }
            boolean pending = false;
            // 每个位置只记录一只守卫，卸载后按原有编号继续，生成失败的空位单独重试。
            int count = expanded ? wave.length : (floor < 5 ? 2 : 3);
            for (int i = 0; i < count; i++) {
                String key = "Guard" + i;
                UUID id = data.read(key, UUIDUtil.CODEC).orElse(null);
                if (peaceful) {
                    if (id != null) {
                        if (server.getEntity(id) instanceof Mob mob) mob.discard();
                        data.remove(key);
                        trial.setChanged();
                    }
                } else if (id == null) {
                    pending = true;
                    if (challenger == null) continue;
                    Mob mob = wave[i].type().create(server, EntitySpawnReason.STRUCTURE);
                    if (mob == null || !position(server, pos, mob, i, spawns)) continue;
                    EventHooks.finalizeMobSpawn(mob, server, server.getCurrentDifficultyAt(mob.blockPosition()), EntitySpawnReason.STRUCTURE, null);
                    mob.setPersistenceRequired();
                    mob.setTarget(challenger);
                    if (!server.addFreshEntity(mob)) continue;
                    data.store(key, UUIDUtil.CODEC, mob.getUUID());
                    trial.setChanged();
                    if (i == 0) challenger.sendOverlayMessage(Component.translatable("message.caveexpansion.tower.start", floor));
                } else if (server.getEntity(id) instanceof Mob mob && mob.isAlive()) {
                    pending = true;
                    // 防止爬墙或掉入梯井的守卫卡在其他楼层。
                    if (mob.getY() < pos.getY() - 0.5 || mob.getY() >= pos.getY() + height - 1
                            || Math.abs(mob.getX() - pos.getX() - 0.5) > wall
                            || Math.abs(mob.getZ() - pos.getZ() - 0.5) > wall) {
                        position(server, pos, mob, i, spawns);
                    }
                }
            }
            // 留出区块重载时实体恢复的时间，且只在挑战者回到本层时结算。
            if (pending || peaceful || challenger == null) trial.clearChecks = 0;
            else if (++trial.clearChecks >= 4) {
                server.setBlock(pos, Blocks.BARREL.defaultBlockState().setValue(BarrelBlock.FACING, Direction.UP), Block.UPDATE_ALL);
                String table = switch (floor) {
                    case 7 -> "chests/gloam_tower_crown";
                    case 5, 6 -> "chests/gloam_tower_upper";
                    case 3, 4 -> "chests/gloam_tower_mid";
                    default -> "chests/gloam_tower_supplies";
                };
                if (server.getBlockEntity(pos) instanceof BarrelBlockEntity barrel) {
                    barrel.setLootTable(ResourceKey.create(Registries.LOOT_TABLE,
                            Identifier.fromNamespaceAndPath(MOD_ID, table)), server.getRandom().nextLong());
                    barrel.setChanged();
                }
                BlockPos above = pos.above(height);
                BlockState next = server.getBlockState(above);
                if (floor < 7 && next.is(TOWER_SEAL.get()) && next.getValue(FLOOR) == floor + 1) {
                    server.setBlock(above, next.setValue(LIT, true), Block.UPDATE_ALL);
                }
                challenger.sendOverlayMessage(Component.translatable("message.caveexpansion.tower.clear", floor));
            }
        }

        private static boolean position(ServerLevel level, BlockPos pos, Mob mob, int slot, int[][] spawns) {
            for (int n = 0; n < spawns.length; n++) {
                int[] offset = spawns[(slot + n) % spawns.length];
                BlockPos at = pos.offset(offset[0], 0, offset[1]);
                var box = mob.getBoundingBox().move(at.getX() + 0.5 - mob.getX(), at.getY() - mob.getY(), at.getZ() + 0.5 - mob.getZ());
                if (!level.noCollision(mob, box) || !level.getEntities(mob, box,
                        e -> e instanceof Mob || e instanceof Player && !e.isSpectator()).isEmpty()) continue;
                mob.snapTo(at, level.getRandom().nextFloat() * 360, 0);
                mob.resetFallDistance();
                return true;
            }
            return false;
        }
    }
}
