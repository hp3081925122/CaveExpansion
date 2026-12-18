package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import static com.hp.caveexpansion.Caveexpansion.*;

// 原点是门内最下层西端或北端。与下界门相同，四角不参与判定。
record HollowFrame(BlockPos origin, Direction along, int width, int height) {
    private static final int MAX = 21;

    static HollowFrame find(LevelAccessor level, BlockPos inside, Direction along, boolean lit) {
        Direction.Axis axis = along.getAxis();
        if (!interior(level.getBlockState(inside), axis, lit)) return null;
        BlockPos start = inside;
        for (int i = 1; i < MAX && interior(level.getBlockState(start.below()), axis, lit); i++) {
            start = start.below();
        }
        Direction back = along.getOpposite();
        for (int i = 1; i < MAX && interior(level.getBlockState(start.relative(back)), axis, lit); i++) {
            start = start.relative(back);
        }
        int width = 0;
        while (width < MAX && interior(level.getBlockState(start.relative(along, width)), axis, lit)) {
            if (!frame(level, start.relative(along, width).below())) return null;
            width++;
        }
        if (width < 2) return null;
        for (int y = 0; y <= MAX; y++) {
            BlockPos row = start.above(y);
            boolean top = frame(level, row);
            if (!top && (!frame(level, row.relative(back)) || !frame(level, row.relative(along, width)))) return null;
            for (int x = 0; x < width; x++) {
                BlockPos pos = row.relative(along, x);
                if (top ? !frame(level, pos) : !interior(level.getBlockState(pos), axis, lit)) return null;
            }
            if (top) return y < 3 ? null : new HollowFrame(start.immutable(), along, width, y);
        }
        return null;
    }

    private static boolean frame(LevelAccessor level, BlockPos pos) {
        return level.getBlockState(pos).is(HOLLOW_OBSIDIAN.get());
    }

    private static boolean interior(BlockState state, Direction.Axis axis, boolean lit) {
        if (!lit) return state.isAir() || state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE);
        return state.is(HOLLOW_PORTAL.get()) && state.getValue(HollowPortal.AXIS) == axis;
    }

    boolean canLight(Level level, Player player, Direction face, ItemStack stack) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                BlockPos pos = origin.relative(along, x).above(y);
                if (!level.mayInteract(player, pos) || !player.mayUseItemAt(pos, face, stack)) return false;
            }
        }
        return true;
    }

    boolean canBuild(Level level) {
        for (int x = -1; x <= width; x++) {
            BlockPos base = origin.relative(along, x).below();
            if (!level.getWorldBorder().isWithinBounds(base) || !FloorFeature.soil(level.getBlockState(base.below()))) return false;
            for (int y = 0; y <= height + 1; y++) {
                if (!level.isEmptyBlock(base.above(y))) return false;
            }
        }
        // 至少留一侧供玩家走出传送门，落脚点比门槛低一格。
        for (Direction side : new Direction[]{along.getClockWise(), along.getCounterClockWise()}) {
            BlockPos step = origin.relative(side).below();
            if (level.getWorldBorder().isWithinBounds(step) && FloorFeature.soil(level.getBlockState(step.below()))
                    && level.isEmptyBlock(step) && level.isEmptyBlock(step.above()) && level.isEmptyBlock(step.above(2))) return true;
        }
        return false;
    }

    void build(Level level) {
        BlockState rim = HOLLOW_OBSIDIAN.get().defaultBlockState().setValue(HollowObsidian.GENERATED, true);
        for (int x = -1; x <= width; x++) {
            BlockPos column = origin.relative(along, x);
            for (int y = -1; y <= height; y++) {
                if (x == -1 || x == width || y == -1 || y == height) {
                    level.setBlockAndUpdate(column.above(y), rim);
                }
            }
        }
        light(level);
    }

    void light(Level level) {
        BlockState portal = HOLLOW_PORTAL.get().defaultBlockState().setValue(HollowPortal.AXIS, along.getAxis());
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                level.setBlock(origin.relative(along, x).above(y), portal, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
    }
}
