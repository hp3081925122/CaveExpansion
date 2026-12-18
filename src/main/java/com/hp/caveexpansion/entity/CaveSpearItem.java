package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.StarvineSilver;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.SwingAnimationType;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.AttackRange;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.component.PiercingWeapon;
import net.minecraft.world.item.component.SwingAnimation;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.component.Weapon;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Repairable;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class CaveSpearItem extends Item {
    public static final int RAISE = 10, DISMOUNT_END = RAISE + 60, PUSH_END = RAISE + 130, END = RAISE + 200;
    private static final double MIN_SPEED = 4.6, PUSH_SPEED = 5.1, DISMOUNT_SPEED = 10;
    private static final double MARGIN = 0.125;
    private static final int CONTACT_COOLDOWN = 10;
    private static final int UNITS_PER_PERCENT = 20, MAX_BONUS_PERCENT = 50;
    private static final Identifier SPEED_ID = Identifier.fromNamespaceAndPath(MOD_ID, "starsilver_spear_speed");
    private final boolean starsilver;

    // 只在服务端使用，记录本轮冲锋的实际位移和每个目标的命中间隔。
    private final Map<ServerPlayer, Charge> charges = new WeakHashMap<>();

    private static final class Charge {
        Vec3 previous;
        int bonusUnits;
        final Map<Integer, Integer> lastHit = new HashMap<>();

        Charge(ServerPlayer player) {
            previous = player.position();
        }
    }

    CaveSpearItem(Properties props, boolean starsilver) {
        super(props.durability(1080)
                .enchantable(16)
                .delayedComponent(DataComponents.REPAIRABLE,
                        context -> new Repairable(HolderSet.direct(context.getOrThrow(StarvineSilver.INGOT.getKey()))))
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE,
                                new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 3.0F, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED,
                                new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, 1.0F / 1.05F - 4.0F, AttributeModifier.Operation.ADD_VALUE),
                                EquipmentSlotGroup.MAINHAND)
                        .build())
                // 左键沿用原版的突刺包与贯穿判定。右键仍由本物品处理，避免重复结算冲锋。
                .delayedHolderComponent(DataComponents.DAMAGE_TYPE, DamageTypes.SPEAR)
                .component(DataComponents.PIERCING_WEAPON, new PiercingWeapon(true, false,
                        Optional.of(SoundEvents.SPEAR_ATTACK), Optional.of(SoundEvents.SPEAR_HIT)))
                .component(DataComponents.ATTACK_RANGE, new AttackRange(2, 4.5F, 2, 6.5F, 0.125F, 0.5F))
                .component(DataComponents.MINIMUM_ATTACK_CHARGE, 1.0F)
                .component(DataComponents.SWING_ANIMATION, new SwingAnimation(SwingAnimationType.STAB, 21))
                .component(DataComponents.WEAPON, new Weapon(1)));
        this.starsilver = starsilver;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer server) {
            endCharge(server);
            charges.put(server, new Charge(server));
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, player.getSoundSource(), 0.6F, 1.5F);
        }
        return InteractionResult.CONSUME;
    }

    @Override public ItemUseAnimation getUseAnimation(ItemStack stack) { return ItemUseAnimation.NONE; }
    @Override public int getUseDuration(ItemStack stack, LivingEntity user) { return 72000; }

    @Override
    public boolean releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (user instanceof ServerPlayer player) endCharge(player);
        return false;
    }

    @Override
    public void onStopUsing(ItemStack stack, LivingEntity user, int remaining) {
        if (user instanceof ServerPlayer player) endCharge(player);
    }

    private void endCharge(ServerPlayer player) {
        if (charges.remove(player) != null && starsilver) {
            player.getAttribute(Attributes.MOVEMENT_SPEED).removeModifier(SPEED_ID);
        }
    }

    // 物品被清空时可能没有停用回调，避免丢弃或损坏后仍保留速度。
    static void checkInterruptedCharge(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        var spear = ForestMobs.STARSILVER_SPEAR.get();
        if (spear.charges.containsKey(player) && (!player.isUsingItem() || !player.isAlive() || player.isSpectator()
                || player.getMainHandItem().getItem() != spear || player.getUseItem() != player.getMainHandItem())) {
            spear.endCharge(player);
        }
    }

    private static void updateSpeed(ServerPlayer player, Charge charge, Vec3 displacement) {
        // 每个百分点分成 20 份，每刻加 5 份或减 3 份，保留切换跑停时的余量。
        boolean running = player.isSprinting() && !player.isPassenger() && !player.getAbilities().flying
                && !player.isSwimming() && displacement.horizontalDistanceSqr() > 0.0001 && displacement.lengthSqr() <= 16;
        int previous = charge.bonusUnits / UNITS_PER_PERCENT;
        charge.bonusUnits = Mth.clamp(charge.bonusUnits + (running ? 5 : -3), 0,
                MAX_BONUS_PERCENT * UNITS_PER_PERCENT);
        int percent = charge.bonusUnits / UNITS_PER_PERCENT;
        if (percent == previous) return;
        var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (percent == 0) speed.removeModifier(SPEED_ID);
        else speed.addOrUpdateTransientModifier(new AttributeModifier(SPEED_ID,
                percent / 100.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(user instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                || player.getMainHandItem() != stack) return;
        int elapsed = getUseDuration(stack, user) - remaining;
        if (elapsed > END) {
            endCharge(player);
            return;
        }
        Charge charge = charges.computeIfAbsent(player, Charge::new);
        Vec3 displacement = player.position().subtract(charge.previous);
        charge.previous = player.position();
        if (elapsed < RAISE) return;
        if (starsilver) updateSpeed(player, charge, displacement);
        if (displacement.lengthSqr() > 16) return;

        // 用前向分量排除后退和横移，静止时不沿用上一次网络移动包的速度。
        Vec3 look = player.getLookAngle();
        double speed = 20 * Math.min(displacement.dot(look), player.getKnownMovement().dot(look));
        if (speed < MIN_SPEED) return;
        // 每秒 6 格时，4 点攻击力仍造成 10 点伤害。高速时收益递减，避免坐骑速度过度放大伤害。
        double multiplier = 1.0 + 4.0 * speed / (10.0 + speed);
        float damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier);
        strike(player, stack, charge, speed, damage, elapsed);
        if (stack.isEmpty()) endCharge(player);
    }

    // 沿用 Spear Legacy 的最短射程、方块裁剪、贯穿和分段冲锋判定。
    private void strike(ServerPlayer player, ItemStack stack, Charge charge, double speed, float damage, int elapsed) {
        var level = player.level();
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
            if (elapsed - charge.lastHit.getOrDefault(target.getId(), -CONTACT_COOLDOWN) < CONTACT_COOLDOWN) continue;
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
            if (!target.hurtServer(level, source, power)) continue;
            hit = true;
            charge.lastHit.put(target.getId(), elapsed);
            if (!starsilver) target.addEffect(new MobEffectInstance(MobEffects.POISON, 80), player);
            if (speed >= DISMOUNT_SPEED && elapsed <= DISMOUNT_END && target.isPassenger()) target.stopRiding();
            if (speed >= PUSH_SPEED && elapsed <= PUSH_END) {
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
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        if (starsilver) {
            lines.accept(Component.translatable("item.caveexpansion.starsilver_spear.accelerate").withStyle(ChatFormatting.AQUA));
            lines.accept(Component.translatable("item.caveexpansion.starsilver_spear.decay").withStyle(ChatFormatting.GREEN));
        } else {
            lines.accept(Component.translatable("item.caveexpansion.venom_spear.charge").withStyle(ChatFormatting.GREEN));
        }
    }
}
