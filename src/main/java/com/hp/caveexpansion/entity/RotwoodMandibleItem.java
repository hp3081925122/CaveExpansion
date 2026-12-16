package com.hp.caveexpansion.entity;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.SimpleTier;

public final class RotwoodMandibleItem extends SwordItem {
    private static final Tier TIER = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL,
            680, 7, 3, 14, () -> Ingredient.of(ForestMobs.ROTWOOD_PLATE.get()));
    public static final int WINDUP = 12;
    private static final int COOLDOWN = 160;

    RotwoodMandibleItem(Properties props) {
        super(TIER, props.attributes(SwordItem.createAttributes(TIER, 4, -2.7F)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.getCooldowns().isOnCooldown(this)
                || !player.isShiftKeyDown() && player.getOffhandItem().canPerformAction(ItemAbilities.SHIELD_BLOCK)) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.CUSTOM;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!level.isClientSide && getUseDuration(stack, user) - remaining == WINDUP) {
            level.playSound(null, user.blockPosition(), SoundEvents.AXE_STRIP, SoundSource.PLAYERS, 0.85F, 0.7F);
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(user instanceof Player player) || !player.isAlive() || player.isSpectator()
                || player.getMainHandItem() != stack || player.getCooldowns().isOnCooldown(this)
                || getUseDuration(stack, user) - remaining < WINDUP || !player.onGround()) return;
        int roots = RotwoodPulse.countRoots(player, Vec3.directionFromRotation(0, player.getYRot()));
        if (roots == 0) return;
        if (level.isClientSide) {
            player.swing(InteractionHand.MAIN_HAND);
            return;
        }
        float power = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.2);
        if (!RotwoodPulse.cast(player, roots, power)) return;
        player.getCooldowns().addCooldown(this, COOLDOWN);
        player.swing(InteractionHand.MAIN_HAND, true);
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.hurtAndBreak(2, player, EquipmentSlot.MAINHAND);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("item.caveexpansion.rotwood_mandible.roots", COOLDOWN / 20).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("item.caveexpansion.rotwood_mandible.use").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.caveexpansion.rotwood_mandible.hit").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.caveexpansion.rotwood_mandible.shield").withStyle(ChatFormatting.GRAY));
    }
}
