package com.hp.caveexpansion.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class LureAngler extends TideHunter {
    public static final int BECKON = 1, DIM = 2;
    private int averted;

    LureAngler(EntityType<? extends LureAngler> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() { return stats(21, 4, 0.24, 0, 18); }

    private boolean looking(LivingEntity target) {
        Vec3 ray = position().add(0, 0.88, 0).subtract(target.getEyePosition()).normalize();
        return target.getLookAngle().dot(ray) > 0.91 && getSensing().hasLineOfSight(target);
    }

    @Override protected void fight(LivingEntity target) {
        if (action() == DIM) {
            setDeltaMovement(getDeltaMovement().scale(0.78));
            if (elapsed() >= 28) rest(70);
            return;
        }
        if (target == null) {
            if (action() != 0) rest(15);
            drift(0.085);
            return;
        }
        double distance = distanceToSqr(target);
        if (action() == BECKON) {
            holdBearing();
            setDeltaMovement(getDeltaMovement().scale(0.7));
            averted = looking(target) ? 0 : averted + 1;
            if (averted >= 4 || distance > 145) {
                begin(DIM);
                playSound(SoundEvents.GLOW_SQUID_SQUIRT, 0.83F, 1.15F);
            } else if (elapsed() >= 27) {
                if (averted == 0 && hit(target, 1.18)) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 45, 0));
                    target.knockback(0.25, target.getX() - getX(), target.getZ() - getZ());
                    target.hurtMarked = true;
                }
                playSound(SoundEvents.CONDUIT_ATTACK_TARGET, 0.86F, 1.1F);
                rest(90);
            }
        } else if (distance < 105 && tickCount >= readyAt && looking(target)) {
            averted = 0;
            face(target);
            begin(BECKON);
            playSound(SoundEvents.CONDUIT_AMBIENT_SHORT, 1, 1.62F);
        } else {
            glide(target.position().add(0, 0.64, 0).subtract(position()), 0.17, 0.25);
            bite(target, 32);
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        return super.hurt(source, action() == DIM ? amount * 1.35F : amount);
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.GLOW_SQUID_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.GLOW_SQUID_DEATH; }
}
