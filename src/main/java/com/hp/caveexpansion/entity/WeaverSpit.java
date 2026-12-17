package com.hp.caveexpansion.entity;

import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

public final class WeaverSpit extends ThrowableProjectile {
    private static final EntityDataAccessor<Boolean> VENOM =
            SynchedEntityData.defineId(WeaverSpit.class, EntityDataSerializers.BOOLEAN);
    private float damage;

    public WeaverSpit(EntityType<? extends WeaverSpit> type, Level level) {
        super(type, level);
    }

    WeaverSpit(VenomWeaver spider, boolean venom) {
        super(ForestMobs.WEAVER_SPIT.get(), spider.getX(), spider.getEyeY() - 0.1, spider.getZ(), spider.level());
        setOwner(spider);
        entityData.set(VENOM, venom);
        double scale = venom ? VenomWeaverConfig.VENOM.get() : VenomWeaverConfig.SILK.get();
        damage = (float)(spider.getAttributeValue(Attributes.ATTACK_DAMAGE) * scale);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(VENOM, false);
    }

    public boolean venom() {
        return entityData.get(VENOM);
    }

    @Override
    protected double getDefaultGravity() {
        return 0;
    }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity instanceof LivingEntity && !(entity instanceof VenomWeaver) && super.canHitEntity(entity);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        if (!(level() instanceof ServerLevel server) || !(getOwner() instanceof VenomWeaver spider) || !spider.isAlive()
                || !(hit.getEntity() instanceof LivingEntity victim) || !spider.canAttack(victim)
                || spider.isAlliedTo(victim)) return;
        if (!victim.hurtServer(server, damageSources().thrown(this, spider), damage)) return;
        int ticks = venom() ? VenomWeaverConfig.POISON.get() : VenomWeaverConfig.SLOW.get();
        if (ticks > 0) victim.addEffect(venom() ? new MobEffectInstance(MobEffects.POISON, ticks)
                : new MobEffectInstance(MobEffects.SLOWNESS, ticks, 3), spider);
    }

    @Override
    protected void onHit(HitResult hit) {
        super.onHit(hit);
        if (!level().isClientSide()) {
            playSound(venom() ? SoundEvents.SLIME_SQUISH : SoundEvents.TRIPWIRE_CLICK_ON, 0.85F, 1.15F);
            discard();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide() && (tickCount >= 70 || !(getOwner() instanceof VenomWeaver spider)
                || !spider.isAlive())) discard();
    }
}
