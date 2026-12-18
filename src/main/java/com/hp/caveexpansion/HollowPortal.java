package com.hp.caveexpansion;

import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.game.ClientboundLevelEventPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import static com.hp.caveexpansion.Caveexpansion.*;

final class HollowPortal extends Block {
    static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final VoxelShape X_PLANE = box(0, 0, 6, 16, 16, 10);
    private static final VoxelShape Z_PLANE = box(6, 0, 0, 10, 16, 16);
    private static final String HOME = "caveexpansion:HollowPortalHome";
    private static final String EXIT = "caveexpansion:HollowPortalExit";

    @Override
    public boolean isEnabled(FeatureFlagSet flags) {
        return HollowDepths.enabled() && super.isEnabled(flags);
    }

    HollowPortal(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.X));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? X_PLANE : Z_PLANE;
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    private static Direction along(BlockState state) {
        return state.getValue(AXIS) == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
    }

    @Override
    public BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos adjacent) {
        if (side.getAxis().isHorizontal() && side.getAxis() != state.getValue(AXIS)) return state;
        if (neighbor == state) return state;
        if (neighbor.is(HOLLOW_OBSIDIAN.get()) && HollowFrame.find(level, pos, along(state), true) != null) return state;
        return Blocks.AIR.defaultBlockState();
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!HollowDepths.enabled()) return;
        if (random.nextInt(100) == 0) {
            level.playLocalSound(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                    SoundEvents.PORTAL_AMBIENT, SoundSource.BLOCKS, 0.35F, 1.15F, false);
        }
    }

    // 此版本没有通用传送门处理器。每刻只计算一次停留时间，跨过多个门面方块不加速。
    private static final Map<ServerPlayer, Passage> PASSAGES = new WeakHashMap<>();

    private static final class Passage {
        BlockPos contact;
        int elapsed;
    }

    @Override
    public void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        if (!HollowDepths.enabled() || !(entity instanceof Player player) || !player.isAlive() || player.isPassenger()
                || !HollowDepths.supportsForest(level)) return;
        if (level.isClientSide) {
            player.handleInsidePortal(pos);
        } else if (player instanceof ServerPlayer traveler) {
            if (traveler.isOnPortalCooldown()) {
                traveler.setPortalCooldown();
                PASSAGES.remove(traveler);
            } else {
                PASSAGES.computeIfAbsent(traveler, p -> new Passage()).contact = pos.immutable();
            }
        }
    }

    static void tickPortal(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
        Passage passage = PASSAGES.get(player);
        if (passage == null) return;
        BlockPos pos = passage.contact;
        passage.contact = null;
        if (pos == null || player.isPassenger() || !player.isAlive() || player.isOnPortalCooldown()) {
            passage.elapsed -= 4;
            if (passage.elapsed <= 0) PASSAGES.remove(player);
            return;
        }
        if (passage.elapsed++ < player.getPortalWaitTime()) return;
        PASSAGES.remove(player);
        player.setPortalCooldown();
        HOLLOW_PORTAL.get().travel(player.serverLevel(), player, pos);
    }

    private void travel(ServerLevel source, ServerPlayer player, BlockPos pos) {
        BlockState state = source.getBlockState(pos);
        if (!state.is(this)) return;
        HollowFrame gate = HollowFrame.find(source, pos, along(state), true);
        if (gate == null) return;
        boolean entering = source.dimension() == Level.OVERWORLD;
        ServerLevel target = source.getServer().getLevel(entering ? HollowDepths.LEVEL : Level.OVERWORLD);
        if (target == null) return;
        var data = player.getPersistentData();
        BlockPos home = data.contains(HOME) ? BlockPos.of(data.getLong(HOME)) : null;
        BlockPos feet;
        if (entering) {
            feet = gate.origin().equals(home) && data.contains(EXIT) ? BlockPos.of(data.getLong(EXIT)) : null;
            if (!active(target, feet)) feet = findExit(target, gate);
        } else {
            feet = active(target, home) ? home : home == null ? null : landing(target, home);
            if (feet == null) feet = landing(target, target.getSharedSpawnPos());
        }
        if (feet == null) {
            player.displayClientMessage(Component.translatable("message.caveexpansion.hollow_portal.blocked"), true);
            return;
        }
        if (!player.teleportTo(target, feet.getX() + 0.5, feet.getY(), feet.getZ() + 0.5,
                Set.of(), player.getYRot(), player.getXRot())) return;
        if (entering) {
            data.putLong(HOME, gate.origin().asLong());
            data.putLong(EXIT, feet.asLong());
        }
        player.resetFallDistance();
        player.setDeltaMovement(Vec3.ZERO);
        player.connection.send(new ClientboundLevelEventPacket(1032, BlockPos.ZERO, 0, false));
    }

    private static boolean active(ServerLevel level, BlockPos pos) {
        if (pos == null || !level.getWorldBorder().isWithinBounds(pos)) return false;
        BlockState state = level.getBlockState(pos);
        return state.is(HOLLOW_PORTAL.get()) && HollowFrame.find(level, pos, along(state), true) != null;
    }

    // 按地形估计洞底高度，只检查四个候选区块。先复用原门，再寻找完整的四乘五空位。
    private static BlockPos findExit(ServerLevel level, HollowFrame from) {
        ForestTerrain terrain = new ForestTerrain(level.getSeed());
        int checked = 0;
        for (BlockPos offset : BlockPos.withinManhattan(BlockPos.ZERO, 6, 0, 6)) {
            int cx = (from.origin().getX() >> 4) + offset.getX();
            int cz = (from.origin().getZ() >> 4) + offset.getZ();
            int x = (cx << 4) + 8, z = (cz << 4) + 8;
            if (terrain.cavernWidth(x, z) < 0.85 || terrain.floorHeight(x, z, 1) < ForestTerrain.WATER_LINE) continue;
            if (!level.getWorldBorder().isWithinBounds(new BlockPos(x, 0, z))) continue;
            if (++checked > 4) break;
            HollowFrame candidate = null;
            for (BlockPos column : BlockPos.withinManhattan(new BlockPos(x, 0, z), 5, 0, 5)) {
                int bx = column.getX(), bz = column.getZ();
                double width = terrain.cavernWidth(bx, bz);
                if (width < 0.8) continue;
                int base = (int) Math.round(terrain.floorHeight(bx, bz, width));
                BlockPos origin = column.atY(base + 2);
                if (active(level, origin)) return origin;
                if (candidate != null) continue;
                HollowFrame frame = new HollowFrame(origin, from.along(), 2, 3);
                if (frame.canBuild(level)) candidate = frame;
            }
            if (candidate != null) {
                candidate.build(level);
                return candidate.origin();
            }
        }
        return null;
    }

    private static BlockPos landing(ServerLevel level, BlockPos origin) {
        for (BlockPos feet : BlockPos.withinManhattan(origin, 4, 4, 4)) {
            if (!level.isInWorldBounds(feet.above()) || !level.getWorldBorder().isWithinBounds(feet)
                    || !level.isEmptyBlock(feet) || !level.isEmptyBlock(feet.above())) continue;
            BlockPos below = feet.below();
            BlockState ground = level.getBlockState(below);
            if (ground.isFaceSturdy(level, below, Direction.UP) && ground.getFluidState().isEmpty()
                    && !ground.is(Blocks.MAGMA_BLOCK) && !ground.is(Blocks.CACTUS)
                    && !ground.is(Blocks.CAMPFIRE) && !ground.is(Blocks.SOUL_CAMPFIRE)) return feet.immutable();
        }
        return null;
    }
}
