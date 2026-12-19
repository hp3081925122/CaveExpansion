package com.hp.caveexpansion.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class MastArbalist extends SeaFoe {
    public static final int FIRST = 18, SECOND = 29, END = 37;

    MastArbalist(EntityType<? extends MastArbalist> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() { return stats(22, 5, 0.265, 2, 25); }

    @Override protected void fight(LivingEntity target) {
        if (target == null) {
            if (action() != 0) rest(28);
            return;
        }
        getLookControl().setLookAt(target, 35, 35);
        double distance = distanceToSqr(target);
        boolean clear = getSensing().hasLineOfSight(target);
        if (action() != 0) {
            int time = elapsed();
            if (clear && (time == FIRST || time == SECOND)) shoot(target, time == SECOND);
            if (time >= END) rest(55);
        } else if (distance > 289 || !clear) {
            pursue(target, 0.96);
        } else if (distance < 4) {
            bite(target, 30);
        } else if (tickCount >= readyAt) {
            begin(1);
            playSound(SoundEvents.CROSSBOW_LOADING_START.value(), 0.85F, 0.77F);
        } else if (distance < 36 && tickCount % 12 == 0) {
            var retreat = position().add(position().subtract(target.position()).multiply(1, 0, 1).normalize().scale(3.5));
            getNavigation().moveTo(retreat.x, retreat.y, retreat.z, 0.92);
        }
    }

    private void shoot(LivingEntity target, boolean lead) {
        var arrow = ProjectileUtil.getMobArrow(this, new ItemStack(Items.ARROW), 1, null);
        arrow.setBaseDamage(getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.47);
        var point = target.position().add(0, target.getBbHeight() * 0.52, 0);
        // 第二箭预判短距离走位，急停或换方向可以避开。
        if (lead) point = point.add(target.getDeltaMovement().multiply(4, 0, 4));
        var delta = point.subtract(arrow.position());
        arrow.shoot(delta.x, delta.y + delta.horizontalDistance() * 0.125, delta.z, 1.8F, 2.4F);
        playSound(SoundEvents.CROSSBOW_SHOOT, 0.9F, lead ? 1.2F : 0.93F);
        level().addFreshEntity(arrow);
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.CHAIN_BREAK; }
}
