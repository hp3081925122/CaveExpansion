package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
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

public final class EchoBat extends Monster {
    private static final EntityDataAccessor<Byte> FLIGHT =
            SynchedEntityData.defineId(EchoBat.class, EntityDataSerializers.BYTE);
    private static final byte LEFT = -1, RIGHT = 1, CALL = 2, DIVE = 3, GLIDE = 4, CLIMB = 5;
    private Vec3 center, strike, glide;
    private double radius;
    private byte turn;
    private int until, huntAgain, changeCourse, turnUntil;
    private Vec3 detour;
    private float bank, lastBank, call, lastCall, dive, lastDive, coast, lastCoast;

    public EchoBat(EntityType<? extends EchoBat> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 22)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    public static boolean canSpawn(EntityType<EchoBat> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        if (level.getDifficulty() == Difficulty.PEACEFUL || pos.getY() > 5
                || !level.isEmptyBlock(pos) || !level.getBiome(pos).is(FOREST)
                || level.getBrightness(LightLayer.BLOCK, pos) > 7 || !level.isAreaLoaded(pos, 20)) return false;
        for (int i = 1; i <= 4; i++) if (!level.isEmptyBlock(pos.above(i))) return false;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (!level.isEmptyBlock(pos.relative(side)) || !level.isEmptyBlock(pos.relative(side, 2))) return false;
        }
        // 限定在洞底或树冠上方的空层，避免整片高空挤占地面怪物的名额。
        int drop = 1;
        while (drop <= 22 && level.isEmptyBlock(pos.below(drop))) drop++;
        return drop >= 8 && drop <= 22
                && level.getEntitiesOfClass(EchoBat.class, new AABB(pos).inflate(20, 14, 20)).isEmpty();
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return 0;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(FLIGHT, RIGHT);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        byte mode = entityData.get(FLIGHT);
        lastBank = bank;
        lastCall = call;
        lastDive = dive;
        lastCoast = coast;
        bank = Mth.approach(bank, mode == LEFT || mode == RIGHT ? mode : 0, 0.12F);
        call = Mth.approach(call, mode == CALL ? 1 : 0, 0.18F);
        dive = Mth.approach(dive, mode == DIVE ? 1 : 0, 0.22F);
        coast = Mth.approach(coast, mode == GLIDE ? 1 : 0, 0.22F);
    }

    public float bank(float partial) { return Mth.lerp(partial, lastBank, bank); }
    public float call(float partial) { return Mth.lerp(partial, lastCall, call); }
    public float dive(float partial) { return Mth.lerp(partial, lastDive, dive); }
    public float coast(float partial) { return Mth.lerp(partial, lastCoast, coast); }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (center == null) {
            startCircle(Vec3.directionFromRotation(0, getYRot()), cruiseHeight());
            huntAgain = tickCount + 55;
        }
        byte mode = entityData.get(FLIGHT);
        if (isInWaterOrBubble() || isInLava()) {
            if (mode != CLIMB) climb();
            setDeltaMovement(0, 0.22, 0);
            return;
        }
        if (mode == CALL || mode == DIVE) {
            attack(mode);
        } else if (mode == GLIDE) {
            if (tickCount >= until || horizontalCollision || verticalCollision || !clear(glide, 0.7)) {
                climb();
            } else {
                fly(glide, 0.21, 0.38);
            }
        } else {
            circle(mode == CLIMB);
        }
    }

    // 只探查自己所在的一列。越过上坡或从低矮的树枝下钻出后，逐渐回到空中。
    private double cruiseHeight() {
        int below = 1, above = 1;
        while (below < 8 && level().isEmptyBlock(blockPosition().below(below))) below++;
        while (above < 11 && level().isEmptyBlock(blockPosition().above(above))) above++;
        double preferred = center == null ? getY() : center.y;
        double low = getY() + 8 - below, high = getY() + above - 3;
        if (below == 8) low = getY() - 2;
        if (low > high) return getY() + (above - below) * 0.5;
        return Mth.clamp(preferred, low, high);
    }

    private void startCircle(Vec3 heading, double height) {
        turn = random.nextBoolean() ? LEFT : RIGHT;
        radius = 4.5 + random.nextDouble() * 2.5;
        // 以当前航向作圆的切线，换圈时从现有位置平滑转入。
        center = new Vec3(getX() - turn * heading.z * radius, height, getZ() + turn * heading.x * radius);
        entityData.set(FLIGHT, turn);
        changeCourse = tickCount + 440 + random.nextInt(340);
    }

    private void circle(boolean returning) {
        if (tickCount < turnUntil && !horizontalCollision && !verticalCollision) {
            fly(detour, 0.18, 0.56);
            return;
        }
        if (!returning && (tickCount + getId()) % 30 == 0) {
            center = center.add(0, Mth.clamp(cruiseHeight() - center.y, -1.5, 1.5), 0);
        }
        Vec3 radial = position().subtract(center).multiply(1, 0, 1);
        if (radial.lengthSqr() < 0.01) radial = new Vec3(1, 0, 0);
        Vec3 lead = radial.normalize().yRot(-turn * 0.28F).scale(radius);
        double drift = 0.85 * Mth.sin((tickCount + getId() * 13) * 0.051F);
        Vec3 delta = center.add(lead).add(0, drift, 0).subtract(position());
        if (returning && (Math.abs(delta.y) < 1.25 || tickCount >= until)) {
            entityData.set(FLIGHT, turn);
            returning = false;
        }
        if (horizontalCollision || verticalCollision || (tickCount + getId()) % 4 == 0 && !clear(delta, 1.85)) {
            avoid(delta);
            return;
        }
        if (!returning && tickCount >= changeCourse) {
            startCircle(Vec3.directionFromRotation(0, getYRot()), center.y);
        }
        fly(delta, returning ? 0.31 : 0.175, 0.32);
        if (returning || tickCount < huntAgain || (tickCount + getId()) % 10 != 0) return;
        double range = Math.min(24, getAttributeValue(Attributes.FOLLOW_RANGE));
        Player prey = level().getNearestPlayer(getX(), getY(), getZ(), range, other -> notices(other, range));
        if (prey == null) return;
        setTarget(prey);
        if (getTarget() != prey) return;
        entityData.set(FLIGHT, CALL);
        until = tickCount + 16;
        playSound(SoundEvents.BAT_AMBIENT, 1.15F, 0.83F);
    }

    private boolean clear(Vec3 toward, double reach) {
        Vec3 delta = toward.normalize().scale(reach);
        if (!level().isAreaLoaded(blockPosition(), 1)
                || !level().isAreaLoaded(BlockPos.containing(position().add(delta)), 1)) return false;
        // 已经贴墙时，外扩起点会把背离墙面的退路也判为堵塞。
        AABB path = getBoundingBox().deflate(0.01).expandTowards(delta);
        return level().noCollision(this, path) && !level().containsAnyLiquid(path);
    }

    private void avoid(Vec3 toward) {
        Vec3 ahead = toward.multiply(1, 0, 1).normalize();
        if (ahead.lengthSqr() < 0.01) ahead = Vec3.directionFromRotation(0, getYRot());
        for (int i = 0; i < 3; i++) {
            Vec3 side = ahead.yRot(i == 2 ? Mth.PI : (i == 0 ? turn : -turn) * 1.32F);
            if (!clear(side, 1.65)) continue;
            // 先沿空出的方向飞离障碍，避免下一刻又被原来的圆心拉回来。
            detour = side;
            turnUntil = tickCount + 8;
            startCircle(side, verticalCollision && !onGround() ? Math.min(center.y, getY() - 1) : center.y);
            fly(side, 0.18, 0.84);
            return;
        }
        setDeltaMovement(0, verticalCollision && !onGround() ? -0.14 : 0.15, 0);
    }

    private boolean notices(Entity other, double range) {
        if (!(other instanceof Player player) || distanceToSqr(player) > range * range || !valid(player)) return false;
        double drop = getY() - player.getY();
        return drop >= 1.8 && drop <= 20 && (!player.isSteppingCarefully() || distanceToSqr(player) <= 49)
                && hasLineOfSight(player);
    }

    private boolean valid(Player player) {
        return player.level() == level() && player.isAlive() && !player.isSpectator()
                && !player.isCreative() && !player.isInvisible() && !isAlliedTo(player) && canAttack(player);
    }

    private void attack(byte mode) {
        if (!(getTarget() instanceof Player prey) || !valid(prey) || distanceToSqr(prey) > 26 * 26
                || !hasLineOfSight(prey)) {
            climb();
            return;
        }
        if (mode == CALL) {
            setDeltaMovement(getDeltaMovement().scale(0.56));
            face((strike == null ? prey.position() : strike).subtract(position()));
            if (tickCount == until - 8) {
                // 第二次短鸣锁定落点，之后即使玩家移动也不修正俯冲目标。
                strike = prey.position().add(0, Math.max(0.1, (prey.getBbHeight() - getBbHeight()) * 0.5), 0);
                playSound(SoundEvents.BAT_AMBIENT, 1.25F, 1.36F);
            }
            if (tickCount < until) return;
            if (strike == null) {
                climb();
                return;
            }
            entityData.set(FLIGHT, DIVE);
            until = tickCount + 42;
            playSound(SoundEvents.BAT_TAKEOFF, 0.85F, 0.8F);
        }
        if (horizontalCollision || verticalCollision || tickCount >= until) {
            climb();
            return;
        }
        Vec3 delta = strike.subtract(position());
        boolean contact = getBoundingBox().inflate(0.09).intersects(prey.getBoundingBox());
        if (contact || delta.lengthSqr() <= 0.08) {
            // 咬中或扑空都会先掠过一小段；离开俯冲状态后不再判伤。
            if (contact) doHurtTarget(prey);
            setTarget(null);
            strike = null;
            glide = Vec3.directionFromRotation(0, getYRot());
            entityData.set(FLIGHT, GLIDE);
            until = tickCount + 17;
            fly(glide, 0.21, 1);
            return;
        }
        fly(delta, 0.62, 1);
    }

    private void climb() {
        setTarget(null);
        strike = null;
        entityData.set(FLIGHT, CLIMB);
        until = tickCount + 105;
        huntAgain = tickCount + 130 + random.nextInt(51);
        setDeltaMovement(0, 0.17, 0);
    }

    private void fly(Vec3 delta, double speed, double response) {
        Vec3 desired = delta.lengthSqr() > speed * speed ? delta.normalize().scale(speed) : delta;
        Vec3 motion = getDeltaMovement().lerp(desired, response);
        setDeltaMovement(motion);
        face(motion);
    }

    private void face(Vec3 heading) {
        if (heading.horizontalDistanceSqr() < 0.0001) return;
        float yaw = (float) Math.toDegrees(Mth.atan2(heading.z, heading.x)) - 90;
        setYRot(Mth.approachDegrees(getYRot(), yaw, 24));
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    protected void checkFallDamage(double distance, boolean grounded, BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BAT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.BAT_DEATH;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.407F;
    }
}
