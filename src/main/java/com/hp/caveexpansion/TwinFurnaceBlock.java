package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.AbstractFurnaceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

final class TwinFurnaceBlock extends AbstractFurnaceBlock {
    private static final MapCodec<TwinFurnaceBlock> CODEC = simpleCodec(TwinFurnaceBlock::new);

    TwinFurnaceBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<TwinFurnaceBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new TwinFurnaceEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level instanceof ServerLevel server
                ? createTickerHelper(type, StarvineSilver.FURNACE_ENTITY.get(),
                        (innerLevel, pos, blockState, furnace) -> TwinFurnaceEntity.tick(server, pos, blockState, furnace))
                : null;
    }

    @Override
    protected void openContainer(Level level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof TwinFurnaceEntity furnace) {
            player.openMenu(furnace);
            player.awardStat(Stats.INTERACT_WITH_FURNACE);
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (!state.getValue(LIT)) return;
        Direction face = state.getValue(FACING);
        double vent = random.nextBoolean() ? 0.21875 : -0.21875;
        double x = pos.getX() + 0.5 + face.getStepX() * 0.53 + face.getStepZ() * vent;
        double z = pos.getZ() + 0.5 + face.getStepZ() * 0.53 - face.getStepX() * vent;
        double y = pos.getY() + 0.27;
        level.addParticle(ParticleTypes.SMALL_FLAME, x, y, z, 0, 0.01, 0);
        if (random.nextInt(3) == 0) level.addParticle(ParticleTypes.SMOKE, x, y + 0.1, z, 0, 0.02, 0);
        if (random.nextInt(10) == 0) {
            level.playLocalSound(x, y, z, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.8F, 1.1F, false);
        }
    }
}
