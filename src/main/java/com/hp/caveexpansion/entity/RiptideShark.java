package com.hp.caveexpansion.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class RiptideShark extends TideHunter {
    public static final int TRACK = 1, RUSH = 2, VEER = 3;
    private Vec3 course = Vec3.ZERO;
    private boolean struck;

    RiptideShark(EntityType<? extends RiptideShark> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() { return stats(32, 6, 0.33, 3, 27); }

    @Override protected void fight(LivingEntity target) {
        switch (action()) {
            case TRACK -> {
                if (target == null || !getSensing().hasLineOfSight(target)) {
                    rest(40);
                    return;
                }
                if (elapsed() < 12) {
                    face(target);
                    course = target.position().add(0, target.getBbHeight() * 0.4, 0).subtract(position()).normalize();
                } else holdBearing();
                setDeltaMovement(getDeltaMovement().scale(0.66));
                if (elapsed() >= 23) {
                    struck = false;
                    begin(RUSH);
                    playSound(SoundEvents.PHANTOM_SWOOP, 1, 0.86F);
                }
            }
            case RUSH -> {
                holdBearing();
                setDeltaMovement(course.scale(1.02));
                if (!struck) {
                    for (var victim : level().getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(0.18), this::hostileTo)) {
                        if (!hit(victim, 1.3)) continue;
                        victim.knockback(0.22, -course.x, -course.z);
                        struck = true;
                        break;
                    }
                }
                if (elapsed() >= 16 || horizontalCollision || verticalCollision || struck) {
                    begin(VEER);
                    course = course.multiply(1, 0, 1).yRot(0.82F).add(0, 0.8, 0);
                }
            }
            case VEER -> {
                glide(course, 0.37, 0.45);
                if (elapsed() >= 22) rest(48);
            }
            default -> {
                if (target == null) {
                    drift(0.16);
                    return;
                }
                var delta = target.position().add(0, 1.45, 0).subtract(position());
                if (tickCount >= readyAt && delta.lengthSqr() < 175 && getSensing().hasLineOfSight(target)) {
                    begin(TRACK);
                    playSound(SoundEvents.GUARDIAN_ATTACK, 0.8F, 1.26F);
                } else {
                    double sign = (getId() & 1) == 0 ? 1 : -1;
                    Vec3 broadside = new Vec3(-delta.z, 0, delta.x).normalize().scale(5 * sign);
                    glide(delta.add(broadside).add(0, 1.6, 0), 0.31, 0.28);
                }
            }
        }
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.DOLPHIN_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.DOLPHIN_DEATH; }
}
