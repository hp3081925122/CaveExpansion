package com.hp.caveexpansion;

import com.hp.caveexpansion.client.AmberEffects;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RedstoneLampBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

final class AmberCore extends BaseEntityBlock {
    private static final MapCodec<AmberCore> CODEC = simpleCodec(AmberCore::new);
    static final BooleanProperty LIT = RedstoneLampBlock.LIT;

    AmberCore(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(LIT, false));
    }

    @Override protected MapCodec<AmberCore> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Lift(pos, state); }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(LIT, context.getLevel().hasNeighborSignal(context.getClickedPos()));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block neighbor, @Nullable Orientation orientation, boolean moving) {
        if (!level.isClientSide() && state.getValue(LIT) != level.hasNeighborSignal(pos)) {
            level.setBlock(pos, state.cycle(LIT), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return state.getValue(LIT) ? createTickerHelper(type, AetherAmber.LIFT.get(), Lift::tick) : null;
    }

    static final class Lift extends BlockEntity {
        private final AABB column;

        Lift(BlockPos pos, BlockState state) {
            super(AetherAmber.LIFT.get(), pos, state);
            column = new AABB(pos.above()).inflate(1, 0, 1).expandTowards(0, 31, 0);
        }

        private static boolean clear(Level level, BlockPos core, BlockPos feet) {
            var check = new BlockPos.MutableBlockPos();
            for (int y = core.getY() + 1; y <= feet.getY(); y++) {
                check.set(feet.getX(), y, feet.getZ());
                if (!level.getBlockState(check).getCollisionShape(level, check).isEmpty()) return false;
            }
            return true;
        }

        static void tick(Level level, BlockPos pos, BlockState state, Lift lift) {
            var random = level.getRandom();
            if (level.isClientSide() && random.nextInt(4) == 0) {
                var spot = pos.offset(random.nextInt(3) - 1, 1 + random.nextInt(32), random.nextInt(3) - 1);
                if (level.isLoaded(spot) && clear(level, pos, spot)) {
                    level.addParticle(ParticleTypes.END_ROD, spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 0, 0.08, 0);
                }
            }
            for (var player : level.getEntitiesOfClass(Player.class, lift.column)) {
                if (player.isSpectator() || player.getAbilities().flying || player.isPassenger() || player.isFallFlying()
                        || !lift.column.contains(player.position()) || !clear(level, pos, player.blockPosition())) continue;
                player.resetFallDistance();
                if (level.isClientSide()) {
                    if (player.isLocalPlayer()) AmberEffects.lift(player, pos.getY() + 32.9);
                } else {
                    // 短时悬浮负责同步通道状态，离开后自然到期，保留已有的药水效果。
                    var active = player.getEffect(MobEffects.LEVITATION);
                    if (active == null || active.getDuration() == 1) {
                        player.addEffect(new MobEffectInstance(MobEffects.LEVITATION, 5, 0, true, false, false));
                    }
                }
            }
        }
    }
}
