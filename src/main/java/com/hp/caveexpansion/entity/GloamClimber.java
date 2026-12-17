package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WallClimberNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.DECAYED;
import static com.hp.caveexpansion.Caveexpansion.FOREST;
import static com.hp.caveexpansion.Caveexpansion.HUMUS;
import static com.hp.caveexpansion.Caveexpansion.LOG;
import static com.hp.caveexpansion.Caveexpansion.STIPE;

public final class GloamClimber extends Monster {
    private static final EntityDataAccessor<Direction> GRIP =
            SynchedEntityData.defineId(GloamClimber.class, EntityDataSerializers.DIRECTION);
    private static final EntityDataAccessor<Byte> STANCE =
            SynchedEntityData.defineId(GloamClimber.class, EntityDataSerializers.BYTE);
    private static final byte LOW = 0, DISPLAY = 1, LEAP = 2;
    private int nextLeap, nextGrip, perchUntil;
    private double climbTo, climbSpeed;
    private float fan, lastFan, spring, lastSpring;

    public GloamClimber(EntityType<? extends GloamClimber> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 16)
                .add(Attributes.MOVEMENT_SPEED, 0.265).add(Attributes.FOLLOW_RANGE, 15)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    private static boolean bark(BlockState block) {
        return block.is(LOG.get()) || block.is(DECAYED.get()) || block.is(STIPE.get());
    }

    public static boolean canSpawn(EntityType<GloamClimber> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || !level.isEmptyBlock(pos)
                || !level.getBiome(pos).is(FOREST) || !level.isAreaLoaded(pos, 7)
                || level.getBrightness(LightLayer.BLOCK, pos) > 9) return false;
        var floor = level.getBlockState(pos.below());
        boolean habitat = floor.is(HUMUS.get()) || floor.is(Blocks.MOSS_BLOCK) || bark(floor);
        if (!habitat) {
            for (Direction dir : Direction.Plane.HORIZONTAL) {
                if (bark(level.getBlockState(pos.relative(dir)))) {
                    habitat = true;
                    break;
                }
            }
        }
        return habitat && level.getEntitiesOfClass(GloamClimber.class, new AABB(pos).inflate(7, 5, 7)).isEmpty();
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(GRIP, Direction.DOWN);
        this.entityData.define(STANCE, LOW);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WallClimberNavigation(this, level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PounceGoal());
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.07, false));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.84));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    public Direction wall() {
        return entityData.get(GRIP);
    }

    @Override
    public boolean onClimbable() {
        return wall() != Direction.DOWN || super.onClimbable();
    }

    private void release() {
        entityData.set(GRIP, Direction.DOWN);
        nextGrip = tickCount + 24;
    }

    private boolean sturdy(Direction face) {
        BlockPos contact = blockPosition().relative(face);
        return level().getBlockState(contact).isFaceSturdy(level(), contact, face.getOpposite());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount < nextGrip || entityData.get(STANCE) == LEAP) return;
        LivingEntity victim = getTarget();
        if (isInWaterOrBubble() || isInLava()) {
            if (wall() != Direction.DOWN) release();
            return;
        }
        if (wall() == Direction.DOWN) {
            if (entityData.get(STANCE) == DISPLAY) return;
            boolean chaseUp = horizontalCollision && victim != null && victim.getY() > getY() + 0.6;
            if (victim != null && !chaseUp) return;
            if (!chaseUp && onGround() && (tickCount + getId()) % 8 != 0) return;
            for (Direction side : Direction.Plane.HORIZONTAL) {
                if ((chaseUp || bark(level().getBlockState(blockPosition().relative(side)))) && sturdy(side)) {
                    entityData.set(GRIP, side);
                    climbTo = getY() + 2.6;
                    perchUntil = tickCount + 150;
                    break;
                }
            }
            if (wall() == Direction.DOWN) return;
        }
        if (!sturdy(wall())) {
            release();
            return;
        }
        // 伏在树干上等待时不随寻路滑落。目标在高处时才继续爬升。
        if (entityData.get(STANCE) == DISPLAY) climbSpeed = 0;
        else if (victim != null) {
            if (victim.getY() > getY() + 0.6) climbSpeed = 0.16;
            else if (tickCount >= nextLeap && canSpring(victim)) climbSpeed = 0;
            else release();
        } else if (tickCount >= perchUntil) release();
        else climbSpeed = getY() < climbTo && sturdyAbove() ? 0.09 : 0;
    }

    private boolean sturdyAbove() {
        BlockPos above = blockPosition().above().relative(wall());
        return level().getBlockState(above).isFaceSturdy(level(), above, wall().getOpposite());
    }

    @Override
    public void calculateEntityAnimation(boolean flying) {
        super.calculateEntityAnimation(flying || wall() != Direction.DOWN);
    }

    @Override
    public void travel(Vec3 input) {
        Direction facing = wall();
        if (isEffectiveAi() && facing != Direction.DOWN) {
            setDeltaMovement(facing.getStepX() * 0.07, climbSpeed, facing.getStepZ() * 0.07);
            move(MoverType.SELF, getDeltaMovement());
            fallDistance = 0;
            calculateEntityAnimation(true);
        } else {
            super.travel(input);
        }
    }

    private boolean canSpring(LivingEntity victim) {
        double dy = victim.getY() - getY();
        double distance = distanceToSqr(victim);
        return distance >= 4 && distance <= 40 && dy > -4.8 && dy < 1.55 && hasLineOfSight(victim);
    }

    public float display(float partial) {
        return Mth.lerp(partial, lastFan, fan);
    }

    public float leaping(float partial) {
        return Mth.lerp(partial, lastSpring, spring);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        lastFan = fan;
        lastSpring = spring;
        byte state = entityData.get(STANCE);
        fan = Mth.clamp(fan + (state == DISPLAY ? 0.12F : -0.13F), 0, 1);
        spring = Mth.clamp(spring + (state == LEAP ? 0.28F : -0.19F), 0, 1);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.AXOLOTL_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AXOLOTL_DEATH;
    }

    private final class PounceGoal extends Goal {
        private LivingEntity prey;
        private int launchAt, recoverAt;
        private double aimX, aimY, aimZ;

        PounceGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            prey = getTarget();
            return prey != null && tickCount >= nextLeap && (onGround() || wall() != Direction.DOWN)
                    && !isInWaterOrBubble() && canSpring(prey);
        }

        @Override
        public boolean canContinueToUse() {
            return tickCount < recoverAt && prey.isAlive() && prey == getTarget() && canAttack(prey);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            getNavigation().stop();
            entityData.set(STANCE, DISPLAY);
            launchAt = tickCount + 14;
            recoverAt = launchAt + 22;
            aimX = prey.getX();
            aimY = prey.getY();
            aimZ = prey.getZ();
            playSound(SoundEvents.FOX_SNIFF, 0.85F, 0.74F);
        }

        @Override
        public void tick() {
            byte stance = entityData.get(STANCE);
            if (stance == DISPLAY) {
                getLookControl().setLookAt(prey, 45, 30);
                if (tickCount < launchAt) return;
                if (!hasLineOfSight(prey) || isInWaterOrBubble()) {
                    recoverAt = tickCount;
                    return;
                }
                // 展扇时就确定了落点，起跳后不追踪横向移动的玩家。
                release();
                entityData.set(STANCE, LEAP);
                double dy = aimY - getY();
                double flight = dy < -1 ? 7.0 : 6.6;
                setOnGround(false);
                setDeltaMovement((aimX - getX()) / flight, Mth.clamp(0.34 + dy * 0.078, -0.08, 0.49),
                        (aimZ - getZ()) / flight);
                hasImpulse = true;
                playSound(SoundEvents.FROG_LONG_JUMP, 0.68F, 1.4F);
            } else if (stance == LEAP) {
                boolean contact = getBoundingBox().inflate(0.19).intersects(prey.getBoundingBox()) && hasLineOfSight(prey);
                if (contact) {
                    swing(InteractionHand.MAIN_HAND);
                    doHurtTarget(prey);
                }
                if (contact || onGround() || horizontalCollision || isInWaterOrBubble()) {
                    entityData.set(STANCE, LOW);
                    recoverAt = tickCount + 10;
                }
            }
        }

        @Override
        public void stop() {
            entityData.set(STANCE, LOW);
            prey = null;
            nextLeap = tickCount + 60;
        }
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.32F;
    }
}
