package com.hp.caveexpansion.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class BoneBorer extends SeaFoe {
    public static final int COIL = 1, LEAP = 2, DAZED = 3;
    private double spring;

    BoneBorer(EntityType<? extends BoneBorer> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() { return stats(18, 4, 0.29, 2, 16); }

    @Override protected void fight(LivingEntity target) {
        if (action() == COIL) {
            holdBearing();
            if (elapsed() >= 13) {
                begin(LEAP);
                Vec3 heading = Vec3.directionFromRotation(0, bearing());
                setDeltaMovement(heading.x * spring, 0.37, heading.z * spring);
                playSound(SoundEvents.SILVERFISH_AMBIENT, 1, 0.72F);
            }
        } else if (action() == LEAP) {
            holdBearing();
            if (target != null && getBoundingBox().inflate(0.38).intersects(target.getBoundingBox()) && hit(target, 1.35)) {
                target.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 75, 0));
                rest(56);
            } else if (horizontalCollision || onGround() && elapsed() > 1 || elapsed() >= 23) {
                begin(DAZED);
                playSound(SoundEvents.BONE_BLOCK_BREAK, 0.9F, 1.32F);
            }
        } else if (action() == DAZED) {
            if (elapsed() >= 21) rest(39);
        } else if (target != null) {
            double range = distanceToSqr(target);
            if (range > 6 && range < 38 && tickCount >= readyAt && onGround() && getSensing().hasLineOfSight(target)) {
                face(target);
                spring = Mth.clamp(Math.sqrt(range) / 5.7, 0.46, 0.96);
                begin(COIL);
                playSound(SoundEvents.GRAVEL_BREAK, 1, 0.9F);
            } else {
                pursue(target, 1);
                bite(target, 25);
            }
        }
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SILVERFISH_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SILVERFISH_DEATH; }
}
