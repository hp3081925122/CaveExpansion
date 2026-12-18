package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Portal;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.portal.TeleportTransition;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

import static com.hp.caveexpansion.Caveexpansion.*;

final class HollowPortal extends Block implements Portal {
    private static final MapCodec<HollowPortal> CODEC = simpleCodec(HollowPortal::new);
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

    @Override protected MapCodec<HollowPortal> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? X_PLANE : Z_PLANE;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90 ? state.cycle(AXIS) : state;
    }

    private static Direction along(BlockState state) {
        return state.getValue(AXIS) == Direction.Axis.X ? Direction.EAST : Direction.SOUTH;
    }

    @Override
    protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
                                     Direction side, BlockPos adjacent, BlockState neighbor, RandomSource random) {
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

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity,
                                InsideBlockEffectApplier effects, boolean precise) {
        if (HollowDepths.enabled() && entity instanceof Player && entity.canUsePortal(false) && HollowDepths.supportsForest(level)) {
            entity.setAsInsidePortal(this, pos);
        }
    }

    @Override
    public int getPortalTransitionTime(ServerLevel level, Entity entity) {
        return Math.max(1, level.getGameRules().get(entity instanceof Player player && player.getAbilities().invulnerable
                ? GameRules.PLAYERS_NETHER_PORTAL_CREATIVE_DELAY : GameRules.PLAYERS_NETHER_PORTAL_DEFAULT_DELAY));
    }

    @Override public Transition getLocalTransition() { return Transition.CONFUSION; }

    @Override
    public TeleportTransition getPortalDestination(ServerLevel source, Entity entity, BlockPos pos) {
        BlockState state = source.getBlockState(pos);
        if (!(entity instanceof Player player) || !state.is(this)) return null;
        HollowFrame gate = HollowFrame.find(source, pos, along(state), true);
        if (gate == null) return null;
        boolean entering = source.dimension() == Level.OVERWORLD;
        ServerLevel target = source.getServer().getLevel(entering ? HollowDepths.LEVEL : Level.OVERWORLD);
        if (target == null) return null;
        var data = player.getPersistentData();
        BlockPos home = data.getLong(HOME).map(BlockPos::of).orElse(null);
        BlockPos feet;
        if (entering) {
            feet = gate.origin().equals(home) ? data.getLong(EXIT).map(BlockPos::of).orElse(null) : null;
            if (!active(target, feet)) feet = findExit(target, gate);
        } else {
            feet = active(target, home) ? home : home == null ? null : landing(target, home);
            if (feet == null) feet = landing(target, target.getWorldBorderAdjustedRespawnData(target.getRespawnData()).pos());
        }
        if (feet == null) {
            player.sendOverlayMessage(Component.translatable("message.caveexpansion.hollow_portal.blocked"));
            return null;
        }
        if (entering) {
            data.putLong(HOME, gate.origin().asLong());
            data.putLong(EXIT, feet.asLong());
        }
        player.resetFallDistance();
        return new TeleportTransition(target, feet.getBottomCenter(), Vec3.ZERO, player.getYRot(), player.getXRot(),
                TeleportTransition.PLAY_PORTAL_SOUND.then(TeleportTransition.PLACE_PORTAL_TICKET));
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
