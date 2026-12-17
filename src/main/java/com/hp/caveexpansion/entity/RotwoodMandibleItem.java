package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.AetherAmber;
import com.hp.caveexpansion.client.RotwoodMandibleClient;
import java.util.List;
import java.util.function.Consumer;
import javax.annotation.Nullable;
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
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.common.ToolActions;

public final class RotwoodMandibleItem extends SwordItem {
    private static final Tier TIER = new ForgeTier(3, 680, 7, 3, 14,
            BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(ForestMobs.ROTWOOD_PLATE.get()));
    private static final Tier AETHER = new ForgeTier(4, 2031, 9, 5, 15,
            BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(AetherAmber.INGOT.get()));
    public static final int WINDUP = 12;
    private static final int COOLDOWN = 160, THROW_COOLDOWN = 80;
    private static final int ROOT_COUNT = 7;

    RotwoodMandibleItem(Properties props) {
        this(TIER, props);
    }

    public static RotwoodMandibleItem aether(Properties props) {
        return new RotwoodMandibleItem(AETHER, props.fireResistant());
    }

    private RotwoodMandibleItem(Tier tier, Properties props) {
        super(tier, 4, -2.7F, props);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new RotwoodMandibleClient());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.getCooldowns().isOnCooldown(this)
                || !player.isShiftKeyDown() && player.getOffhandItem().canPerformAction(ToolActions.SHIELD_BLOCK)) {
            return InteractionResultHolder.pass(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return 72000;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.CUSTOM;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!level.isClientSide && getUseDuration(stack) - remaining == WINDUP) {
            if (getTier() == AETHER) {
                level.playSound(null, user.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.45F);
            } else {
                level.playSound(null, user.blockPosition(), SoundEvents.AXE_STRIP, SoundSource.PLAYERS, 0.85F, 0.7F);
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(user instanceof Player player) || !player.isAlive() || player.isSpectator()
                || player.getMainHandItem() != stack || player.getCooldowns().isOnCooldown(this)
                || getUseDuration(stack) - remaining < WINDUP) return;
        if (level.isClientSide) {
            player.swing(InteractionHand.MAIN_HAND);
            return;
        }
        if (getTier() == AETHER) {
            if (!level.addFreshEntity(new AetherAxe(player, stack))) return;
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.74F);
            player.getCooldowns().addCooldown(this, THROW_COOLDOWN);
        } else {
            float power = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.2);
            if (!RotwoodPulse.cast(player, ROOT_COUNT, power)) return;
            player.getCooldowns().addCooldown(this, COOLDOWN);
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.hurtAndBreak(2, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.GRAY));
        if (getTier() == AETHER) {
            lines.add(Component.translatable(getDescriptionId() + ".hit", AetherAxe.SLOW_TICKS / 20,
                    THROW_COOLDOWN / 20).withStyle(ChatFormatting.GOLD));
        }
    }
}
