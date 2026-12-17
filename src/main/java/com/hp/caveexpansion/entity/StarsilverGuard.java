package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class StarsilverGuard extends PathfinderMob {
    public static final int STRIKE_TICKS = 14;
    private static final byte RIGHT_STRIKE_EVENT = 4, LEFT_STRIKE_EVENT = 5;
    private long nextMosskinHeal;
    private int strikeTicks;
    private boolean leftStrike, nextLeft;

    public StarsilverGuard(EntityType<? extends StarsilverGuard> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 104).add(Attributes.ARMOR, 16)
                .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.ATTACK_DAMAGE, 9).add(Attributes.ATTACK_KNOCKBACK, 0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.45);
    }

    boolean needsMosskinCare() {
        return isAlive() && getHealth() < getMaxHealth() && level().getGameTime() >= nextMosskinHeal;
    }

    boolean receiveMosskinCare() {
        if (!needsMosskinCare()) return false;
        // 同一守卫共享治疗冷却，避免多个居民同时叠加回血。
        nextMosskinHeal = level().getGameTime() + Mosskin.CARE_COOLDOWN;
        float before = getHealth();
        heal(8);
        return getHealth() > before;
    }

    public void setPost(BlockPos pos) {
        restrictTo(pos.immutable(), 32);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new StrikeGoal());
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1.05));
        var patrol = new WaterAvoidingRandomStrollGoal(this, 0.82);
        patrol.setInterval(55);
        goalSelector.addGoal(3, patrol);
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this, StarsilverGuard.class, Mosskin.class));
        // 不主动把苦力怕引到民居里。
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, true,
                mob -> mob instanceof Enemy && !(mob instanceof Creeper)));
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !(target instanceof Mosskin || target instanceof StarsilverGuard || target instanceof WaystationKeeper)
                && !isAlliedTo(target) && isWithinRestriction(target.blockPosition()) && super.canAttack(target);
    }

    public float strikeTime(float partial) {
        return strikeTicks <= 0 ? 0 : STRIKE_TICKS - strikeTicks + partial;
    }

    public boolean leftStrike() {
        return leftStrike;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && strikeTicks > 0) strikeTicks--;
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == RIGHT_STRIKE_EVENT || event == LEFT_STRIKE_EVENT) {
            leftStrike = event == LEFT_STRIKE_EVENT;
            strikeTicks = STRIKE_TICKS;
        } else {
            super.handleEntityEvent(event);
        }
    }

    @Override
    public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COPPER_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COPPER_BREAK;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasRestriction()) {
            tag.putLong("GuardPost", getRestrictCenter().asLong());
            tag.putInt("GuardRadius", (int) getRestrictRadius());
        }
        if (nextMosskinHeal > level().getGameTime()) tag.putLong("NextMosskinHeal", nextMosskinHeal);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("GuardPost")) {
            BlockPos post = BlockPos.of(tag.getLong("GuardPost"));
            if (tag.getInt("GuardRadius") > 0) restrictTo(post, tag.getInt("GuardRadius"));
            else setPost(post);
        }
        nextMosskinHeal = tag.getLong("NextMosskinHeal");
    }

    private final class StrikeGoal extends MeleeAttackGoal {
        private int strikeDelay;

        StrikeGoal() {
            super(StarsilverGuard.this, 1.12, true);
        }

        @Override
        public void start() {
            super.start();
            strikeDelay = 0;
        }

        @Override
        public void stop() {
            strikeDelay = 0;
            super.stop();
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive()) {
                strikeDelay = 0;
                return;
            }
            super.tick();
            if (strikeDelay > 0 && --strikeDelay == 0
                    && canAttack(target) && getSensing().hasLineOfSight(target)
                    && getBoundingBox().inflate(1.1084, 0.15, 1.1084).intersects(target.getBoundingBox())) {
                // 在重拳挥落过中线的爆发刻结算伤害，保持原版攻击属性与击退抗性。
                doHurtTarget(target);
                playSound(ForestSounds.GUARD_PUNCH.get(), 0.95F, 1);
            }
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distToEnemySqr) {
            if (strikeDelay <= 0 && distToEnemySqr <= getAttackReachSqr(target) && isTimeToAttack()) {
                resetAttackCooldown();
                strikeDelay = 6;
                byte event = nextLeft ? LEFT_STRIKE_EVENT : RIGHT_STRIKE_EVENT;
                nextLeft = !nextLeft;
                level().broadcastEntityEvent(StarsilverGuard.this, event);
                playSound(SoundEvents.COPPER_STEP, 0.7F, 0.85F);
            }
        }
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 1.87F;
    }
}
