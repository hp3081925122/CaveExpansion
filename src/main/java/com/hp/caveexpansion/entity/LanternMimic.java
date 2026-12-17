package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.FOREST;
import static com.hp.caveexpansion.Caveexpansion.FRUIT;
import static com.hp.caveexpansion.Caveexpansion.GILLS;
import static com.hp.caveexpansion.Caveexpansion.LEAVES;

public final class LanternMimic extends Monster {
    private static final EntityDataAccessor<Byte> MODE =
            SynchedEntityData.defineId(LanternMimic.class, EntityDataSerializers.BYTE);
    private static final byte CLOSED = 0, FLARE = 1, DIVE = 2, FLY = 3;
    private BlockPos roost;
    private Vec3 strike, patrol;
    private int changeAt, lookAgain, huntAgain, returnUntil;
    private float open, oldOpen, flutter, oldFlutter, dive, oldDive;

    public LanternMimic(EntityType<? extends LanternMimic> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 10)
                .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 14)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    private static boolean support(BlockState state) {
        return state.is(FRUIT.get()) || state.is(LEAVES.get()) || state.is(GILLS.get());
    }

    private static BlockPos overhead(LevelReader level, BlockPos feet) {
        for (int above = 1; above <= 5; above++) {
            BlockPos pos = feet.above(above);
            var state = level.getBlockState(pos);
            if (support(state)) return pos;
            if (!state.isAir()) break;
        }
        return null;
    }

    public static boolean canSpawn(EntityType<LanternMimic> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.isEmptyBlock(pos)
                && level.isEmptyBlock(pos.below()) && level.getBiome(pos).is(FOREST)
                && level.getBrightness(LightLayer.BLOCK, pos) >= 5 && overhead(level, pos) != null
                && level.isAreaLoaded(pos, 10)
                && level.getEntitiesOfClass(LanternMimic.class, new AABB(pos).inflate(10, 8, 10)).isEmpty();
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        // 允许在发光菌褶和真果串旁栖息，避免怪物的避光权重排除这些天然挂点。
        return 0;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(MODE, FLY);
    }

    public boolean disguised() {
        return entityData.get(MODE) == CLOSED;
    }

    public float opened(float partial) {
        return Mth.lerp(partial, oldOpen, open);
    }

    public float wingBeat(float partial) {
        return Mth.lerp(partial, oldFlutter, flutter);
    }

    public float diving(float partial) {
        return Mth.lerp(partial, oldDive, dive);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        oldOpen = open;
        oldFlutter = flutter;
        oldDive = dive;
        byte state = entityData.get(MODE);
        open = Mth.clamp(open + (state == CLOSED ? -0.12F : 0.13F), 0, 1);
        flutter = Mth.clamp(flutter + (state == DIVE || state == FLY ? 0.24F : -0.22F), 0, 1);
        dive = Mth.clamp(dive + (state == DIVE ? 0.34F : -0.26F), 0, 1);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (isInWaterOrBubble() || isInLava()) {
            if (entityData.get(MODE) != FLY) retreat();
            setDeltaMovement(0, 0.18, 0);
            return;
        }
        byte mode = entityData.get(MODE);
        if (mode == FLARE || mode == DIVE) {
            attack(mode);
            return;
        }
        if (roost != null && (!level().isLoaded(roost) || !support(level().getBlockState(roost))
                || !level().isEmptyBlock(roost.below()) || distanceToSqr(roost.getCenter()) > 400)) {
            roost = null;
            entityData.set(MODE, FLY);
        }
        seekCover();
        if (tickCount < huntAgain || (tickCount + getId()) % 6 != 0) return;
        Player visitor = level().getNearestPlayer(getX(), getY(), getZ(), 14, this::notices);
        if (visitor == null) return;
        setTarget(visitor);
        if (getTarget() != visitor) return;
        entityData.set(MODE, FLARE);
        changeAt = tickCount + 12;
        setDeltaMovement(Vec3.ZERO);
        playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.85F, 1.6F);
    }

    private boolean notices(Entity other) {
        if (!(other instanceof Player player) || !vulnerable(player)) return false;
        double radius = player.isHolding(FRUIT.get().asItem()) ? 14 : player.isSteppingCarefully() ? 2.5 : 8;
        return distanceToSqr(player) <= radius * radius && hasLineOfSight(player);
    }

    private boolean vulnerable(Player player) {
        return player.isAlive() && player.level() == level() && !player.isCreative() && !player.isSpectator()
                && !player.isInvisible() && canAttack(player) && !isAlliedTo(player);
    }

    private void attack(byte mode) {
        if (!(getTarget() instanceof Player prey) || !vulnerable(prey)
                || distanceToSqr(prey) > 256 || !hasLineOfSight(prey)) {
            retreat();
            return;
        }
        if (mode == FLARE) {
            setDeltaMovement(Vec3.ZERO);
            face(prey.position().subtract(position()));
            if (tickCount < changeAt) return;
            strike = prey.getEyePosition().add(0, -0.92, 0);
            entityData.set(MODE, DIVE);
            changeAt = tickCount + 38;
            playSound(SoundEvents.BEE_STING, 0.65F, 1.3F);
        }
        // 只向展翅结束时的位置飞一次，接触目标才结算伤害，扑空也要返回。
        Vec3 to = strike.subtract(position());
        boolean bite = getBoundingBox().inflate(0.16).intersects(prey.getBoundingBox());
        if (bite) {
            swing(InteractionHand.MAIN_HAND);
            doHurtTarget(prey);
        }
        if (bite || to.lengthSqr() < 0.075 || tickCount >= changeAt || horizontalCollision || verticalCollision) {
            retreat();
            return;
        }
        fly(to, 0.46);
    }

    private void retreat() {
        setTarget(null);
        entityData.set(MODE, FLY);
        huntAgain = tickCount + 110;
        returnUntil = tickCount + 116;
        strike = null;
        patrol = null;
        setDeltaMovement(0, 0.14, 0);
    }

    private void seekCover() {
        if (roost == null && tickCount >= lookAgain && level().isAreaLoaded(blockPosition(), 4)) {
            roost = overhead(level(), blockPosition());
            if (roost == null) {
                roost = BlockPos.findClosestMatch(blockPosition(), 3, 4, p -> p.getY() > getY()
                        && support(level().getBlockState(p)) && level().isEmptyBlock(p.below()))
                        .map(BlockPos::immutable).orElse(null);
            }
            lookAgain = tickCount + 64;
            returnUntil = tickCount + 90;
        }
        if (roost != null) {
            Vec3 rest = Vec3.atBottomCenterOf(roost).add(0, -getBbHeight(), 0);
            if (distanceToSqr(rest) < 0.009) {
                if (!disguised()) setPos(rest);
                setDeltaMovement(Vec3.ZERO);
                entityData.set(MODE, CLOSED);
                return;
            }
            entityData.set(MODE, FLY);
            if (tickCount < returnUntil) {
                fly(rest.subtract(position()), 0.19);
                return;
            }
            roost = null;
            lookAgain = tickCount + 40;
        }
        if (patrol == null || distanceToSqr(patrol) < 0.16 || horizontalCollision || verticalCollision
                || (tickCount + getId()) % 44 == 0) {
            patrol = position().add(random.nextDouble() * 5 - 2.5, onGround() ? 1.55 : random.nextDouble() * 2 - 0.8,
                    random.nextDouble() * 5 - 2.5);
        }
        fly(patrol.subtract(position()), 0.095);
    }

    private void fly(Vec3 toward, double speed) {
        face(toward);
        setDeltaMovement(toward.lengthSqr() > speed * speed ? toward.normalize().scale(speed) : toward);
    }

    private void face(Vec3 toward) {
        if (toward.horizontalDistanceSqr() < 0.0001) return;
        float angle = (float)Math.toDegrees(Mth.atan2(toward.z, toward.x)) - 90;
        setYRot(Mth.approachDegrees(getYRot(), angle, 32));
        setYHeadRot(getYRot());
        setYBodyRot(getYRot());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (roost != null) tag.putLong("LanternRoost", roost.asLong());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("LanternRoost")) {
            roost = BlockPos.of(tag.getLong("LanternRoost"));
            returnUntil = tickCount + 116;
        }
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void checkFallDamage(double distance, boolean grounded, BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BEE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BEE_DEATH;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.28F;
    }

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }
}
