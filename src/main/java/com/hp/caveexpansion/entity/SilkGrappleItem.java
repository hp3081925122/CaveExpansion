package com.hp.caveexpansion.entity;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class SilkGrappleItem extends Item {
    SilkGrappleItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        SilkHook active = SilkHook.active(player);
        if (active != null) {
            if (level.isClientSide) {
                active.cancelClient();
            } else {
                active.manualRetract(player);
            }
            player.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.7F, 1.3F);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        if (player.isPassenger() || player.isSpectator() || player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }
        if (!level.isClientSide) {
            if (!level.addFreshEntity(new SilkHook(player, hand))) return InteractionResultHolder.fail(stack);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        player.playSound(SoundEvents.FISHING_BOBBER_THROW, 0.8F, 1.25F);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("item.caveexpansion.silk_grapple.cast", SilkHook.RANGE).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("item.caveexpansion.silk_grapple.arrive", SilkHook.SLOW_FALL_TICKS / 20)
                .withStyle(ChatFormatting.GREEN));
    }
}
