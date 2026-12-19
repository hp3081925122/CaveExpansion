package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class TideClam extends OssuarySea.SeaFan {
    static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    private static final VoxelShape FULL = Block.box(1, 0, 1, 15, 11, 15);
    private static final VoxelShape EMPTY = Block.box(1, 0, 1, 15, 6, 15);

    TideClam(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(OPEN, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(OPEN);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(OPEN) ? FULL : EMPTY;
    }

    @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (!level.isClientSide) {
            if (!state.getValue(OPEN)) {
                player.displayClientMessage(Component.translatable("message.caveexpansion.tide_clam.growing"), true);
            } else if (!OssuarySea.highTide(level) || !level.getBiome(pos).is(Caveexpansion.OSSUARY_SEA)) {
                player.displayClientMessage(Component.translatable("message.caveexpansion.tide_clam.wait"), true);
            } else if (level.setBlock(pos, state.setValue(OPEN, false), Block.UPDATE_ALL)) {
                popResource(level, pos.above(), new ItemStack(OssuarySea.PEARL.get()));
                level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.BLOCKS, 1, 1.2F);
                // 只给采过珠的蚌排一次更新，下一轮潮来之前重新张开。
                level.scheduleTick(pos, this, OssuarySea.PERIOD - Math.floorMod(level.getDayTime(), OssuarySea.PERIOD) - 1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (!state.getValue(OPEN)) level.setBlock(pos, state.setValue(OPEN, true), Block.UPDATE_ALL);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (state.getValue(OPEN) && OssuarySea.highTide(level) && level.getBiome(pos).is(Caveexpansion.OSSUARY_SEA)) {
            level.addParticle(ParticleTypes.GLOW, pos.getX() + 0.5, pos.getY() + 0.55, pos.getZ() + 0.5, 0, 0.06, 0);
        }
    }
}
