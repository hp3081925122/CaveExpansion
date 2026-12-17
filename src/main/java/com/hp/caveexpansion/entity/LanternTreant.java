package com.hp.caveexpansion.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MoveTowardsRestrictionGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.FOREST;
import static com.hp.caveexpansion.Caveexpansion.HUMUS;

public final class LanternTreant extends Monster {
    public static final byte IDLE = 0, SLAM = 1, HOOK = 2, ROOT = 3, STAGGER = 4;
    public static final int IMPACT = 12, CAST = 13, RETRACT = 20;
    public static final byte DORMANT = 5, WAKING = 6;
    private static final double REACH = 8.5, SLAM_RANGE = 3.25;
    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(LanternTreant.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(LanternTreant.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> AIM = SynchedEntityData.defineId(LanternTreant.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> LENGTH = SynchedEntityData.defineId(LanternTreant.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> VITAL = SynchedEntityData.defineId(LanternTreant.class, EntityDataSerializers.BOOLEAN);
    private boolean configured, rooted, interrupted, hooked;
    private int nextHook, nextAction;

    public LanternTreant(EntityType<? extends LanternTreant> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 76)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.ARMOR, 5)
                .add(Attributes.MOVEMENT_SPEED, 0.215).add(Attributes.FOLLOW_RANGE, 22)
                .add(Attributes.STEP_HEIGHT, 1).add(Attributes.KNOCKBACK_RESISTANCE, 0.62)
                .add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level().isClientSide() || configured) return;
        // 仅在初次加入世界时按配置判定生机变体并应用一次基础属性，避免重载覆盖外部修改。
        if (!vital() && random.nextDouble() < TreantConfig.VITAL_CHANCE.get()) {
            entityData.set(VITAL, true);
        }
        float fraction = getHealth() / getMaxHealth();
        double maxHealth = TreantConfig.HEALTH.get() * (vital() ? TreantConfig.VITAL_HEALTH_MULTIPLIER.get() : 1.0);
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHealth);
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(TreantConfig.ATTACK.get());
        getAttribute(Attributes.ARMOR).setBaseValue(TreantConfig.ARMOR.get());
        setHealth(fraction * getMaxHealth());
        if (vital()) xpReward = 25;
        configured = true;
    }

    public boolean guardCourtyard(BlockPos post) {
        if (!TreantConfig.SPAWN.get()) return false;
        setHomeTo(post.immutable(), 13);
        setPersistenceRequired();
        begin(DORMANT);
        return true;
    }

    private void awaken() {
        if (action() != DORMANT) return;
        entityData.set(AIM, getYRot());
        begin(WAKING);
        playSound(SoundEvents.MANGROVE_ROOTS_BREAK, 1.15F, 0.65F);
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (hasHome()) output.putLong("CourtyardPost", getHomePosition().asLong());
        if (action() == DORMANT) output.putBoolean("CourtyardDormant", true);
        output.putBoolean("TreantConfigured", configured);
        output.putBoolean("TreantVital", vital());
        output.putBoolean("TreantRooted", rooted);
        output.putBoolean("TreantInterrupted", interrupted);
        output.putInt("VineDelay", Math.max(0, nextHook - tickCount));
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        configured = input.getBooleanOr("TreantConfigured", false);
        if (input.getBooleanOr("TreantVital", false)) {
            entityData.set(VITAL, true);
            xpReward = 25;
        }
        input.getLong("CourtyardPost").ifPresent(pos -> setHomeTo(BlockPos.of(pos), 13));
        if (input.getBooleanOr("CourtyardDormant", false)) begin(DORMANT);
        rooted = input.getBooleanOr("TreantRooted", false);
        interrupted = input.getBooleanOr("TreantInterrupted", false);
        nextHook = tickCount + input.getIntOr("VineDelay", 0);
    }

    public static boolean canSpawn(EntityType<LanternTreant> type, LevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        if (!TreantConfig.SPAWN.get() || level.getDifficulty() == Difficulty.PEACEFUL
                || pos.getY() > -6 || !level.getBiome(pos).is(FOREST)) return false;
        var ground = level.getBlockState(pos.below());
        if (!ground.is(HUMUS.get()) && !ground.is(Blocks.MOSS_BLOCK)) return false;
        AABB box = type.getSpawnAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        if (!level.isAreaLoaded(pos, 3) || !level.noCollision(box.inflate(0.35, 0, 0.35))
                || level.containsAnyLiquid(box)) return false;
        int footing = 0;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos foot = pos.below().relative(side);
            if (level.getBlockState(foot).isFaceSturdy(level, foot, Direction.UP)) footing++;
        }
        return footing >= 3 && level.getEntitiesOfClass(LanternTreant.class, box.inflate(22, 9, 22)).isEmpty();
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0;
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GroveGoal());
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.68));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<Player>(this, Player.class, true) {
            @Override public boolean canUse() { return action() != DORMANT && super.canUse(); }
        });
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACTION, IDLE);
        data.define(START, 0L);
        data.define(AIM, 0F);
        data.define(LENGTH, 0F);
        data.define(VITAL, false);
    }

    public byte action() { return entityData.get(ACTION); }
    public float aim() { return entityData.get(AIM); }
    public boolean vital() { return entityData.get(VITAL); }

    public float elapsed(float partial) {
        return Math.max(0, level().getGameTime() - entityData.get(START)) + partial;
    }

    public float vineLength(float time) {
        if (action() != HOOK || time < CAST) return 0;
        float length = Math.min(entityData.get(LENGTH), (time - CAST + 1) * 1.45F);
        return length * Mth.clamp((RETRACT + 7 - time) / 7, 0, 1);
    }

    private void begin(byte action) {
        entityData.set(ACTION, action);
        entityData.set(START, level().getGameTime());
    }

    private boolean enemy(LivingEntity other) {
        return other != null && other.isAlive() && other.level() == level() && canAttack(other) && !isAlliedTo(other)
                && (!(other instanceof Player p) || !p.isCreative() && !p.isSpectator());
    }

    private boolean victim(LivingEntity other) {
        return (other == getTarget() || other instanceof Player) && enemy(other) && hasLineOfSight(other);
    }

    private void slam() {
        if (!(level() instanceof ServerLevel server)) return;
        Vec3 direction = Vec3.directionFromRotation(0, aim());
        playSound(SoundEvents.MACE_SMASH_GROUND, 1.15F, 0.65F);
        playSound(SoundEvents.WOOD_BREAK, 1.2F, 0.74F);
        for (LivingEntity other : server.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SLAM_RANGE, 1, SLAM_RANGE))) {
            Vec3 delta = other.position().subtract(position());
            double distance = delta.horizontalDistance();
            if (distance > SLAM_RANGE || Math.abs(delta.y) > 1.15 || delta.dot(direction) < distance * 0.42
                    || !victim(other)) continue;
            other.hurtServer(server, damageSources().mobAttack(this), (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * TreantConfig.SLAM.get()));
        }
    }

    // 沿出藤时锁定的方向逐刻扫过，先以实体方块截短，再选最先接触的目标。
    private void hook(int time) {
        if (hooked || time < CAST || time >= RETRACT || !(level() instanceof ServerLevel server)) return;
        Vec3 start = position().add(0, 1.25, 0);
        Vec3 forward = Vec3.directionFromRotation(0, aim());
        double reach = Math.min(REACH, (time - CAST + 1) * 1.45);
        Vec3 end = start.add(forward.scale(reach));
        if (!server.isLoaded(BlockPos.containing(end))) {
            entityData.set(LENGTH, 0F);
            hooked = true;
            return;
        }
        Vec3 tip = server.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        double closest = start.distanceTo(tip);
        LivingEntity caught = null;
        for (LivingEntity other : server.getEntitiesOfClass(LivingEntity.class, new AABB(start, tip).inflate(0.29))) {
            if (!victim(other)) continue;
            AABB bounds = other.getBoundingBox().inflate(0.28);
            Vec3 point = bounds.contains(start) ? start : bounds.clip(start, tip).orElse(null);
            if (point == null || start.distanceTo(point) > closest) continue;
            closest = start.distanceTo(point);
            caught = other;
        }
        hooked = caught != null || closest < reach - 0.001;
        if (hooked) entityData.set(LENGTH, (float) closest);
        if (caught != null && caught.hurtServer(server, damageSources().mobAttack(this),
                (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * TreantConfig.VINE.get()))) {
            caught.knockback(0.32, forward.x, forward.z);
            playSound(SoundEvents.VINE_BREAK, 1, 0.78F);
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        boolean hit = super.hurtServer(level, source, amount);
        if (hit && isAlive()) awaken();
        if (hit && isAlive() && action() == ROOT && source.getEntity() instanceof LivingEntity) {
            interrupted = true;
            begin(STAGGER);
            playSound(SoundEvents.MANGROVE_ROOTS_BREAK, 1.1F, 0.6F);
        }
        return hit;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.WOOD_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.WOOD_BREAK;
    }

    private final class GroveGoal extends Goal {
        private int nextPath;

        GroveGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return action() == DORMANT || action() == WAKING || enemy(getTarget());
        }

        @Override
        public boolean canContinueToUse() {
            return action() != IDLE || canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (action() == DORMANT) {
                if (tickCount % 10 == 0 && level().getNearestPlayer(getX(), getY(), getZ(), 8,
                        p -> p instanceof Player player && enemy(player) && hasLineOfSight(player)) != null) awaken();
                return;
            }
            if (action() != IDLE) {
                advance();
                return;
            }
            if (!enemy(target)) return;
            getLookControl().setLookAt(target, 32, 25);
            Vec3 offset = target.position().subtract(position());
            double range = offset.horizontalDistance();
            if (tickCount >= nextAction && onGround() && !isInWater() && hasLineOfSight(target)) {
                byte choice = IDLE;
                if (!rooted && getHealth() <= getMaxHealth() * 0.5F && TreantConfig.HEAL.get() > 0) {
                    choice = ROOT;
                } else if (range <= 2.9 && Math.abs(offset.y) < 1.15) {
                    choice = SLAM;
                } else if (range > 2.9 && range <= REACH && tickCount >= nextHook
                        && target.getBoundingBox().inflate(0.25).contains(target.position().add(0, 1.25 - offset.y, 0))) {
                    choice = HOOK;
                }
                if (choice != IDLE) {
                    getNavigation().stop();
                    entityData.set(AIM, range < 0.01 ? getYRot() : (float) Mth.atan2(-offset.x, offset.z) * Mth.RAD_TO_DEG);
                    if (choice == ROOT) rooted = true;
                    if (choice == HOOK) {
                        hooked = false;
                        entityData.set(LENGTH, (float) REACH);
                    }
                    begin(choice);
                    playSound(choice == ROOT ? SoundEvents.ROOTED_DIRT_PLACE : choice == SLAM
                            ? SoundEvents.WOOD_PLACE : SoundEvents.AZALEA_LEAVES_BREAK, 1.2F, 0.62F);
                    advance();
                    return;
                }
            }
            if (tickCount >= nextPath) {
                getNavigation().moveTo(target, 1.0);
                nextPath = tickCount + 10;
            }
        }

        private void advance() {
            setYRot(aim());
            setYBodyRot(aim());
            setYHeadRot(aim());
            int time = (int) elapsed(0);
            switch (action()) {
                case WAKING -> {
                    if (time >= 22) finish(6);
                }
                case SLAM -> {
                    if (time == IMPACT - 3) playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.05F, 0.58F);
                    if (time == IMPACT && onGround()) slam();
                    if (time >= 24) finish(7);
                }
                case HOOK -> {
                    if (time == CAST) playSound(SoundEvents.MANGROVE_ROOTS_BREAK, 1.15F, 1.3F);
                    if (time == RETRACT) playSound(SoundEvents.LEAD_BREAK, 0.9F, 0.72F);
                    hook(time);
                    if (time >= 28) finish(6);
                }
                case ROOT -> {
                    if (!onGround() || isInWater()) {
                        finish(12);
                        return;
                    }
                    if (time == 22 || time == 32 || time == 42) {
                        heal((float) (getMaxHealth() * TreantConfig.HEAL.get() / 3));
                        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.15F, 0.5F + time * 0.02F);
                    }
                    if (time >= 51) finish(10);
                }
                case STAGGER -> {
                    if (time >= 30) finish(5);
                }
            }
        }

        private void finish(int delay) {
            if (action() == HOOK) nextHook = tickCount + TreantConfig.COOLDOWN.get();
            begin(IDLE);
            nextAction = tickCount + delay;
            nextPath = tickCount;
        }

        @Override
        public void stop() {
            getNavigation().stop();
            if (action() != IDLE && action() != DORMANT) finish(10);
        }
    }
}
