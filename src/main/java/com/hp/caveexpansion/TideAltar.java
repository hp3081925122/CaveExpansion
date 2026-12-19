package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.SeaChampion;
import com.hp.caveexpansion.entity.TideBattles;
import com.hp.caveexpansion.entity.TideEncounter;
import com.hp.caveexpansion.entity.TideLife;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.event.EventHooks;

final class TideAltar extends Block {
    final TideEncounter challenge;
    private final VoxelShape shape;

    TideAltar(Properties properties, TideEncounter challenge) {
        super(properties);
        this.challenge = challenge;
        this.shape = switch (challenge) {
            case CAPTAIN -> SeaRelicShapes.CORSAIR_HELM;
            case WARDEN -> SeaRelicShapes.BELL_PLINTH;
            case CROWN -> SeaRelicShapes.REEF_THRONE;
            case NAVIGATOR -> SeaRelicShapes.STAR_ALTAR;
            case LEVIATHAN -> SeaRelicShapes.BONE_ALTAR;
        };
    }

    @Override protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return shape;
    }

    private Item offering() {
        return switch (challenge) {
            case CAPTAIN -> SeaHarvest.PENNANT.get();
            case WARDEN -> SeaHarvest.HEART.get();
            case CROWN -> SeaHarvest.SPINE.get();
            case NAVIGATOR -> SeaHarvest.TEAR.get();
            case LEVIATHAN -> SeaHarvest.KEY.get();
        };
    }

    private int cost() {
        return switch (challenge) {
            case CAPTAIN, WARDEN -> 2;
            case CROWN -> 5;
            default -> 1;
        };
    }

    private void explain(Player player) {
        player.displayClientMessage(Component.translatable("message.caveexpansion.ritual.offer",
                new ItemStack(offering()).getHoverName(), cost(), Component.translatable("entity.caveexpansion." + challenge.id)), true);
    }

    @Override protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) explain(player);
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                                         Player player, InteractionHand hand, BlockHitResult hit) {
        if (!stack.is(offering())) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        if (!level.mayInteract(player, pos)) return ItemInteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            if (stack.getCount() < cost() && !player.isCreative()) {
                explain(player);
            } else {
                String issue = call(server, pos, player);
                if (issue == null) {
                    stack.consume(cost(), player);
                    level.playSound(null, pos, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1, 0.82F);
                } else player.displayClientMessage(Component.translatable("message.caveexpansion.ritual." + issue), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private String call(ServerLevel level, BlockPos pos, Player player) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !challenge.enabled()) return "disabled";
        if (!level.isAreaLoaded(pos, 4) || !level.isPositionEntityTicking(pos)) return "blocked";
        if (TideBattles.get(level).occupied(pos) || !level.getEntitiesOfClass(SeaChampion.class,
                new AABB(pos).inflate(22, 12, 22), SeaChampion::isAlive).isEmpty()) return "busy";
        var entity = TideLife.champion(challenge).create(level);
        if (entity == null) return "blocked";
        var feet = pos.above();
        entity.moveTo(feet, player.getYRot() + 180, 0);
        if (!level.noCollision(entity)) return "blocked";
        entity.bind(pos);
        EventHooks.finalizeMobSpawn(entity, level, level.getCurrentDifficultyAt(feet), MobSpawnType.TRIGGERED, null);
        return level.addFreshEntity(entity) ? null : "blocked";
    }
}
