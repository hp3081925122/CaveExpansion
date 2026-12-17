package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;

public final class SilkGrappleItem extends Item {
    SilkGrappleItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        SilkHook active = SilkHook.active(player);
        if (active != null) {
            if (level.isClientSide()) {
                active.cancelClient();
            } else {
                active.manualRetract(player);
            }
            player.playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.7F, 1.3F);
            return InteractionResult.SUCCESS;
        }
        if (player.isPassenger() || player.isSpectator() || player.getCooldowns().isOnCooldown(stack)) {
            return InteractionResult.FAIL;
        }
        if (!level.isClientSide()) {
            if (!level.addFreshEntity(new SilkHook(player, hand))) return InteractionResult.FAIL;
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        player.playSound(SoundEvents.FISHING_BOBBER_THROW, 0.8F, 1.25F);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.caveexpansion.silk_grapple.cast", SilkHook.RANGE).withStyle(ChatFormatting.AQUA));
        lines.accept(Component.translatable("item.caveexpansion.silk_grapple.arrive", SilkHook.SLOW_FALL_TICKS / 20)
                .withStyle(ChatFormatting.GREEN));
    }
}
