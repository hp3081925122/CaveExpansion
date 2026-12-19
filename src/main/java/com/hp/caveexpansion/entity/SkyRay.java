package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import com.hp.caveexpansion.SeaHarvest;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

public final class SkyRay extends AmbientCreature {
    private static final EntityDataAccessor<Optional<UUID>> RIDER =
            SynchedEntityData.defineId(SkyRay.class, EntityDataSerializers.OPTIONAL_UUID);
    private static final double SEAT = 0.52;
    private Vec3 drift = Vec3.ZERO;
    private int turnTicks;
    private Player lure;

    public SkyRay(EntityType<? extends SkyRay> type, Level level) {
        super(type, level);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(RIDER, Optional.empty());
    }

    public boolean bonded() { return entityData.get(RIDER).isPresent(); }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        entityData.get(RIDER).ifPresent(owner -> tag.putUUID("TideRider", owner));
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        entityData.set(RIDER, tag.hasUUID("TideRider") ? Optional.of(tag.getUUID("TideRider")) : Optional.empty());
        if (bonded()) setPersistenceRequired();
    }

    static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16);
    }

    static boolean canSpawn(EntityType<SkyRay> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        if (reason != MobSpawnType.NATURAL) return true;
        return level instanceof ServerLevel server && OssuarySea.highTide(server)
                && server.isAreaLoaded(pos, 3) && server.getBiome(pos).is(OSSUARY_SEA)
                && server.isEmptyBlock(pos) && server.isEmptyBlock(pos.above()) && server.isEmptyBlock(pos.below());
    }

    @Override public int getMaxSpawnClusterSize() { return 4; }
    @Override public boolean isNoGravity() { return true; }
    @Override public boolean canBeLeashed(Player player) { return false; }
    @Override protected void checkFallDamage(double distance, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive() || tickCount % 10 != 0) return;
        if ((bonded() || OssuarySea.highTide(level())) && level().getBiome(blockPosition()).is(OSSUARY_SEA)) return;
        if (getControllingPassenger() instanceof Player rider) {
            rider.displayClientMessage(Component.translatable(OssuarySea.highTide(level()) || bonded()
                    ? "message.caveexpansion.sky_ray.shore" : "message.caveexpansion.sky_ray.ebb"), true);
            ejectPassengers();
        }
        // 刷怪蛋和指令放置的个体保留，只有随潮水洄游的野生个体会消失。
        if (getSpawnType() == MobSpawnType.NATURAL && !isPersistenceRequired() && !hasCustomName()) discard();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (isVehicle() || player.isSpectator() || player.isShiftKeyDown()) return super.mobInteract(player, hand);
        var stack = player.getItemInHand(hand);
        if (bonded() && !entityData.get(RIDER).get().equals(player.getUUID())) return super.mobInteract(player, hand);
        if (bonded() && (stack.is(SeaHarvest.HERRING.get()) || stack.is(SeaHarvest.BREAM.get()))) {
            if (!level().isClientSide && getHealth() < getMaxHealth()) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                heal(6);
                playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.66F, 1.18F);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if ((!bonded() && !OssuarySea.highTide(level())) || !level().getBiome(blockPosition()).is(OSSUARY_SEA))
            return super.mobInteract(player, hand);
        if (!bonded() && stack.is(SeaHarvest.SAILFISH.get())) {
            if (level() instanceof ServerLevel server) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                entityData.set(RIDER, Optional.of(player.getUUID()));
                setPersistenceRequired();
                setDeltaMovement(Vec3.ZERO);
                server.sendParticles(ParticleTypes.HEART, getX(), getEyeY(), getZ(), 6, 0.51, 0.19, 0.51, 0.03);
                playSound(SoundEvents.AMETHYST_BLOCK_RESONATE, 0.9F, 1.35F);
                player.displayClientMessage(Component.translatable("message.caveexpansion.sky_ray.bond"), true);
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!stack.isEmpty()) return super.mobInteract(player, hand);
        if (!level().isClientSide && level().noCollision(player, player.getBoundingBox()
                .move(getX() - player.getX(), getY() + SEAT - player.getY(), getZ() - player.getZ()))
                && player.startRiding(this)) {
            player.displayClientMessage(Component.translatable(bonded()
                    ? "message.caveexpansion.sky_ray.partner" : "message.caveexpansion.sky_ray.ride"), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (bonded()) setDeltaMovement(Vec3.ZERO);
        if (passenger instanceof ServerPlayer player) {
            player.resetFallDistance();
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, true, false, false));
        }
    }

    @Override public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override public double getPassengersRidingOffset() { return SEAT; }

    @Override protected void positionRider(Entity passenger, Entity.MoveFunction move) {
        if (hasPassenger(passenger)) move.accept(passenger, getX(), getY() + SEAT, getZ());
    }

    @Override protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setYRot(rider.getYRot());
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    @Override protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        double rise = -Mth.sin(rider.getXRot() * Mth.DEG_TO_RAD);
        double thrust = rider.zza > 0 ? rider.zza : rider.zza * 0.4;
        return new Vec3(rider.xxa * 0.25, thrust * rise * 0.52 - 0.04, thrust * 0.68 * (1 - 0.6 * Math.abs(rise)));
    }

    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance()) return;
        if (getControllingPassenger() instanceof Player player) {
            Vec3 delta = getDeltaMovement().lerp(input.yRot(-getYRot() * Mth.DEG_TO_RAD), 0.18);
            var seat = player.getBoundingBox().move(getX() - player.getX(), getY() + SEAT - player.getY(), getZ() - player.getZ());
            setDeltaMovement(level().noCollision(player, seat.move(delta)) ? delta : Vec3.ZERO);
        } else if (!isNoAi()) {
            Vec3 target = course();
            setDeltaMovement(getDeltaMovement().lerp(target, 0.095));
            if (target.horizontalDistanceSqr() > 0.001) {
                float yaw = (float)Math.toDegrees(Mth.atan2(target.z, target.x)) - 90;
                setYRot(Mth.approachDegrees(getYRot(), yaw, 6));
                setYHeadRot(getYRot());
                setYBodyRot(getYRot());
            }
        }
        move(MoverType.SELF, getDeltaMovement());
    }

    private Vec3 course() {
        if (tickCount % 20 == 0) {
            lure = bonded() ? level().getPlayerByUUID(entityData.get(RIDER).get())
                    : level().getNearestPlayer(getX(), getY(), getZ(), 32, e -> e instanceof Player p
                    && !p.isSpectator() && enticing(p));
        }
        if (lure != null && lure.isAlive() && !lure.isSpectator() && lure.level() == level()
                && distanceToSqr(lure) < 1089 && enticing(lure) && hasLineOfSight(lure)) {
            Vec3 delta = lure.position().add(0, 0.9, 0).subtract(position());
            return delta.lengthSqr() < 5 ? Vec3.ZERO : delta.normalize().scale(0.34);
        }
        if (bonded()) return Vec3.ZERO;
        if (--turnTicks <= 0 || horizontalCollision || verticalCollision) {
            turnTicks = 45 + random.nextInt(70);
            float yaw = random.nextFloat() * Mth.TWO_PI;
            for (int i = 0; i < 4; i++, yaw += 1.57F) {
                drift = new Vec3(Mth.cos(yaw) * 0.19, random.nextDouble() * 0.12 - 0.06, Mth.sin(yaw) * 0.19);
                BlockPos ahead = BlockPos.containing(position().add(drift.scale(35)));
                if (level().isLoaded(ahead) && level().isEmptyBlock(ahead) && level().getBiome(ahead).is(OSSUARY_SEA)) break;
            }
        }
        return drift.add(0, Mth.sin((tickCount + getId()) * 0.085F) * 0.045, 0);
    }

    private boolean enticing(Player player) {
        if (!bonded()) return player.isHolding(OssuarySea.PEARL.get()) || player.isHolding(SeaHarvest.SAILFISH.get());
        return entityData.get(RIDER).get().equals(player.getUUID()) && player.isHolding(OssuarySea.HORN.get())
                && level().getBiome(player.blockPosition()).is(OSSUARY_SEA);
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.36F;
    }
}
