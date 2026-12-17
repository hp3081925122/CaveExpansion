package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.AetherAmber;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

public final class RotwoodMandibleItem extends Item {
    public static final int WINDUP = 12;
    private static final int COOLDOWN = 160, THROW_COOLDOWN = 80;
    private static final int ROOT_COUNT = 7;

    private final boolean aether;

    RotwoodMandibleItem(Properties props) {
        this(false, configure(props, 680, 14, 7.0F, ForestMobs.ROTWOOD_PLATE.getKey()));
    }

    public static RotwoodMandibleItem aether(Properties props) {
        return new RotwoodMandibleItem(true,
                configure(props.fireResistant(), 2031, 15, 9.0F, AetherAmber.INGOT.getKey()));
    }

    private RotwoodMandibleItem(boolean aether, Properties props) {
        super(props);
        this.aether = aether;
    }

    private static Properties configure(Properties props, int durability, int enchantability,
                                        float attackDamage, ResourceKey<Item> repairKey) {
        return props.durability(durability)
                .enchantable(enchantability)
                .delayedComponent(DataComponents.REPAIRABLE,
                        context -> new Repairable(HolderSet.direct(context.getOrThrow(repairKey))))
                .delayedComponent(DataComponents.TOOL, context -> new Tool(
                        List.of(
                                Tool.Rule.minesAndDrops(HolderSet.direct(Blocks.COBWEB.builtInRegistryHolder()), 15.0F),
                                Tool.Rule.overrideSpeed(context.getOrThrow(BlockTags.SWORD_INSTANTLY_MINES), Float.MAX_VALUE),
                                Tool.Rule.overrideSpeed(context.getOrThrow(BlockTags.SWORD_EFFICIENT), 1.5F)
                        ),
                        1.0F,
                        2,
                        false
                ))
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE,
                                new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, attackDamage, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED,
                                new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.7F, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .build())
                .component(DataComponents.WEAPON, new Weapon(1));
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND || player.getCooldowns().isOnCooldown(stack)
                || !player.isShiftKeyDown() && player.getOffhandItem().has(DataComponents.BLOCKS_ATTACKS)) {
            return InteractionResult.PASS;
        }
        player.startUsingItem(hand);
        return InteractionResult.CONSUME;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) {
        return 72000;
    }

    @Override
    public ItemUseAnimation getUseAnimation(ItemStack stack) {
        return ItemUseAnimation.NONE;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!level.isClientSide() && getUseDuration(stack, user) - remaining == WINDUP) {
            if (aether) {
                level.playSound(null, user.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0F, 1.45F);
            } else {
                level.playSound(null, user.blockPosition(), SoundEvents.AXE_STRIP, SoundSource.PLAYERS, 0.85F, 0.7F);
            }
        }
    }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (!(user instanceof Player player) || !player.isAlive() || player.isSpectator()
                || player.getMainHandItem() != stack || player.getCooldowns().isOnCooldown(stack)
                || getUseDuration(stack, user) - remaining < WINDUP) return false;
        if (level.isClientSide()) {
            player.swing(InteractionHand.MAIN_HAND);
            return true;
        }
        if (aether) {
            if (!level.addFreshEntity(new AetherAxe(player, stack))) return false;
            level.playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0F, 0.74F);
            player.getCooldowns().addCooldown(stack, THROW_COOLDOWN);
        } else {
            float power = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.2);
            if (!RotwoodPulse.cast(player, ROOT_COUNT, power)) return false;
            player.getCooldowns().addCooldown(stack, COOLDOWN);
        }
        player.swing(InteractionHand.MAIN_HAND, true);
        player.awardStat(Stats.ITEM_USED.get(this));
        stack.hurtAndBreak(2, player, EquipmentSlot.MAINHAND);
        return true;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable(getDescriptionId() + ".use").withStyle(ChatFormatting.GRAY));
        if (aether) {
            lines.accept(Component.translatable(getDescriptionId() + ".hit", AetherAxe.SLOW_TICKS / 20,
                    THROW_COOLDOWN / 20).withStyle(ChatFormatting.GOLD));
        }
    }
}
