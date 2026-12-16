package com.hp.caveexpansion.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class StarMoth extends AmbientCreature {
    private static final EntityDataAccessor<Byte> ACTIVITY = SynchedEntityData.defineId(StarMoth.class, EntityDataSerializers.BYTE);
    private static final byte FLY = 0, ROOST = 1, SCATTER = 2;
    private BlockPos fruit;
    private BlockPos perch;
    private Player lure;
    private int fruitCarrier = -1;
    private float carrierAngle;
    private Vec3 destination;
    private Vec3 escape;
    private int flightTicks, searchDelay, perchDelay, restTicks, alarmTicks;
    private float fold, oldFold;
    private final float radius = 0.92F + random.nextFloat() * 0.92F;
    private final float orbit = (0.044F + random.nextFloat() * 0.021F) * (random.nextBoolean() ? 1 : -1);
    private float phase = random.nextFloat() * 6.283F;

    public StarMoth(EntityType<? extends StarMoth> type, Level level) {
        super(type, level);
        perchDelay = 100 + random.nextInt(180);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4);
    }

    public static boolean canSpawn(EntityType<StarMoth> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        return level.isEmptyBlock(pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.getBrightness(LightLayer.BLOCK, pos) >= 5 && level.getBiome(pos).is(FOREST)
                && level.isAreaLoaded(pos, 5)
                && BlockPos.findClosestMatch(pos, 5, 5, p -> level.getBlockState(p).is(FRUIT.get())).isPresent();
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 7;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACTIVITY, FLY);
    }

    public boolean scattering() {
        return entityData.get(ACTIVITY) == SCATTER;
    }

    public float folded(float partialTick) {
        return Mth.lerp(partialTick, oldFold, fold);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            oldFold = fold;
            fold = Mth.clamp(fold + (entityData.get(ACTIVITY) == ROOST ? 0.1F : -0.14F), 0, 1);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        phase += orbit;
        if (alarmTicks > 0) {
            if (horizontalCollision || verticalCollision) escape = new Vec3(-escape.z, -escape.y, escape.x);
            steer(escape, 0.31);
            if (--alarmTicks == 0) entityData.set(ACTIVITY, FLY);
            return;
        }
        if (isInWaterOrBubble() || isInLava()) {
            leavePerch();
            setDeltaMovement(0, 0.16, 0);
            return;
        }
        if ((tickCount + getId()) % 10 == 0) {
            lure = level().getNearestPlayer(getX(), getY(), getZ(), 10,
                    e -> distanceToSqr(e) < 100 && canFollow(e) && hasLineOfSight(e));
        }
        if (lure != null && (!canFollow(lure) || distanceToSqr(lure) > 121)) lure = null;
        if (lure != null) {
            leavePerch();
            circle(lure.getEyePosition().add(0, -0.56, 0), 1.33 + radius * 0.56, 0.21, phase);
            return;
        }
        if (fruitCarrier != -1) {
            if (level().getEntity(fruitCarrier) instanceof Tuftail beast && beast.isAlive() && beast.carrying()
                    && distanceToSqr(beast) < 64 && (tickCount % 8 != 0 || hasLineOfSight(beast))) {
                leavePerch();
                circle(beast.getEyePosition().add(0, 0.72, 0), 0.68 + 0.35 * radius, 0.175,
                        beast.tickCount * 0.053F + carrierAngle);
                return;
            }
            fruitCarrier = -1;
        }
        if (perch != null) {
            if (visitPerch()) return;
            leavePerch();
        }
        if (fruit != null && (distanceToSqr(fruit.getCenter()) > 225 || !level().isLoaded(fruit)
                || !level().getBlockState(fruit).is(FRUIT.get()))) fruit = null;
        // 果串只在失去锚点后重找，找不到时降低频率。每只灯蛾的相位、转向和飞行半径不同。
        if (fruit == null && --searchDelay <= 0) {
            searchDelay = 65 + random.nextInt(45);
            if (level().isAreaLoaded(blockPosition(), 6)) {
                fruit = BlockPos.findClosestMatch(blockPosition(), 6, 6, p -> level().getBlockState(p).is(FRUIT.get()))
                        .map(BlockPos::immutable).orElse(null);
            }
        }
        if (--perchDelay <= 0) {
            perchDelay = 200 + random.nextInt(260);
            if (level().isAreaLoaded(blockPosition(), 4)) {
                // 只在选树叶时看一次同伴已占用或正在飞往的位置。
                var neighbors = level().getEntitiesOfClass(StarMoth.class, getBoundingBox().inflate(9),
                        other -> other != this && other.perch != null);
                perch = BlockPos.findClosestMatch(blockPosition(), 4, 7, p -> p.getY() >= getY()
                        && level().getBlockState(p).is(LEAVES.get()) && level().isEmptyBlock(p.below())
                        && neighbors.stream().noneMatch(other -> p.equals(other.perch)))
                        .map(BlockPos::immutable).orElse(null);
                flightTicks = 80;
            }
        }
        if (fruit != null && !horizontalCollision && !verticalCollision) {
            circle(fruit.getCenter(), radius, 0.116, phase);
        } else {
            if (destination == null || --flightTicks <= 0 || horizontalCollision || verticalCollision
                    || distanceToSqr(destination) < 0.36) {
                double lift = onGround() ? 1.3 : random.nextDouble() * 3.2 - 1.5;
                destination = position().add(random.nextDouble() * 5 - 2.5, lift, random.nextDouble() * 5 - 2.5);
                flightTicks = 28 + random.nextInt(22);
            }
            steer(destination.subtract(position()), 0.09);
        }
    }

    private boolean canFollow(Entity entity) {
        return entity instanceof Player player && player.level() == level() && player.isAlive() && !player.isSpectator()
                && player.isHolding(FRUIT.get().asItem());
    }

    void noticeFruit(Tuftail beast, float angle) {
        if (alarmTicks == 0 && (fruitCarrier == -1 || fruitCarrier == beast.getId()) && !isNoAi() && hasLineOfSight(beast)) {
            fruitCarrier = beast.getId();
            carrierAngle = angle;
        }
    }

    private boolean visitPerch() {
        if (!level().isLoaded(perch) || !level().getBlockState(perch).is(LEAVES.get())
                || !level().isEmptyBlock(perch.below())) return false;
        Vec3 anchor = Vec3.atBottomCenterOf(perch).add(0, -getBbHeight(), 0);
        if (restTicks > 0) {
            if (distanceToSqr(anchor) > 0.16 || --restTicks == 0) return false;
            setDeltaMovement(Vec3.ZERO);
            return true;
        }
        if (distanceToSqr(anchor) < 0.015) {
            setPos(anchor);
            setDeltaMovement(Vec3.ZERO);
            restTicks = 85 + random.nextInt(110);
            entityData.set(ACTIVITY, ROOST);
            return true;
        }
        if (--flightTicks <= 0) return false;
        steer(anchor.subtract(position()), 0.107);
        return true;
    }

    private void leavePerch() {
        if (perch != null) {
            perch = null;
            restTicks = 0;
            entityData.set(ACTIVITY, FLY);
            perchDelay = 180 + random.nextInt(260);
        }
    }

    private void circle(Vec3 center, double r, double speed, float angle) {
        Vec3 point = center.add(r * Mth.cos(angle), Mth.sin(phase * 1.9F + getId() * 1.2F) * 0.41, r * Mth.sin(angle));
        steer(point.subtract(position()), speed);
    }

    private void steer(Vec3 delta, double speed) {
        Vec3 wanted = delta.lengthSqr() < 0.09 ? delta.scale(speed / 0.3) : delta.normalize().scale(speed);
        Vec3 motion = getDeltaMovement().lerp(wanted, 0.32);
        setDeltaMovement(motion);
        if (motion.horizontalDistanceSqr() > 0.00006) {
            float yaw = (float) Math.toDegrees(Mth.atan2(motion.z, motion.x)) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 19));
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (!level().isClientSide) {
            Vec3 danger = source.getSourcePosition();
            if (danger == null) danger = position();
            for (StarMoth moth : level().getEntitiesOfClass(StarMoth.class, getBoundingBox().inflate(8))) {
                if (moth.isAlive() && !moth.isNoAi()) moth.scatterFrom(danger);
            }
        }
        return true;
    }

    private void scatterFrom(Vec3 danger) {
        leavePerch();
        lure = null;
        fruitCarrier = -1;
        escape = position().subtract(danger).normalize()
                .add(random.nextDouble() * 1.7 - 0.85, random.nextDouble() - 0.28, random.nextDouble() * 1.7 - 0.85);
        alarmTicks = 23 + random.nextInt(17);
        entityData.set(ACTIVITY, SCATTER);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (fruit != null) tag.putLong("Starfruit", fruit.asLong());
        if (perch != null && restTicks > 0) {
            tag.putLong("Leaf", perch.asLong());
            tag.putInt("RestTicks", restTicks);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        fruit = tag.contains("Starfruit") ? BlockPos.of(tag.getLong("Starfruit")) : null;
        if (tag.contains("Leaf") && tag.getInt("RestTicks") > 0) {
            perch = BlockPos.of(tag.getLong("Leaf"));
            restTicks = Math.min(200, tag.getInt("RestTicks"));
            entityData.set(ACTIVITY, ROOST);
        }
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    protected void checkFallDamage(double distance, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BEE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }
}
