package com.hp.caveexpansion;

import com.hp.caveexpansion.client.AmberEffects;
import java.util.function.Consumer;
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
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

final class AmberOre extends Block {
    private static final Direction[] SIDES = Direction.values();

    AmberOre(Properties properties) {
        super(properties);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState old, boolean moving) {
        if (!level.isClientSide()) level.scheduleTick(pos, this, 5);
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, @Nullable Orientation orientation, boolean moving) {
        if (!level.isClientSide()) level.scheduleTick(pos, this, 5);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        for (var side : SIDES) {
            var near = pos.relative(side);
            if (!level.isLoaded(near) || !level.isEmptyBlock(near)) continue;
            for (var drop : level.getEntitiesOfClass(ItemEntity.class, new AABB(pos).inflate(3))) {
                var motion = drop.getDeltaMovement();
                drop.setDeltaMovement(motion.x, Math.max(0.24, motion.y), motion.z);
                drop.needsSync = true;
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
            AmberEffects.spark(level, Vec3.atCenterOf(p).add(random.nextDouble() - 0.5, -0.4, random.nextDouble() - 0.5));
            for (int n = 0; n < 8; n++) {
                var fruit = p.offset(random.nextInt(9) - 4, -random.nextInt(7), random.nextInt(9) - 4);
                if (level.isLoaded(fruit) && StarfruitBlock.isFruit(level.getBlockState(fruit))) {
                    AmberEffects.spark(level, Vec3.atCenterOf(fruit));
                    break;
                }
            }
            break;
        }
    }

    static void appendSourceTooltip(Consumer<Component> lines) {
        lines.accept(Component.translatable("item.caveexpansion.aether_amber.source").withStyle(ChatFormatting.GRAY));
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
        @SuppressWarnings("deprecation")
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                    Consumer<Component> lines, TooltipFlag flag) {
            appendSourceTooltip(lines);
        }
    }

    static final class Shard extends Item {
        Shard(Item.Properties properties) { super(properties.fireResistant()); }

        @Override
        @SuppressWarnings("deprecation")
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                    Consumer<Component> lines, TooltipFlag flag) {
            appendSourceTooltip(lines);
        }
    }
}
