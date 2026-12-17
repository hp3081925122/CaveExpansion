package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

final class BroodSacBlock extends Block {
    private static final VoxelShape SAC = Block.box(2, 0, 2, 14, 15, 14);
    private static final int[][] SITES = {{0, 0}, {1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    BroodSacBlock(Properties properties) {
        super(properties);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SAC;
    }

    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile shot) {
        // 玩家射出的箭与三叉戟也走玩家破坏流程；不让钩索、怪物投射物触发。
        if (shot instanceof AbstractArrow && shot.getOwner() instanceof ServerPlayer player
                && player.level() == level && player.isAlive() && !player.isSpectator() && player.mayBuild()
                && level.getBlockState(hit.getBlockPos()).is(this) && level.mayInteract(player, hit.getBlockPos())) {
            player.gameMode.destroyBlock(hit.getBlockPos());
        }
    }

    @Override
    public boolean onDestroyedByPlayer(BlockState state, Level level, BlockPos pos, Player player,
                                       ItemStack tool, boolean harvest, FluidState fluid) {
        // 破坏被保护模组取消时不孵化，服务端确认移除后只触发一次。
        boolean removed = super.onDestroyedByPlayer(state, level, pos, player, tool, harvest, fluid);
        if (!removed || !(level instanceof ServerLevel server)) return removed;
        server.playSound(null, pos, SoundEvents.TURTLE_EGG_BREAK, player.getSoundSource(), 0.9F, 0.8F);
        if (server.getDifficulty() == Difficulty.PEACEFUL) return true;
        int spawned = 0;
        for (int[] offset : SITES) {
            var feet = pos.offset(offset[0], 0, offset[1]);
            if (!server.isLoaded(feet) || !server.getWorldBorder().isWithinBounds(feet)) continue;
            var child = ForestMobs.BROODLING.get().create(server, EntitySpawnReason.MOB_SUMMONED);
            if (child == null) break;
            child.hatch(player, Vec3.atBottomCenterOf(feet));
            if (!server.noCollision(child) || server.containsAnyLiquid(child.getBoundingBox())) continue;
            if (server.addFreshEntity(child) && ++spawned == 2) break;
        }
        return true;
    }
}
