package com.hp.caveexpansion;

import com.hp.caveexpansion.mixin.AetherArrowAccess;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class AetherBow extends BowItem {
    private static final int LIFT_TICKS = 40;

    AetherBow(Properties properties) {
        super(properties.durability(2031).fireResistant());
    }

    @Override
    protected void shootProjectile(LivingEntity shooter, Projectile projectile, int index, float speed,
                                   float spread, float angle, LivingEntity target) {
        super.shootProjectile(shooter, projectile, index, speed * 1.5F, spread, angle, target);
        projectile.setNoGravity(true);
        if (projectile instanceof AbstractArrow arrow) {
            // 悬珀弓箭矢默认穿透沿途目标，直到命中方块或飞行超时。
            ((AetherArrowAccess) arrow).caveexpansion$setPierceLevel(Byte.MAX_VALUE);
        }
    }

    @Override
    public boolean isValidRepairItem(ItemStack bow, ItemStack ingredient) {
        return ingredient.is(AetherAmber.INGOT.get()) || super.isValidRepairItem(bow, ingredient);
    }

    private static boolean firedByBow(AbstractArrow arrow) {
        ItemStack bow = arrow.getWeaponItem();
        return bow != null && bow.is(AetherAmber.BOW.get());
    }

    static void hit(LivingDamageEvent.Post event) {
        var target = event.getEntity();
        if (event.getNewDamage() <= 0 || !target.isAlive() || target.level().isClientSide
                || !(event.getSource().getDirectEntity() instanceof AbstractArrow arrow) || !firedByBow(arrow)) return;
        var owner = arrow.getOwner();
        if (owner == target || owner != null && (target.isAlliedTo(owner) || owner.isAlliedTo(target))) return;
        target.addEffect(new MobEffectInstance(MobEffects.LEVITATION, LIFT_TICKS, 1), owner);
    }

    static void track(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof AbstractArrow arrow && firedByBow(arrow)
                && event.getEntity() instanceof ServerPlayer player && !((AetherArrowAccess)arrow).caveexpansion$grounded()) {
            // 原版出生包把各轴速度限制在每刻 3.9 格，补发真实速度，后来进入视距的玩家也能看到尾迹。
            PacketDistributor.sendToPlayer(player, new AmberMotion(arrow));
        }
    }

    static void expire(EntityTickEvent.Post event) {
        // 不受重力的箭在空中会因阻力逐渐停住，避免这类箭永久积累。落地箭仍由原版管理。
        if (event.getEntity() instanceof AbstractArrow arrow && !arrow.level().isClientSide && arrow.isNoGravity()
                && arrow.tickCount >= 200 && firedByBow(arrow) && !((AetherArrowAccess)arrow).caveexpansion$grounded()) {
            arrow.discard();
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.caveexpansion.aether_bow.flight").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("item.caveexpansion.aether_bow.lift", LIFT_TICKS / 20).withStyle(ChatFormatting.LIGHT_PURPLE));
    }
}
