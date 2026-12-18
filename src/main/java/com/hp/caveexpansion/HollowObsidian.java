package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

final class HollowObsidian extends Block {
    private static final MapCodec<HollowObsidian> CODEC = simpleCodec(HollowObsidian::new);
    static final BooleanProperty GENERATED = BooleanProperty.create("generated");

    @Override
    public boolean isEnabled(FeatureFlagSet flags) {
        return HollowDepths.enabled() && super.isEnabled(flags);
    }

    static final class FrameItem extends BlockItem {
        FrameItem(Block block, Properties properties) {
            super(block, properties);
        }

        @Override
        public boolean isEnabled(FeatureFlagSet flags) {
            return getBlock().isEnabled(flags);
        }
    }

    HollowObsidian(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(GENERATED, false));
    }

    @Override protected MapCodec<HollowObsidian> codec() { return CODEC; }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(GENERATED);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                              Player player, InteractionHand hand, BlockHitResult hit) {
        if (HollowDepths.enabled() && stack.is(Items.FLINT_AND_STEEL) && HollowDepths.supportsForest(level)) {
            BlockPos inside = pos.relative(hit.getDirection());
            for (Direction along : new Direction[]{Direction.EAST, Direction.SOUTH}) {
                HollowFrame frame = HollowFrame.find(level, inside, along, false);
                if (frame == null) continue;
                if (!frame.canLight(level, player, hit.getDirection(), stack)) return ItemInteractionResult.FAIL;
                if (player instanceof ServerPlayer) {
                    frame.light(level);
                    level.playSound(null, inside, SoundEvents.FLINTANDSTEEL_USE, SoundSource.BLOCKS, 1, 1);
                    level.gameEvent(player, GameEvent.BLOCK_PLACE, inside);
                    stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                }
                return ItemInteractionResult.sidedSuccess(level.isClientSide);
            }
        }
        return super.useItemOn(stack, state, level, pos, player, hand, hit);
    }
}
