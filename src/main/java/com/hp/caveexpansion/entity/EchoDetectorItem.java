package com.hp.caveexpansion.entity;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

public final class EchoDetectorItem extends Item {
    static final int RANGE = 64;
    static final int DURATION = 200;
    private static final int COOLDOWN = 300;

    EchoDetectorItem(Properties properties) {
        super(properties.durability(128));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (player instanceof ServerPlayer server) {
            PacketDistributor.sendToPlayer(server, EchoPulse.INSTANCE);
            level.playSound(null, player.blockPosition(), SoundEvents.SCULK_CLICKING, player.getSoundSource(), 0.65F, 1.3F);
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_RESONATE, player.getSoundSource(), 0.8F, 0.8F);
            player.getCooldowns().addCooldown(this, COOLDOWN);
            player.awardStat(Stats.ITEM_USED.get(this));
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.caveexpansion.echo_detector.range", RANGE, DURATION / 20).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("item.caveexpansion.echo_detector.delay", COOLDOWN / 20).withStyle(ChatFormatting.GRAY));
    }
}
