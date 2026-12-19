package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

abstract class SeaFoe extends Monster {
    private static final EntityDataAccessor<Integer> MOVE = SynchedEntityData.defineId(SeaFoe.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(SeaFoe.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> BEARING = SynchedEntityData.defineId(SeaFoe.class, EntityDataSerializers.FLOAT);
    private int nextStrike;
    int readyAt;

    SeaFoe(EntityType<? extends SeaFoe> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder stats(double health, double attack, double speed, double armor, double range) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.ATTACK_DAMAGE, attack)
                .add(Attributes.MOVEMENT_SPEED, speed).add(Attributes.ARMOR, armor).add(Attributes.FOLLOW_RANGE, range)
                .add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    static boolean ground(EntityType<?> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || pos.getY() > -9 || !level.getBiome(pos).is(OSSUARY_SEA)
                || level.getBrightness(LightLayer.BLOCK, pos) > 5 || !level.isEmptyBlock(pos)) return false;
        return OssuarySea.isSeabed(level.getBlockState(pos.below()));
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(MOVE, 0);
        data.define(START, 0L);
        data.define(BEARING, 0F);
    }

    @Override protected void registerGoals() {
        if (patrols()) {
            goalSelector.addGoal(0, new FloatGoal(this));
            goalSelector.addGoal(1, new MoveTowardsRestrictionGoal(this, 1));
            goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.73) {
                @Override public boolean canUse() {
                    return getTarget() == null && action() == 0 && super.canUse();
                }
                @Override public boolean canContinueToUse() {
                    return getTarget() == null && action() == 0 && super.canContinueToUse();
                }
            });
            goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        }
        targetSelector.addGoal(1, new HurtByTargetGoal(this, SeaFoe.class));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
        targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, HarborGuard.class, true));
    }

    boolean patrols() { return true; }

    public int action() { return entityData.get(MOVE); }
    public float bearing() { return entityData.get(BEARING); }
    public int elapsed() { return (int) Math.max(0, level().getGameTime() - entityData.get(START)); }

    // 只在切换动作时同步一次，客户端按世界刻播放前摇，受击时机完全由服务端确定。
    void begin(int action) {
        entityData.set(START, level().getGameTime());
        entityData.set(MOVE, action);
        getNavigation().stop();
    }

    void rest(int ticks) {
        begin(0);
        readyAt = tickCount + ticks;
    }

    boolean hostileTo(LivingEntity victim) {
        return victim != null && victim.isAlive() && victim.level() == level() && !(victim instanceof SeaFoe)
                && !victim.isSpectator() && !(victim instanceof Player player && player.isCreative())
                && (victim == getTarget() || victim instanceof Player || victim instanceof HarborGuard)
                && !isAlliedTo(victim);
    }

    boolean hit(LivingEntity victim, double factor) {
        return hostileTo(victim) && hasLineOfSight(victim) && victim.hurt(damageSources().mobAttack(this),
                (float)(getAttributeValue(Attributes.ATTACK_DAMAGE) * factor));
    }

    void face(LivingEntity target) {
        Vec3 delta = target.position().subtract(position());
        entityData.set(BEARING, (float) Mth.atan2(-delta.x, delta.z) * Mth.RAD_TO_DEG);
        holdBearing();
    }

    void holdBearing() {
        setYRot(bearing());
        setYHeadRot(bearing());
        setYBodyRot(bearing());
    }

    void pursue(LivingEntity target, double speed) {
        getLookControl().setLookAt(target, 30, 25);
        if (tickCount % 10 == 0) getNavigation().moveTo(target, speed);
    }

    boolean bite(LivingEntity target, int delay) {
        if (tickCount < nextStrike || !isWithinMeleeAttackRange(target) || !getSensing().hasLineOfSight(target)) return false;
        nextStrike = tickCount + delay;
        swing(InteractionHand.MAIN_HAND);
        return doHurtTarget(target);
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        LivingEntity target = getTarget();
        if (target != null && (!hostileTo(target) || !inRange(target))) {
            setTarget(null);
            getNavigation().stop();
            target = null;
        }
        if (isAggressive() != (target != null)) setAggressive(target != null);
        fight(target);
    }

    boolean inRange(LivingEntity target) {
        return !hasRestriction() || getRestrictCenter().closerToCenterThan(target.position(), 1.5 * getRestrictRadius() + 6);
    }

    abstract void fight(LivingEntity target);

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasRestriction()) {
            tag.putLong("SeaPost", getRestrictCenter().asLong());
            tag.putInt("SeaRadius", (int)getRestrictRadius());
        }
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("SeaPost")) restrictTo(BlockPos.of(tag.getLong("SeaPost")), tag.getInt("SeaRadius"));
    }
}
