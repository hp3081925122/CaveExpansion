package com.hp.caveexpansion;

import com.hp.caveexpansion.client.AmberEffects;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

final class AmberOre extends Block {
    private static final Direction[] SIDES = Direction.values();

    AmberOre(Properties properties) {
        super(properties);
    }

    @Override
    public void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 5);
    }

    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moving) {
        if (!level.isClientSide) level.scheduleTick(pos, this, 5);
    }

    @Override
    public void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        for (var side : SIDES) {
            var near = pos.relative(side);
            if (!level.isLoaded(near) || !level.isEmptyBlock(near)) continue;
            for (var drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) {
                var motion = drop.getDeltaMovement();
                drop.setDeltaMovement(motion.x, Math.max(0.24, motion.y), motion.z);
                drop.hasImpulse = true;
            }
            level.scheduleTick(pos, this, 5);
            break;
        }
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        // 地表提示从岩层下方最近的空隙升起，封在岩石里的矿脉不需要常驻方块实体。
        for (int i = 1; i <= 10; i++) {
            var p = pos.below(i);
            if (!level.isEmptyBlock(p)) continue;
            Vec3 spot = Vec3.atCenterOf(p).add(random.nextDouble() - 0.5, -0.4, random.nextDouble() - 0.5);
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AmberEffects.spark(level, spot));
            for (int n = 0; n < 8; n++) {
                var fruit = p.offset(random.nextInt(9) - 4, -random.nextInt(7), random.nextInt(9) - 4);
                if (level.isLoaded(fruit) && StarfruitBlock.isFruit(level.getBlockState(fruit))) {
                    Vec3 fruitSpot = Vec3.atCenterOf(fruit);
                    DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> AmberEffects.spark(level, fruitSpot));
                    break;
                }
            }
            break;
        }
    }

    static void appendSourceTooltip(List<Component> lines) {
        lines.add(Component.translatable("item.caveexpansion.aether_amber.source").withStyle(ChatFormatting.GRAY));
    }

    @Override
    public void appendHoverText(ItemStack stack, BlockGetter context, List<Component> lines, TooltipFlag flag) {
        appendSourceTooltip(lines);
    }

    static final class Raw extends Item {
        Raw(Item.Properties properties) { super(properties.fireResistant()); }

        @Override
        public boolean onEntityItemUpdate(ItemStack stack, ItemEntity entity) {
            var movement = entity.getDeltaMovement();
            entity.setDeltaMovement(movement.x, Math.min(0.115, movement.y + 0.055), movement.z);
            return false;
        }

        @Override
        public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
            appendSourceTooltip(lines);
        }
    }

    static final class Shard extends Item {
        Shard(Item.Properties properties) { super(properties.fireResistant()); }

        @Override
        public void appendHoverText(ItemStack stack, Level context, List<Component> lines, TooltipFlag flag) {
            appendSourceTooltip(lines);
        }
    }
}
