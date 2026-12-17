package com.hp.caveexpansion.entity;

import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class WarriorSpear extends ThrowableProjectile {
    private float damage;

    public WarriorSpear(EntityType<? extends WarriorSpear> type, Level level) {
        super(type, level);
    }

    WarriorSpear(MosskinWarrior warrior, float damage) {
        super(ForestMobs.WARRIOR_SPEAR.get(), warrior.getX(), warrior.getEyeY() - 0.1, warrior.getZ(), warrior.level());
        setOwner(warrior);
        this.damage = damage;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {}

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity instanceof Player && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (level() instanceof ServerLevel server && getOwner() instanceof MosskinWarrior warrior
                && !warrior.defeated() && warrior.isAlive() && hit.getEntity() == warrior.getTarget()) {
            hit.getEntity().hurtServer(server, damageSources().thrown(this, warrior), damage);
        }
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide()) {
            playSound(hit instanceof EntityHitResult ? SoundEvents.TRIDENT_HIT : SoundEvents.TRIDENT_HIT_GROUND, 0.75F, 1.2F);
            discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (tickCount > 60 || !(getOwner() instanceof MosskinWarrior warrior)
                || warrior.defeated() || !warrior.isAlive())) discard();
    }
}
