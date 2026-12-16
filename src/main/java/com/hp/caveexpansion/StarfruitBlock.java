package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.BoughMonkey;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

public final class StarfruitBlock extends Block {
    private static final VoxelShape OUTLINE = Block.box(4, 0, 4, 12, 16, 12);
    private static final int MAX_CHAIN = 10;
    private static final int ENCHANTED_PERCENT = 10;

    public StarfruitBlock(Properties properties) {
        super(properties);
    }

    public static boolean isFruit(BlockState state) {
        return state.getBlock() instanceof StarfruitBlock;
    }

    // 从点击或授粉的那颗向两端计数，两种果实共用一条长度限制。
    public static BlockPos growthTip(Level level, BlockPos pos) {
        if (!isFruit(level.getBlockState(pos))) return null;
        BlockPos top = pos;
        int length = 1;
        while (length < MAX_CHAIN && isFruit(level.getBlockState(top.above()))) {
            top = top.above();
            length++;
        }
        BlockPos tip = pos.below();
        while (length < MAX_CHAIN && isFruit(level.getBlockState(tip))) {
            tip = tip.below();
            length++;
        }
        if (length >= MAX_CHAIN || level.isOutsideBuildHeight(tip) || !level.isEmptyBlock(tip)
                || !level.getWorldBorder().isWithinBounds(tip)) return null;
        return tip;
    }

    public static boolean grow(Level level, BlockPos tip) {
        if (level.isClientSide || !level.isEmptyBlock(tip) || !isFruit(level.getBlockState(tip.above()))) return false;
        var fruit = level.getRandom().nextInt(100) < ENCHANTED_PERCENT
                ? Caveexpansion.ENCHANTED_FRUIT : Caveexpansion.FRUIT;
        if (!level.setBlock(tip, fruit.get().defaultBlockState(), Block.UPDATE_ALL)) return false;
        level.levelEvent(1505, tip, 8);
        return true;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                               Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(stack.getItem() instanceof MothDust)) return super.useItemOn(stack, state, level, pos, player, hand, hit);
        BlockPos tip = growthTip(level, pos);
        if (tip == null || !level.mayInteract(player, tip) || !player.mayUseItemAt(tip, Direction.DOWN, stack)) {
            return ItemInteractionResult.FAIL;
        }
        if (!level.isClientSide) {
            if (!grow(level, tip)) return ItemInteractionResult.FAIL;
            stack.consume(1, player);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos above = pos.above();
        BlockState support = level.getBlockState(above);
        return isFruit(support) || support.is(Caveexpansion.LEAVES.get())
                || support.isFaceSturdy(level, above, Direction.DOWN);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor,
                                     LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == Direction.UP && !canSurvive(state, level, pos)
                ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return OUTLINE;
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> lines, TooltipFlag flag) {
        if (this == Caveexpansion.ENCHANTED_FRUIT.get()) {
            lines.add(Component.translatable("block.caveexpansion.enchanted_starfruit.source").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("block.caveexpansion.enchanted_starfruit.chance", ENCHANTED_PERCENT).withStyle(ChatFormatting.GOLD));
            lines.add(Component.translatable("block.caveexpansion.enchanted_starfruit.gift").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("block.caveexpansion.enchanted_starfruit.gift_chance",
                    BoughMonkey.ENCHANTED_GIFT_PERCENT).withStyle(ChatFormatting.GOLD));
        }
    }

    public static final class MothDust extends Item {
        public MothDust(Item.Properties properties) {
            super(properties);
        }

        @Override
        public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
            lines.add(Component.translatable("item.caveexpansion.moth_dust.source").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("item.caveexpansion.moth_dust.collect").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("item.caveexpansion.moth_dust.use").withStyle(ChatFormatting.AQUA));
        }
    }
}
