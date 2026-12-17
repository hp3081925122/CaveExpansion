package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Iterator;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class RotwoodBeetle extends Monster {
    public static final byte IDLE = 0, GNAW = 1, BRACE = 2, RUSH = 3, STUN = 4, REST = 5;
    public static final byte CLAMP = 6, SPIN = 7, ROOT = 8;
    public static final int WINDUP = 22, STAGGER = 34, BITE_TICKS = 13;
    public static final int SNAP = 15, WHIRL = 19, SPLIT = 22, ROOT_INTERVAL = 3, ROOT_COUNT = 5;
    public static final float JAW_REACH = 3.6F, JAW_ANGLE = 43, SPIN_REACH = 3.4F,
            ROOT_GAP = 1.8F, ROOT_RADIUS = 1.27F;
    private static final byte BITE_EVENT = 4;
    private static final EntityDataAccessor<Byte> ACTION =
            SynchedEntityData.defineId(RotwoodBeetle.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(RotwoodBeetle.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> AIM =
            SynchedEntityData.defineId(RotwoodBeetle.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Byte> ROOTS =
            SynchedEntityData.defineId(RotwoodBeetle.class, EntityDataSerializers.BYTE);
    private boolean configured, spinNext;
    private int nextCharge, nextSpecial, phaseEnd, biteTicks;
    private Vec3 heading = Vec3.ZERO;

    public RotwoodBeetle(EntityType<? extends RotwoodBeetle> type, Level level) {
        super(type, level);
        setMaxUpStep(0.7F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 60)
                .add(Attributes.ATTACK_DAMAGE, 7).add(Attributes.MOVEMENT_SPEED, 0.235)
                .add(Attributes.FOLLOW_RANGE, 20).add(Attributes.KNOCKBACK_RESISTANCE, 0.58)
                .add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (level().isClientSide || configured) return;
        float fraction = getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(RotwoodConfig.HEALTH.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(RotwoodConfig.ATTACK.get());
        setHealth(fraction * getMaxHealth());
        configured = true;
    }

    public boolean guardLumberyard(BlockPos post) {
        if (!RotwoodConfig.NATURAL_SPAWN.get()) return false;
        restrictTo(post.immutable(), 11);
        setPersistenceRequired();
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasRestriction()) tag.putLong("LumberyardPost", getRestrictCenter().asLong());
        tag.putBoolean("RotwoodConfigured", configured);
        // 只供掉落表检查击杀瞬间的状态，读档不恢复临时僵直。
        if (action() == STUN) tag.putBoolean("RotwoodStunned", true);
        tag.putInt("ChargeCooldown", Math.max(0, nextCharge - tickCount));
        tag.putInt("SpecialCooldown", Math.max(0, nextSpecial - tickCount));
        tag.putBoolean("SpinNext", spinNext);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        configured = tag.getBoolean("RotwoodConfigured");
        if (tag.contains("LumberyardPost")) restrictTo(BlockPos.of(tag.getLong("LumberyardPost")), 11);
        nextCharge = tickCount + tag.getInt("ChargeCooldown");
        nextSpecial = tickCount + tag.getInt("SpecialCooldown");
        spinNext = tag.getBoolean("SpinNext");
    }

    public static boolean canSpawn(EntityType<RotwoodBeetle> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        if (!RotwoodConfig.NATURAL_SPAWN.get() || level.getDifficulty() == Difficulty.PEACEFUL
                || pos.getY() > -6 || !level.getBiome(pos).is(FOREST) || !level.isAreaLoaded(pos, 3)) return false;
        var floor = level.getBlockState(pos.below());
        if (!floor.is(HUMUS.get()) && !floor.is(DECAYED.get()) && !floor.is(Blocks.MOSS_BLOCK)) return false;
        AABB box = type.getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (!level.noCollision(box)) return false;
        // 两侧以上有支撑，避免在孤立桩尖和陡坎上生成。
        int footing = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos adjacent = pos.below().relative(side);
            var support = level.getBlockState(adjacent);
            if (support.is(BANK.get()) || support.isFaceSturdy(level, adjacent, Direction.UP)) footing++;
        }
        return footing >= 2 && level.getEntitiesOfClass(RotwoodBeetle.class, box.inflate(16, 7, 16)).isEmpty();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ChargeGoal());
        goalSelector.addGoal(1, new SpecialGoal());
        goalSelector.addGoal(2, new BiteGoal());
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(3, new FeedGoal());
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.76));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ACTION, IDLE);
        this.entityData.define(START, 0L);
        this.entityData.define(AIM, 0F);
        this.entityData.define(ROOTS, (byte) 0);
    }

    public byte action() {
        return entityData.get(ACTION);
    }

    public float animationTime(float partial) {
        return action() == IDLE ? 0 : Math.max(0, level().getGameTime() - entityData.get(START)) + partial;
    }

    public Vec3 attackDirection() {
        return Vec3.directionFromRotation(0, entityData.get(AIM));
    }

    public int rootCount() {
        return entityData.get(ROOTS);
    }

    private void begin(byte state) {
        entityData.set(START, level().getGameTime());
        entityData.set(ACTION, state);
    }

    private void lockAim(LivingEntity target) {
        getNavigation().stop();
        Vec3 delta = target.position().subtract(position());
        entityData.set(AIM, delta.horizontalDistanceSqr() < 0.001 ? getYRot()
                : (float) Mth.atan2(-delta.x, delta.z) * Mth.RAD_TO_DEG);
        heading = attackDirection();
        face(heading);
    }

    public float biteTime(float partial) {
        return biteTicks <= 0 ? 0 : BITE_TICKS - biteTicks + partial;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (action() != IDLE) biteTicks = 0;
            else if (biteTicks > 0) biteTicks--;
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == BITE_EVENT) biteTicks = BITE_TICKS;
        else super.handleEntityEvent(event);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        Vec3 origin = source.getSourcePosition();
        if (!level().isClientSide && action() != STUN && action() != SPIN && origin != null && source.getEntity() != null
                && !source.is(DamageTypeTags.BYPASSES_ARMOR)) {
            Vec3 incoming = origin.subtract(position()).with(Direction.Axis.Y, 0).normalize();
            if (incoming.dot(Vec3.directionFromRotation(0, yBodyRot)) >= 0.5) {
                amount *= 1.0F - RotwoodConfig.REDUCTION.get().floatValue();
            }
        }
        return super.hurt(source, amount);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SHULKER_HURT_CLOSED;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SHULKER_DEATH;
    }

    private void face(Vec3 direction) {
        float yaw = (float) Mth.atan2(-direction.x, direction.z) * Mth.RAD_TO_DEG;
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    private void recover(boolean wall, boolean hitTarget) {
        begin(wall ? STUN : REST);
        phaseEnd = tickCount + (wall ? STAGGER : 14);
        setDeltaMovement(0, getDeltaMovement().y, 0);
        if (wall) playSound(SoundEvents.WOOD_BREAK, 1, 0.7F);
        else if (hitTarget) playSound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.72F, 0.8F);
        else playSound(SoundEvents.WOOD_FALL, 1, 0.7F);
    }

    @Override
    public void travel(Vec3 input) {
        if (!isEffectiveAi() || action() < BRACE) {
            super.travel(input);
            return;
        }
        face(heading);
        boolean rush = action() == RUSH;
        double speed = rush ? 0.78 : 0;
        setDeltaMovement(heading.x * speed, getDeltaMovement().y, heading.z * speed);
        // 保留原版扫掠碰撞、台阶和重力，只检查本刻实际走到的位置。
        super.travel(Vec3.ZERO);
        if (!rush) return;
        if (horizontalCollision) {
            recover(true, false);
            return;
        }
        AABB front = getBoundingBox().expandTowards(heading.scale(0.38));
        for (LivingEntity victim : level().getEntitiesOfClass(LivingEntity.class, front)) {
            if (victim != getTarget() && !(victim instanceof Player)) continue;
            if (!victim.isAlive() || !canAttack(victim) || isAlliedTo(victim) || !hasLineOfSight(victim)
                    || victim.position().subtract(position()).dot(heading) < 0) continue;
            float damage = (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * RotwoodConfig.CHARGE.get());
            // 首次接触即收势掀挑，沿用原版受击击退及其抗性计算。
            recover(false, true);
            victim.hurt(damageSources().mobAttack(this), damage);
            break;
        }
    }

    private final class SpecialGoal extends Goal {
        private final Set<UUID> hit = new HashSet<>();
        private byte move;

        SpecialGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (tickCount < nextSpecial || !onGround() || isInWaterOrBubble() || target == null
                    || !target.isAlive() || !canAttack(target) || Math.abs(target.getY() - getY()) > 1.25) return false;
            double range = target.position().subtract(position()).horizontalDistance();
            if (range > ROOT_COUNT * ROOT_GAP + ROOT_RADIUS || !hasLineOfSight(target)) return false;
            if (range <= SPIN_REACH) move = spinNext ? SPIN : CLAMP;
            else move = range <= JAW_REACH ? CLAMP : ROOT;
            return true;
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            if (target == null) return;
            lockAim(target);
            if (move == ROOT) {
                int count = RotwoodPulse.countRoots(RotwoodBeetle.this, heading);
                if (count == 0) return;
                entityData.set(ROOTS, (byte) count);
            } else spinNext = move == CLAMP;
            begin(move);
            phaseEnd = tickCount + (move == CLAMP ? SNAP + 15 : move == SPIN ? WHIRL + 18
                    : SPLIT + (rootCount() - 1) * ROOT_INTERVAL + 14);
            playSound(move == ROOT ? SoundEvents.ROOTED_DIRT_BREAK : move == SPIN
                    ? SoundEvents.AXE_STRIP : SoundEvents.BRUSH_GENERIC, 1.15F, 0.62F);
        }

        @Override
        public boolean canContinueToUse() {
            return action() == move && tickCount < phaseEnd && !isInWaterOrBubble() && fallDistance < 0.7F;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (!canContinueToUse()) return;
            int time = (int) animationTime(0);
            int strike = move == CLAMP ? SNAP : move == SPIN ? WHIRL : SPLIT;
            if (time == strike - 3) playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 0.88F, move == SPIN ? 0.6F : 0.93F);
            int elapsed = time - strike;
            if (elapsed < 0 || (move != ROOT && elapsed != 0)
                    || move == ROOT && (elapsed % ROOT_INTERVAL != 0 || elapsed >= rootCount() * ROOT_INTERVAL)) return;
            if (elapsed == 0) {
                if (move == CLAMP) playSound(ForestSounds.BEETLE_CLAMP.get(), 1.1F, 0.86F);
                else playSound(move == ROOT ? SoundEvents.WARDEN_ATTACK_IMPACT : SoundEvents.SHIELD_BLOCK, 1.1F, 0.69F);
            }
            playSound(move == ROOT ? SoundEvents.WOOD_BREAK : SoundEvents.BAMBOO_WOOD_BREAK, 0.86F, 0.77F + elapsed * 0.045F);
            Vec3 center = move == ROOT ? position().add(heading.scale((1 + elapsed / ROOT_INTERVAL) * ROOT_GAP)) : position();
            float radius = move == ROOT ? ROOT_RADIUS : move == SPIN ? SPIN_REACH : JAW_REACH;
            double multiplier = (move == ROOT ? RotwoodConfig.ROOT : move == SPIN ? RotwoodConfig.SPIN : RotwoodConfig.CLAMP).get();
            for (var victim : level().getEntitiesOfClass(LivingEntity.class, new AABB(BlockPos.containing(center)).inflate(radius, 2, radius))) {
                if ((victim != getTarget() && !(victim instanceof Player)) || !victim.isAlive()
                        || hit.contains(victim.getUUID()) || !canAttack(victim) || isAlliedTo(victim)) continue;
                Vec3 delta = victim.position().subtract(center);
                if (delta.y < -1 || delta.y > 1.6 || delta.horizontalDistanceSqr() > radius * radius
                        || move == CLAMP && delta.dot(heading) < delta.horizontalDistance() * Mth.cos(JAW_ANGLE * Mth.DEG_TO_RAD)
                        || !hasLineOfSight(victim)) continue;
                hit.add(victim.getUUID());
                victim.hurt(damageSources().mobAttack(RotwoodBeetle.this),
                        (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier));
            }
        }

        @Override
        public void stop() {
            hit.clear();
            if (action() == move) {
                begin(IDLE);
                nextSpecial = tickCount + RotwoodConfig.SPECIAL.get();
                nextCharge = Math.max(nextCharge, tickCount + 16);
            } else nextSpecial = tickCount + 20;
        }
    }

    private final class BiteGoal extends MeleeAttackGoal {
        private int strikeDelay;

        BiteGoal() {
            super(RotwoodBeetle.this, 1.02, false);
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
            if (strikeDelay > 0 && --strikeDelay == 0 && action() == IDLE
                    && canAttack(target) && getSensing().hasLineOfSight(target)
                    && getBoundingBox().inflate(1.0684, 0, 1.0684).intersects(target.getBoundingBox())) {
                // 在前扑钳合猛掀的爆发刻结算伤害，保持原版伤害属性与击退抗性。
                doHurtTarget(target);
                playSound(ForestSounds.BEETLE_CLAMP.get(), 0.85F, 1);
            }
        }

        @Override
        protected void checkAndPerformAttack(LivingEntity target, double distToEnemySqr) {
            if (strikeDelay <= 0 && distToEnemySqr <= getAttackReachSqr(target) && isTimeToAttack()) {
                resetAttackCooldown();
                strikeDelay = 5;
                level().broadcastEntityEvent(RotwoodBeetle.this, BITE_EVENT);
                playSound(SoundEvents.BRUSH_GENERIC, 0.65F, 0.75F);
            }
        }
    }

    private final class ChargeGoal extends Goal {
        ChargeGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            LivingEntity target = getTarget();
            if (tickCount < nextCharge || target == null || !target.isAlive() || !onGround()
                    || isInWaterOrBubble() || Math.abs(target.getY() - getY()) > 1.25) return false;
            double distance = distanceToSqr(target);
            return distance >= 16 && distance <= 100 && hasLineOfSight(target);
        }

        @Override
        public void start() {
            LivingEntity target = getTarget();
            if (target == null || !target.isAlive()) return;
            lockAim(target);
            begin(BRACE);
            phaseEnd = tickCount + WINDUP;
            playSound(ForestSounds.BEETLE_BRACE.get(), 0.85F, 1);
        }

        @Override
        public boolean canContinueToUse() {
            return action() == BRACE || action() == RUSH || (action() == STUN || action() == REST) && tickCount < phaseEnd;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (action() == BRACE) {
                LivingEntity target = getTarget();
                if (target == null || !target.isAlive() || !canAttack(target) || isInWaterOrBubble()) {
                    recover(false, false);
                } else if (tickCount >= phaseEnd) {
                    begin(RUSH);
                    phaseEnd = tickCount + 14;
                    playSound(ForestSounds.BEETLE_RUSH.get(), 0.9F, 1);
                }
            } else if (action() == RUSH && (tickCount >= phaseEnd || isInWaterOrBubble()
                    || !level().isAreaLoaded(blockPosition(), 3) || fallDistance > 0.7F)) {
                recover(false, false);
            }
        }

        @Override
        public void stop() {
            begin(IDLE);
            nextCharge = tickCount + RotwoodConfig.COOLDOWN.get();
            nextSpecial = Math.max(nextSpecial, tickCount + 18);
        }
    }

    private final class FeedGoal extends Goal {
        private Iterator<BlockPos> search;
        private BlockPos log;
        private Path route;
        private int retry, deadline, bites;

        FeedGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override
        public boolean canUse() {
            if (getTarget() != null || tickCount < retry || !onGround()) return false;
            if (search == null) search = BlockPos.withinManhattan(blockPosition(), 7, 1, 7).iterator();
            // 每次最多查 36 格，最多尝试一次寻路，优先处理近处的腐木。
            for (int i = 0; i < 36 && search.hasNext(); i++) {
                BlockPos pos = search.next();
                if (!isWithinRestriction(pos) || !level().isLoaded(pos) || !level().getBlockState(pos).is(DECAYED.get())) continue;
                log = pos.immutable();
                route = null;
                if (clearApproach()) return true;
                // 按树干侧面寻找落脚点，避免地面导航改用树顶。寻路区域另留八格边界。
                if (!level().isAreaLoaded(blockPosition(), 20)) return false;
                route = getNavigation().createPath(log, 2, 12);
                return route != null && route.canReach();
            }
            if (!search.hasNext()) {
                search = null;
                retry = tickCount + 90 + random.nextInt(80);
            }
            return false;
        }

        private boolean clearApproach() {
            Vec3 center = log.getCenter();
            if (getEyePosition().distanceToSqr(center) > 12.25) return false;
            var hit = level().clip(new ClipContext(getEyePosition(), center, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, RotwoodBeetle.this));
            return hit.getType() == HitResult.Type.BLOCK && hit.getBlockPos().equals(log);
        }

        @Override
        public void start() {
            search = null;
            deadline = tickCount + 140;
            bites = 0;
            if (route != null) getNavigation().moveTo(route, 0.88);
        }

        @Override
        public boolean canContinueToUse() {
            return tickCount < deadline && getTarget() == null && level().isLoaded(log)
                    && level().getBlockState(log).is(DECAYED.get()) && (!getNavigation().isDone() || clearApproach());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (getTarget() != null || !level().isLoaded(log) || !level().getBlockState(log).is(DECAYED.get())) return;
            Vec3 center = log.getCenter();
            getLookControl().setLookAt(center);
            if (!clearApproach()) return;
            getNavigation().stop();
            // 宽体寻路允许提前结束最后一格，沿可见方向走完余程再咬合。
            if (getEyePosition().distanceToSqr(center) > 3.61) {
                if (action() == GNAW) entityData.set(ACTION, IDLE);
                getMoveControl().setWantedPosition(center.x, getY(), center.z, 0.8);
                return;
            }
            Vec3 toward = center.subtract(position());
            if (toward.horizontalDistanceSqr() > 0.01) face(toward);
            if (action() != GNAW) {
                begin(GNAW);
                deadline = tickCount + 64;
            }
            if (++bites % 16 == 9 && level() instanceof ServerLevel server) {
                Vec3 chip = center.add(getEyePosition().subtract(center).normalize().scale(0.53));
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level().getBlockState(log)).setPos(log),
                        chip.x, chip.y, chip.z, 5, 0.12, 0.09, 0.12, 0.05);
                playSound(SoundEvents.WOOD_HIT, 0.78F, 0.65F + random.nextFloat() * 0.16F);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            if (action() == GNAW) entityData.set(ACTION, IDLE);
            route = null;
            retry = tickCount + (bites > 0 ? 180 : 35);
        }
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.69F;
    }

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }
}
