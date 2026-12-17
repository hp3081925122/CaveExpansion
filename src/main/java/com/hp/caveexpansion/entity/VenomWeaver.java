package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import java.util.Iterator;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.FOREST;

public final class VenomWeaver extends Monster {
    public static final int SILK_AT = 11, VENOM_AT = 29;
    private static final EntityDataAccessor<Optional<BlockPos>> ANCHOR =
            SynchedEntityData.defineId(VenomWeaver.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Long> START =
            SynchedEntityData.defineId(VenomWeaver.class, EntityDataSerializers.LONG);
    private boolean configured;
    private Iterator<BlockPos.MutableBlockPos> search;
    private BlockPos origin;
    private int nextSearch, nextAttack, stalled;
    private double lastDistance;
    private float roll, lastRoll;

    public VenomWeaver(EntityType<? extends VenomWeaver> type, Level level) {
        super(type, level);
        xpReward = 15;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 56)
                .add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.26).add(Attributes.FOLLOW_RANGE, 56)
                .add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    @Override
    public boolean causeFallDamage(float distance, float multiplier, DamageSource source) {
        return super.causeFallDamage(distance, multiplier * 0.3F, source);
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (level().isClientSide || configured) return;
        float fraction = getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(VenomWeaverConfig.HEALTH.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(VenomWeaverConfig.ATTACK.get());
        setHealth(fraction * getMaxHealth());
        configured = true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("WeaverConfigured", configured);
        if (anchor() != null) tag.putLong("WeaverAnchor", anchor().asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        configured = tag.getBoolean("WeaverConfigured");
        if (tag.contains("WeaverAnchor")) entityData.set(ANCHOR, Optional.of(BlockPos.of(tag.getLong("WeaverAnchor"))));
    }

    private static boolean isBranch(LevelReader level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS);
    }

    private static BlockPos branchAbove(LevelReader level, BlockPos start, int height) {
        var cursor = start.mutable();
        for (int up = 1; up <= height; up++) {
            cursor.move(Direction.UP);
            if (level.isEmptyBlock(cursor)) continue;
            return up >= 2 && isBranch(level, cursor) ? cursor.immutable() : null;
        }
        return null;
    }

    public static boolean canSpawn(EntityType<VenomWeaver> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        // 只将自然生成尝试减半，保留刷怪表中其他生物的抽取概率。
        if (reason == MobSpawnType.NATURAL && random.nextBoolean()) return false;
        if (!VenomWeaverConfig.SPAWN.get() || level.getDifficulty() == Difficulty.PEACEFUL
                || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.below(2))
                || branchAbove(level, pos, 7) == null || !level.getBiome(pos).is(FOREST)
                || !level.isAreaLoaded(pos, 2)) return false;
        AABB box = type.getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return level.noCollision(box) && !level.containsAnyLiquid(box)
                && level.getEntitiesOfClass(VenomWeaver.class, box.inflate(24, 28, 24)).isEmpty();
    }

    @Override public int getMaxSpawnClusterSize() { return 1; }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ANCHOR, Optional.empty());
        this.entityData.define(START, -1L);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override public boolean canUse() {
                return anchor() == null && getTarget() == null && super.canUse();
            }
        });
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public BlockPos anchor() {
        return entityData.get(ANCHOR).orElse(null);
    }

    public float hanging(float partial) {
        return Mth.lerp(partial, lastRoll, roll);
    }

    public float attackTime(float partial) {
        long start = entityData.get(START);
        return start < 0 ? -1 : level().getGameTime() - start + partial;
    }

    private Vec3 perch(BlockPos branch) {
        return Vec3.atBottomCenterOf(branch).add(0, -getBbHeight() - 0.02, 0);
    }

    // 逐圈分批找树，每次只读已加载的四列，挂点须能容下整只蜘蛛。
    private void findBranch() {
        if (search == null || distanceToSqr(origin.getCenter()) > 9) {
            origin = blockPosition();
            search = BlockPos.spiralAround(origin, 6, Direction.EAST, Direction.SOUTH).iterator();
        }
        nextSearch = tickCount + 3;
        for (int i = 0; i < 4 && search.hasNext(); i++) {
            BlockPos column = search.next();
            if (!level().isAreaLoaded(column, 2)) continue;
            BlockPos branch = branchAbove(level(), column, 52);
            if (branch == null || branch.getY() < getY() + getBbHeight()) continue;
            Vec3 end = perch(branch);
            if (!level().noCollision(this, getType().getAABB(end.x, end.y, end.z))) continue;
            if (level().clip(new ClipContext(getEyePosition(), end.add(0, 0.6, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS) continue;
            entityData.set(ANCHOR, Optional.of(branch));
            getNavigation().stop();
            lastDistance = Double.MAX_VALUE;
            stalled = 0;
            search = null;
            return;
        }
        if (!search.hasNext()) {
            search = null;
            nextSearch = tickCount + 80;
        }
    }

    private void detach() {
        entityData.set(ANCHOR, Optional.empty());
        entityData.set(START, -1L);
        setDeltaMovement(Vec3.ZERO);
        nextSearch = tickCount + 60;
        nextAttack = tickCount + 20;
    }

    private boolean climb(BlockPos branch) {
        if (isPassenger() || distanceToSqr(branch.getCenter()) > 56 * 56
                || !level().isLoaded(branch) || !isBranch(level(), branch)) {
            detach();
            return false;
        }
        Vec3 delta = perch(branch).subtract(position());
        double distance = delta.length();
        if (distance < 0.04) {
            setDeltaMovement(Vec3.ZERO);
            return true;
        }
        stalled = distance < lastDistance - 0.01 ? 0 : stalled + 1;
        lastDistance = distance;
        if (stalled > 10) detach();
        else setDeltaMovement(distance < 0.55 ? delta : delta.scale(0.55 / distance));
        return false;
    }

    @Override
    public void travel(Vec3 input) {
        if (isEffectiveAi() && anchor() != null && isAlive()) {
            move(MoverType.SELF, getDeltaMovement());
            fallDistance = 0;
            calculateEntityAnimation(true);
        } else super.travel(input);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (anchor() == null && !isPassenger() && tickCount >= nextSearch && entityData.get(START) < 0) findBranch();
        if (anchor() != null && !climb(anchor())) {
            entityData.set(START, -1L);
            return;
        }
        LivingEntity target = getTarget();
        if (target == null || !target.isAlive() || !canAttack(target) || isAlliedTo(target)
                || target instanceof Player player && (player.isCreative() || player.isSpectator())
                || distanceToSqr(target) > 56 * 56 || !hasLineOfSight(target)) {
            if (entityData.get(START) >= 0) {
                entityData.set(START, -1L);
                nextAttack = tickCount + 20;
            }
            return;
        }
        getNavigation().stop();
        lookAt(target, 24, 24);
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
        getLookControl().setLookAt(target, 24, 24);
        if (tickCount < nextAttack) return;
        if (entityData.get(START) < 0) {
            entityData.set(START, level().getGameTime());
            playSound(SoundEvents.SPIDER_AMBIENT, 1, 0.68F);
        }
        int time = (int)attackTime(0);
        if (time == SILK_AT || time == VENOM_AT) {
            boolean venom = time == VENOM_AT;
            var spit = new WeaverSpit(this, venom);
            spit.shoot(target.getX() - getX(), target.getY(0.55) - spit.getY(), target.getZ() - getZ(),
                    venom ? 1.45F : 1.6F, 0.2F);
            level().addFreshEntity(spit);
            playSound(venom ? SoundEvents.SLIME_ATTACK : SoundEvents.LLAMA_SPIT, 1, venom ? 0.75F : 1.35F);
        }
        if (time >= VENOM_AT + 7) {
            entityData.set(START, -1L);
            nextAttack = tickCount + VenomWeaverConfig.RECOVERY.get();
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        lastRoll = roll;
        boolean near = anchor() != null && isAlive() && position().distanceToSqr(perch(anchor())) < 6.25;
        roll = Mth.clamp(roll + (near ? 0.16F : -0.20F), 0, 1);
    }

    @Override public boolean canBeAffected(MobEffectInstance effect) {
        return effect.getEffect() != MobEffects.POISON && super.canBeAffected(effect);
    }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.SPIDER_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.SPIDER_DEATH; }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.6F;
    }

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }
}
