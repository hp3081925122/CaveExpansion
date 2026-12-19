package com.hp.caveexpansion.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public final class ShatterUrchin extends SeaFoe {
    public static final int BLOOM = 18, END = 33;

    ShatterUrchin(EntityType<? extends ShatterUrchin> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return stats(16, 4, 0.1, 3, 8).add(Attributes.KNOCKBACK_RESISTANCE, 0.64);
    }

    @Override boolean patrols() { return false; }

    @Override protected void fight(LivingEntity target) {
        if (action() != 0) {
            int t = elapsed();
            if (t == BLOOM) {
                playSound(SoundEvents.PUFFER_FISH_STING, 1, 0.8F);
                for (var victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(3.1, 1, 3.1), this::hostileTo)) {
                    // 刺沿地面绽开，离地一格或在墙后都可免伤。
                    if (victim.getY() - getY() > 0.91 || victim.getY(1) < getY()
                            || victim.position().subtract(position()).horizontalDistanceSqr() > 9.6) continue;
                    if (hit(victim, 1.3)) {
                        victim.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 65, 0));
                        victim.knockback(0.21, getX() - victim.getX(), getZ() - victim.getZ());
                    }
                }
            }
            if (t >= END) rest(46);
        } else if (target != null && tickCount >= readyAt && distanceToSqr(target) < 14
                && getSensing().hasLineOfSight(target)) {
            begin(1);
            playSound(SoundEvents.PUFFER_FISH_BLOW_UP, 1, 0.56F);
        }
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.PUFFER_FISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.PUFFER_FISH_DEATH; }
}
