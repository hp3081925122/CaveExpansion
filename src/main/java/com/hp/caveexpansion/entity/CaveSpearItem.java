package com.hp.caveexpansion.entity;

import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import com.hp.caveexpansion.StarvineSilver;
import com.hp.caveexpansion.client.VenomSpearClient;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TieredItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.common.ForgeTier;
import net.minecraftforge.event.TickEvent;
import org.slf4j.Logger;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class CaveSpearItem extends TieredItem {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final Tier TIER = new ForgeTier(3, 1080, 8.5F, 3, 16,
            BlockTags.NEEDS_DIAMOND_TOOL, () -> Ingredient.of(StarvineSilver.INGOT.get()));
    public static final int RAISE = 10, DISMOUNT_END = RAISE + 60, PUSH_END = RAISE + 130, END = RAISE + 200;
    private static final double MIN_SPEED = 4.6, PUSH_SPEED = 5.1, DISMOUNT_SPEED = 10;
    private static final double MARGIN = 0.125;
    private static final int CONTACT_COOLDOWN = 10;
    private static final int UNITS_PER_PERCENT = 20, MAX_BONUS_PERCENT = 50;
    private static final UUID SPEED_ID = UUID.fromString("7b5d9152-8064-482a-a678-84a89ad1f35d");
    private final boolean starsilver;

    private final Multimap<Attribute, AttributeModifier> defaultModifiers;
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
        super(TIER, props);
        ImmutableMultimap.Builder<Attribute, AttributeModifier> builder = ImmutableMultimap.builder();
        builder.put(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_UUID,
                "Weapon modifier", TIER.getAttackDamageBonus(), AttributeModifier.Operation.ADDITION));
        builder.put(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_UUID,
                "Weapon modifier", 1.0F / 1.05F - 4.0F, AttributeModifier.Operation.ADDITION));
        this.defaultModifiers = builder.build();
        this.starsilver = starsilver;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getDefaultAttributeModifiers(EquipmentSlot slot) {
        return slot == EquipmentSlot.MAINHAND ? this.defaultModifiers : super.getDefaultAttributeModifiers(slot);
    }

    @Override
    public void initializeClient(Consumer<IClientItemExtensions> consumer) {
        consumer.accept(new VenomSpearClient());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (hand != InteractionHand.MAIN_HAND) return InteractionResultHolder.pass(stack);
        player.startUsingItem(hand);
        if (player instanceof ServerPlayer server) {
            endCharge(server);
            charges.put(server, new Charge(server));
            level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_RETURN, player.getSoundSource(), 0.6F, 1.5F);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.CUSTOM; }
    @Override public int getUseDuration(ItemStack stack) { return 72000; }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int remaining) {
        if (user instanceof ServerPlayer player) endCharge(player);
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
    static void checkInterruptedCharge(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)) return;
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
        speed.removeModifier(SPEED_ID);
        if (percent > 0) speed.addTransientModifier(new AttributeModifier(SPEED_ID, MOD_ID + ":starsilver_spear_speed",
                percent / 100.0, AttributeModifier.Operation.MULTIPLY_TOTAL));
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int remaining) {
        if (!(user instanceof ServerPlayer player) || !player.isAlive() || player.isSpectator()
                || player.getMainHandItem() != stack) return;
        int elapsed = getUseDuration(stack) - remaining;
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

        // 用前向分量排除后退和横移，按实际服务端位移估算前向速度。
        Vec3 look = player.getLookAngle();
        double speed = 20 * displacement.dot(look);
        if (speed < MIN_SPEED) return;
        // 每秒 6 格时，4 点攻击力仍造成 10 点伤害。高速时收益递减，避免坐骑速度过度放大伤害。
        double multiplier = 1.0 + 4.0 * speed / (10.0 + speed);
        float damage = (float) (player.getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier);
        strike(player, stack, charge, speed, damage, elapsed);
        if (stack.isEmpty()) endCharge(player);
    }

    void jab(ServerPlayer player, ItemStack stack) {
        if (player.isUsingItem() || !player.isAlive() || player.isSpectator()) return;
        // 与原版突刺一致，客户端必须完全冷却，服务端允许五刻网络偏差并按实际蓄力修正伤害。
        if (player.getAttackStrengthScale(5) < 1) {
            LOGGER.debug("Venom spear jab rejected for {}: charge={}", player.getId(), player.getAttackStrengthScale(0));
            return;
        }
        player.resetLastActionTime();
        Vec3 motion = player.position().subtract(player.xOld, player.yOld, player.zOld);
        double advance = motion.lengthSqr() > 16 ? 0 : Math.max(0, motion.dot(player.getLookAngle()));
        strike(player, stack, null, advance * 20, (float)player.getAttributeValue(Attributes.ATTACK_DAMAGE), 0);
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
        if (eye.distanceToSqr(to) < 4) {
            if (charge == null) LOGGER.debug("Venom spear jab blocked before minimum range for {}", player.getId());
            return;
        }
        var bounds = AABB.ofSize(from, MARGIN, MARGIN, MARGIN).expandTowards(to.subtract(from)).inflate(1);
        boolean hit = false;
        float strength = charge == null ? player.getAttackStrengthScale(0.5F) : 1;
        float physical = damage * (0.2F + 0.8F * strength * strength);
        for (var target : level.getEntities(player, bounds, entity -> charge == null || entity instanceof LivingEntity)) {
            if (stack.isEmpty()) break;
            if (!target.isAlive() || target.isInvulnerable()
                    || (!target.canBeHitByProjectile() && !(target instanceof Interaction))
                    || !target.isAttackable() || target.isPassengerOfSameVehicle(player)
                    || target instanceof Player other && !player.canHarmPlayer(other)
                    || !level.getWorldBorder().isWithinBounds(target.blockPosition())) continue;
            if (charge != null && elapsed - charge.lastHit.getOrDefault(target.getId(), -CONTACT_COOLDOWN) < CONTACT_COOLDOWN) continue;
            var box = target.getBoundingBox();
            if (!box.contains(from) && box.clip(from, to).isEmpty()) {
                var marginHit = box.inflate(MARGIN).clip(from, to);
                if (marginHit.isEmpty()) continue;
                var surface = level.clip(new ClipContext(marginHit.get(), box.getCenter(),
                        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
                if (box.clip(marginHit.get(), surface).isEmpty()) continue;
            }
            if (!ForgeHooks.onPlayerAttackTarget(player, target) || target.skipAttackInteraction(player)) continue;
            var source = player.damageSources().playerAttack(player);
            if (!(target instanceof LivingEntity living)) {
                hit |= target.hurt(source, physical);
                continue;
            }
            float bonus = EnchantmentHelper.getDamageBonus(stack, living.getMobType());
            float oldHealth = living.getHealth();
            if (!living.hurt(source, physical + bonus * strength)) continue;
            hit = true;
            if (charge != null) {
                charge.lastHit.put(target.getId(), elapsed);
                if (!starsilver) living.addEffect(new MobEffectInstance(MobEffects.POISON, 80), player);
                if (speed >= DISMOUNT_SPEED && elapsed <= DISMOUNT_END && target.isPassenger()) target.stopRiding();
            }
            if (charge == null || speed >= PUSH_SPEED && elapsed <= PUSH_END) {
                float base = player.getAttribute(Attributes.ATTACK_KNOCKBACK) == null ? 0
                        : (float)player.getAttributeValue(Attributes.ATTACK_KNOCKBACK);
                float push = charge == null ? 0.4F + base + EnchantmentHelper.getKnockbackBonus(player)
                        : 0.2F + EnchantmentHelper.getKnockbackBonus(player) * 0.5F;
                living.knockback(push, -look.x, -look.z);
                if (charge == null) {
                    player.setDeltaMovement(player.getDeltaMovement().multiply(0.6, 1, 0.6));
                    if (!UnceasingAnkletItem.equipped(player)) player.setSprinting(false);
                }
            }
            int fire = EnchantmentHelper.getFireAspect(player);
            if (fire > 0) living.setSecondsOnFire(fire * 4);
            player.setLastHurtMob(target);
            EnchantmentHelper.doPostHurtEffects(living, player);
            EnchantmentHelper.doPostDamageEffects(player, target);
            if (charge == null) player.awardStat(Stats.DAMAGE_DEALT, Math.round((oldHealth - living.getHealth()) * 10));
            player.causeFoodExhaustion(0.1F);
            stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        }
        if (charge == null) LOGGER.debug("Venom spear jab: player={}, range={}, hit={}", player.getId(), eye.distanceTo(to), hit);
        if (hit) level.playSound(null, player.blockPosition(), SoundEvents.TRIDENT_HIT, player.getSoundSource(), 0.85F, 1.2F);
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        if (enchantment == Enchantments.SWEEPING_EDGE) return false;
        return enchantment.category == EnchantmentCategory.WEAPON || super.canApplyAtEnchantingTable(stack, enchantment);
    }

    @Override
    public boolean isBookEnchantable(ItemStack stack, ItemStack book) {
        if (EnchantmentHelper.getEnchantments(book).containsKey(Enchantments.SWEEPING_EDGE)) return false;
        return super.isBookEnchantable(stack, book);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        if (starsilver) {
            lines.add(Component.translatable("item.caveexpansion.starsilver_spear.accelerate").withStyle(ChatFormatting.AQUA));
            lines.add(Component.translatable("item.caveexpansion.starsilver_spear.decay").withStyle(ChatFormatting.GREEN));
        } else {
            lines.add(Component.translatable("item.caveexpansion.venom_spear.charge").withStyle(ChatFormatting.GREEN));
        }
    }
}
