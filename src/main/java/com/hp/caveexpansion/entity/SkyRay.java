package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

public final class SkyRay extends AmbientCreature {
    private static final double SEAT = 0.52;
    private Vec3 drift = Vec3.ZERO;
    private int turnTicks;
    private Player lure;

    public SkyRay(EntityType<? extends SkyRay> type, Level level) {
        super(type, level);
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

    // 潮期沿探索方向补充小群，沿用原版距离、群系权重、生成事件与碰撞检查。
    static int migrate(ServerLevel level, ServerPlayer player) {
        int slots = 6 - level.getEntitiesOfClass(SkyRay.class, player.getBoundingBox().inflate(64)).size();
        if (slots <= 0) return 0;
        int[] born = {0};
        var random = level.getRandom();
        for (int attempt = 0; attempt < 4 && born[0] == 0; attempt++) {
            float yaw = (player.getYRot() + 90) * Mth.DEG_TO_RAD + (random.nextFloat() - 0.5F) * (1.2F + attempt);
            int x = Mth.floor(player.getX() + Mth.cos(yaw) * 32);
            int z = Mth.floor(player.getZ() + Mth.sin(yaw) * 32);
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            var pos = new BlockPos(x, Mth.floor(player.getY()) + 3 + random.nextInt(9), z);
            if (chunk == null || !level.isAreaLoaded(pos, 16) || !level.getBiome(pos).is(OSSUARY_SEA)) continue;
            NaturalSpawner.spawnCategoryForPosition(MobCategory.AMBIENT, level, chunk, pos,
                    (type, spot, source) -> type == ForestMobs.SKY_RAY.get() && born[0] < slots
                            && level.isNaturalSpawningAllowed(spot), (mob, source) -> born[0]++);
        }
        return born[0];
    }

    @Override public int getMaxSpawnClusterSize() { return 4; }
    @Override public boolean isNoGravity() { return true; }
    @Override public boolean canBeLeashed() { return false; }
    @Override protected void checkFallDamage(double distance, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive() || tickCount % 10 != 0) return;
        if (OssuarySea.highTide(level()) && level().getBiome(blockPosition()).is(OSSUARY_SEA)) return;
        if (getControllingPassenger() instanceof Player rider) {
            rider.displayClientMessage(Component.translatable("message.caveexpansion.sky_ray.ebb"), true);
            ejectPassengers();
        }
        // 刷怪蛋和指令放置的个体保留，只有随潮水洄游的野生个体会消失。
        if (getSpawnType() == MobSpawnType.NATURAL) discard();
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!player.getItemInHand(hand).isEmpty() || isVehicle() || player.isShiftKeyDown()
                || !OssuarySea.highTide(level()) || !level().getBiome(blockPosition()).is(OSSUARY_SEA)) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide && level().noCollision(player, player.getBoundingBox()
                .move(getX() - player.getX(), getY() + SEAT - player.getY(), getZ() - player.getZ()))
                && player.startRiding(this)) {
            player.displayClientMessage(Component.translatable("message.caveexpansion.sky_ray.ride"), true);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        if (passenger instanceof ServerPlayer player) {
            player.resetFallDistance();
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 200, 0, true, false, false));
        }
    }

    @Override public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player ? player : null;
    }

    @Override public Vec3 getPassengerRidingPosition(Entity passenger) {
        return position().add(0, SEAT, 0);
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
            lure = level().getNearestPlayer(getX(), getY(), getZ(), 32, e -> e instanceof Player p
                    && !p.isSpectator() && p.isHolding(OssuarySea.PEARL.get()));
        }
        if (lure != null && lure.isAlive() && distanceToSqr(lure) < 1089 && lure.isHolding(OssuarySea.PEARL.get())
                && hasLineOfSight(lure)) {
            Vec3 delta = lure.position().add(0, 0.9, 0).subtract(position());
            return delta.lengthSqr() < 5 ? Vec3.ZERO : delta.normalize().scale(0.34);
        }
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
}
