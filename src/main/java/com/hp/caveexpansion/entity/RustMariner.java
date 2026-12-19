package com.hp.caveexpansion.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class RustMariner extends SeaFoe {
    private static final EntityDataAccessor<Float> TETHER = SynchedEntityData.defineId(RustMariner.class, EntityDataSerializers.FLOAT);
    public static final int CAST = 15, RETURN = 21, RECOVER = 29;
    private boolean snagged;

    RustMariner(EntityType<? extends RustMariner> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() { return stats(28, 5, 0.25, 4, 22); }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(TETHER, 7F);
    }

    @Override protected void fight(LivingEntity target) {
        if (action() != 0) {
            holdBearing();
            int time = elapsed();
            if (time == CAST) playSound(SoundEvents.CHAIN_BREAK, 1, 0.72F);
            if (time >= CAST && time < RETURN && !snagged) hook(time);
            if (time >= RECOVER) rest(64);
            return;
        }
        if (target == null) return;
        double d = distanceToSqr(target);
        if (tickCount >= readyAt && d >= 7 && d < 48 && Math.abs(target.getY() - getY()) < 1.75 && hasLineOfSight(target)) {
            face(target);
            begin(1);
            snagged = false;
            entityData.set(TETHER, 7F);
            playSound(SoundEvents.CHAIN_PLACE, 1.05F, 0.65F);
            return;
        }
        pursue(target, 1);
        bite(target, 24);
    }

    public float reach(float t) {
        float length = Math.min(entityData.get(TETHER), Math.max(0, (t - CAST + 1) * 1.25F));
        return length * Mth.clamp((RECOVER - t) / (RECOVER - RETURN), 0, 1);
    }

    private void hook(int time) {
        var start = position().add(0, 1.04, 0);
        var facing = Vec3.directionFromRotation(0, bearing());
        float length = reach(time);
        var end = start.add(facing.scale(length));
        if (!level().isLoaded(BlockPos.containing(end))) {
            snagged = true;
            entityData.set(TETHER, 0F);
            return;
        }
        var tip = level().clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        double limit = start.distanceTo(tip);
        LivingEntity caught = null;
        for (var other : level().getEntitiesOfClass(LivingEntity.class, new AABB(start, tip).inflate(0.32), this::hostileTo)) {
            var box = other.getBoundingBox().inflate(0.31);
            var strike = box.contains(start) ? start : box.clip(start, tip).orElse(null);
            if (strike == null || strike.distanceTo(start) > limit) continue;
            limit = strike.distanceTo(start);
            caught = other;
        }
        snagged = caught != null || limit + 0.001 < length;
        if (snagged) entityData.set(TETHER, (float)limit);
        if (caught != null && hit(caught, 0.85)) {
            caught.knockback(0.31, facing.x, facing.z);
            caught.hurtMarked = true;
            playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.8F, 0.65F);
        }
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.DROWNED_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.DROWNED_DEATH; }
}
