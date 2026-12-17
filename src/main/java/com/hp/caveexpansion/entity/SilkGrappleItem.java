package com.hp.caveexpansion.entity;

import java.util.List;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;
import com.hp.caveexpansion.Caveexpansion;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.minecraft.world.entity.LivingEntity;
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
    private static final Set<ServerPlayer> SNEAKING = Collections.newSetFromMap(new WeakHashMap<>());
    private static final int LOG_COST = 2;
    private final boolean living;

    SilkGrappleItem(Properties properties, boolean living) {
        super(properties.durability(living ? 640 : 320));
        this.living = living;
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
            SilkHook hook = new SilkHook(player, hand, living);
            if (!level.addFreshEntity(hook)) return InteractionResultHolder.fail(stack);
            player.awardStat(Stats.ITEM_USED.get(this));
            damage(stack, player, hand, 1);
            hook.afterCast();
        }
        player.playSound(SoundEvents.FISHING_BOBBER_THROW, 0.8F, 1.25F);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    private static void damage(ItemStack stack, Player player, InteractionHand hand, int amount) {
        stack.hurtAndBreak(amount, player, LivingEntity.getSlotForHand(hand));
    }

    static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        // 先记录潜行按下沿，再检查缓降，避免按住潜行抵达时误放或连续铺设。
        if (!player.isShiftKeyDown()) {
            SNEAKING.remove(player);
            return;
        }
        if (!SNEAKING.add(player) || !player.isAlive() || player.isSpectator() || player.isPassenger()
                || !player.hasEffect(MobEffects.SLOW_FALLING) || SilkHook.active(player) != null) return;

        var item = ForestMobs.LIVING_GRAPPLE.get();
        InteractionHand hand = player.getMainHandItem().is(item) ? InteractionHand.MAIN_HAND : InteractionHand.OFF_HAND;
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(item) || (!player.hasInfiniteMaterials() && stack.getMaxDamage() - stack.getDamageValue() < LOG_COST)) return;

        Level level = player.level();
        var pos = player.blockPosition().below();
        if (!level.isInWorldBounds(pos) || !level.getWorldBorder().isWithinBounds(pos)
                || !level.isLoaded(pos) || !level.isEmptyBlock(pos) || !level.mayInteract(player, pos)) return;

        // 临时栈走原版放置、碰撞及领地事件。预留一枚，避免触发手持物耗尽事件。
        ItemStack log = new ItemStack(Caveexpansion.LOG.get(), 2);
        if (!player.mayUseItemAt(pos, Direction.UP, log)) return;
        var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        if (log.useOn(new UseOnContext(level, player, hand, log, hit)).consumesAction()
                && level.getBlockState(pos).is(Caveexpansion.LOG.get())) {
            damage(stack, player, hand, LOG_COST);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("item.caveexpansion.silk_grapple.cast", SilkHook.range(living))
                .withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("item.caveexpansion.silk_grapple.arrive",
                SilkHook.slowFallTicks(living) / 20)
                .withStyle(ChatFormatting.GREEN));
        if (living) {
            lines.add(Component.translatable("item.caveexpansion.living_grapple.log", LOG_COST).withStyle(ChatFormatting.GOLD));
        }
    }
}
