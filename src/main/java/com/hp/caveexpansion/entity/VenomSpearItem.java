package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.StarvineSilver;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.SimpleTier;

public final class VenomSpearItem extends TieredItem {
    private static final Tier TIER = new SimpleTier(BlockTags.INCORRECT_FOR_DIAMOND_TOOL,
            1080, 8.5F, 3, 16, () -> Ingredient.of(StarvineSilver.INGOT.get()));
    public static final int RAISE = 10, DISMOUNT_END = RAISE + 60, PUSH_END = RAISE + 130, END = RAISE + 200;
    private static final double MIN_SPEED = 4.6, PUSH_SPEED = 5.1, DISMOUNT_SPEED = 10;
    private static final double MARGIN = 0.125;
    private static final int CONTACT_COOLDOWN = 10;

    // 只在服务端使用，记录本轮冲锋的实际位移和每个目标的命中间隔。
    private final Map<ServerPlayer, Charge> charges = new WeakHashMap<>();

    private static final class Charge {
        Vec3 previous;
        final Map<Integer, Integer> lastHit = new HashMap<>();

        Charge(ServerPlayer player) {
            previous = player.position();
        }
    }

    VenomSpearItem(Properties props) {
        super(TIER, props.attributes(SwordItem.createAttributes(TIER, 0, 1 / 1.05F - 4)));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer server) {
            charges.put(server, new Charge(server));
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, player.getSoundSource(), 0.6F, 1.5F);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.CUSTOM; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (user instanceof ServerPlayer player) charges.remove(player);
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(user instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                || player.getMainHandItem() != stack) return;
        int elapsed = getUseDuration(stack, user) - remaining;
        if (elapsed > END) {
            charges.remove(player);
            return;
        }
        Charge charge = charges.computeIfAbsent(player, Charge::new);
        Vec3 displacement = player.position().subtract(charge.previous);
        charge.previous = player.position();
        if (elapsed < RAISE || displacement.lengthSqr() > 16) return;

        // 用前向分量排除后退和横移，静止时不沿用上一次网络移动包的速度。
        Vec3 look = player.getLookAngle();
        double speed = 20 * Math.min(displacement.dot(look), player.getKnownMovement().dot(look));
        if (speed < MIN_SPEED) return;
        float damage = (float)player.getAttributeBaseValue(Attributes.ATTACK_DAMAGE) + Mth.floor(speed * 1.075);
        strike(player, stack, charge, speed, damage, elapsed);
    }

    void jab(ServerPlayer player, ItemStack stack) {
        if (player.isUsingItem() || !player.isAlive() || player.isSpectator()
                || player.getAttackStrengthScale(0.5F) < 1) return;
        player.resetLastActionTime();
        strike(player, stack, null, 0, (float)player.getAttributeValue(Attributes.ATTACK_DAMAGE), 0);
        player.resetAttackStrengthTicker();
        player.level().playSound(null, player.blockPosition(), SoundEvents.PLAYER_ATTACK_SWEEP, player.getSoundSource(), 0.65F, 1.45F);
    }

    // 沿用 Spear Legacy 的最短射程、方块裁剪、贯穿和分段冲锋判定。
    private void strike(ServerPlayer player, ItemStack stack, Charge charge, double speed, float damage, int elapsed) {
        var level = player.serverLevel();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 from = eye.add(look.scale(2));
        Vec3 end = eye.add(look.scale((player.isCreative() ? 6.5 : 4.5) + speed / 20));
        Vec3 to = level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        if (eye.distanceToSqr(to) < 4) return;
        var bounds = AABB.ofSize(from, MARGIN, MARGIN, MARGIN).expandTowards(to.subtract(from)).inflate(1);
        boolean hit = false;
        for (var target : level.getEntitiesOfClass(LivingEntity.class, bounds)) {
            if (stack.isEmpty()) break;
            if (target == player || !target.isAlive() || target.isInvulnerable() || !target.canBeHitByProjectile()
                    || !target.isAttackable() || target.isPassengerOfSameVehicle(player)
                    || target instanceof Player other && !player.canHarmPlayer(other)
                    || !level.getWorldBorder().isWithinBounds(target.position())) continue;
            if (charge != null && elapsed - charge.lastHit.getOrDefault(target.getId(), -CONTACT_COOLDOWN) < CONTACT_COOLDOWN) continue;
            var box = target.getBoundingBox();
            if (!box.contains(from) && box.clip(from, to).isEmpty()) {
                var marginHit = box.inflate(MARGIN).clip(from, to);
                if (marginHit.isEmpty()) continue;
                var surface = level.clip(new ClipContext(marginHit.get(), box.getCenter(),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
                if (box.clip(marginHit.get(), surface).isEmpty()) continue;
            }
            if (!CommonHooks.onPlayerAttackTarget(player, target) || target.skipAttackInteraction(player)) continue;
            var source = player.damageSources().playerAttack(player);
            float power = EnchantmentHelper.modifyDamage(level, stack, target, source, damage);
            if (!target.hurt(source, power)) continue;
            hit = true;
            if (charge != null) {
                charge.lastHit.put(target.getId(), elapsed);
                target.addEffect(new MobEffectInstance(MobEffects.POISON, 80), player);
                if (speed >= DISMOUNT_SPEED && elapsed <= DISMOUNT_END) {
                    if (target.isPassenger()) target.stopRiding();
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 1), player);
                }
            }
            if (charge == null || speed >= PUSH_SPEED && elapsed <= PUSH_END) {
                float push = EnchantmentHelper.modifyKnockback(level, stack, target, source, 0.2F);
                target.knockback(push, -look.x, -look.z);
            }
            player.setLastHurtMob(target);
            EnchantmentHelper.doPostAttackEffectsWithItemSource(level, target, source, stack);
            player.causeFoodExhaustion(0.1F);
            stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        }
        if (hit) level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_HIT, player.getSoundSource(), 0.85F, 1.2F);
    }

    @Override
    public boolean supportsEnchantment(ItemStack stack, Holder<Enchantment> enchantment) {
        return !enchantment.is(Enchantments.SWEEPING_EDGE) && super.supportsEnchantment(stack, enchantment);
    }

    @Override
    public boolean isPrimaryItemFor(ItemStack stack, Holder<Enchantment> enchantment) {
        return !enchantment.is(Enchantments.SWEEPING_EDGE) && super.isPrimaryItemFor(stack, enchantment);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("item.caveexpansion.venom_spear.jab").withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("item.caveexpansion.venom_spear.charge").withStyle(ChatFormatting.GREEN));
        lines.add(Component.translatable("item.caveexpansion.venom_spear.fast").withStyle(ChatFormatting.GRAY));
    }
}
