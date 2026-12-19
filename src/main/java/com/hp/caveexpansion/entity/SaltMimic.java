package com.hp.caveexpansion.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class SaltMimic extends SeaFoe {
    public static final int SEALED = 0, CRACK = 1, OPEN = 2, REEL = 3;
    private int lonely;

    SaltMimic(EntityType<? extends SaltMimic> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() { return stats(24, 5, 0.29, 6, 14); }
    @Override boolean patrols() { return false; }

    @Override protected void fight(LivingEntity target) {
        switch (action()) {
            case SEALED -> {
                if (target != null && distanceToSqr(target) < (target.isShiftKeyDown() ? 3 : 17)
                        && getSensing().hasLineOfSight(target)) {
                    face(target);
                    begin(CRACK);
                    playSound(SoundEvents.CALCITE_HIT, 1.1F, 0.64F);
                }
            }
            case CRACK -> {
                holdBearing();
                if (elapsed() >= 14) {
                    begin(OPEN);
                    var lunge = Vec3.directionFromRotation(0, bearing()).scale(0.52);
                    setDeltaMovement(lunge.x, 0.31, lunge.z);
                    playSound(SoundEvents.CALCITE_BREAK, 1, 0.7F);
                }
            }
            case REEL -> {
                if (elapsed() >= 28) begin(OPEN);
            }
            case OPEN -> {
                if (target == null) {
                    if (++lonely > 110 && onGround()) begin(SEALED);
                    return;
                }
                lonely = 0;
                pursue(target, 1);
                if (bite(target, 26)) target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 38, 0));
            }
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        boolean pick = source.getDirectEntity() instanceof LivingEntity miner && miner.getMainHandItem().is(ItemTags.PICKAXES);
        boolean hit = super.hurt(source, pick ? amount * 1.3F : amount);
        if (hit && !level().isClientSide && isAlive() && (action() == SEALED || action() == CRACK)) {
            begin(pick ? REEL : OPEN);
            playSound(SoundEvents.CALCITE_BREAK, 0.95F, pick ? 1.15F : 0.73F);
        }
        return hit;
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.CALCITE_HIT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.CALCITE_BREAK; }
}
