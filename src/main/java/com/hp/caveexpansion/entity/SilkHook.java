package com.hp.caveexpansion.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraftforge.fluids.FluidType;

public final class SilkHook extends Projectile {
    private static final int FLIGHT_TICKS = 20;
    private static final int LIVING_FLIGHT_TICKS = 30;
    private static final int MAX_SEPARATION = 96 + 32;
    private static final int MAX_AGE = LIVING_FLIGHT_TICKS + (int) Math.ceil(96 / 1.75) + 28;

    static int range(boolean living) {
        return living ? 96 : 64;
    }

    static int slowFallTicks(boolean living) {
        return living ? 120 : 60;
    }

    private static final EntityDataAccessor<Boolean> LIVING =
            SynchedEntityData.defineId(SilkHook.class, EntityDataSerializers.BOOLEAN);
    private static final double ARRIVAL_DISTANCE = 0.22;
    private static final double TIP_OFFSET = 0.04;
    private static final EntityDataAccessor<Boolean> OFF_HAND =
            SynchedEntityData.defineId(SilkHook.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Byte> ATTACHED_FACE =
            SynchedEntityData.defineId(SilkHook.class, EntityDataSerializers.BYTE);
    // 客户端与服务端分表登记当前活跃钩头，避免单人模式同 JVM 并发冲突并阻止双手同时射出两枚钩头。
    private static final Map<UUID, SilkHook> SERVER_ACTIVE = new HashMap<>();
    private static final Map<UUID, SilkHook> CLIENT_ACTIVE = new HashMap<>();

    private final long expiresAt;
    private UUID trackedOwner;
    private boolean clientRetracted;
    private boolean brokeOnCast;
    private ItemStack grapple = ItemStack.EMPTY;
    private BlockHitResult anchor;
    private Vec3 clientTarget;
    private double closestSqr = Double.MAX_VALUE;
    private int stalled;

    public SilkHook(EntityType<? extends SilkHook> type, Level level) {
        super(type, level);
        expiresAt = level.getGameTime() + MAX_AGE;
    }

    SilkHook(Player player, InteractionHand hand, boolean living) {
        this(ForestMobs.SILK_HOOK.get(), player.level());
        setOwner(player);
        grapple = player.getItemInHand(hand);
        entityData.set(LIVING, living);
        entityData.set(OFF_HAND, hand == InteractionHand.OFF_HAND);
        moveTo(player.getEyePosition());
        // 原版碰撞检测排除线段终点，略微越过边界才能命中正好位于射程尽头的面。
        setDeltaMovement(player.getLookAngle().normalize().scale((range(living) + 1.0E-6) / flightTicks()));
    }

    @Override
    protected void defineSynchedData() {
        this.entityData.define(LIVING, false);
        this.entityData.define(OFF_HAND, false);
        this.entityData.define(ATTACHED_FACE, (byte) -1);
    }

    void afterCast() {
        // 耐久恰好耗尽也允许完成最后一次牵引。
        brokeOnCast = grapple.isEmpty();
    }

    public boolean isLivingHook() {
        return entityData.get(LIVING);
    }

    private int flightTicks() {
        return isLivingHook() ? LIVING_FLIGHT_TICKS : FLIGHT_TICKS;
    }

    public InteractionHand hand() {
        return entityData.get(OFF_HAND) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND;
    }

    public boolean isClientRetracted() {
        return clientRetracted;
    }

    private static Map<UUID, SilkHook> activeMap(Level level) {
        return level.isClientSide ? CLIENT_ACTIVE : SERVER_ACTIVE;
    }

    static SilkHook active(Player player) {
        var map = activeMap(player.level());
        SilkHook hook = map.get(player.getUUID());
        if (hook == null) return null;
        if (hook.isRemoved() || hook.level() != player.level() || hook.clientRetracted) {
            map.remove(player.getUUID(), hook);
            return null;
        }
        if (!player.level().isClientSide && player.level().getGameTime() >= hook.expiresAt) {
            map.remove(player.getUUID(), hook);
            hook.discard();
            return null;
        }
        return hook;
    }

    private void track() {
        Entity owner = getOwner();
        if (owner instanceof Player player && !isRemoved() && !clientRetracted) {
            UUID id = player.getUUID();
            if (trackedOwner != null && !trackedOwner.equals(id)) {
                activeMap(level()).remove(trackedOwner, this);
            }
            trackedOwner = id;
            activeMap(level()).put(id, this);
        }
    }

    private void untrack() {
        if (trackedOwner != null) {
            activeMap(level()).remove(trackedOwner, this);
            trackedOwner = null;
        }
    }

    @Override
    public void setOwner(@Nullable Entity owner) {
        super.setOwner(owner);
        if (isAddedToWorld()) track();
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        track();
    }

    @Override
    public void onRemovedFromWorld() {
        untrack();
        super.onRemovedFromWorld();
    }

    void cancelClient() {
        clientRetracted = true;
        untrack();
    }

    void manualRetract(Player player) {
        // 牵引中途主动收回时重置摔落距离，不额外赋予抵达缓降。
        if (anchor != null) {
            player.resetFallDistance();
        }
        retract(player);
    }

    @Override
    public void lerpTo(double x, double y, double z, float yaw, float pitch, int steps, boolean teleport) {
        // 在客户端下一刻应用服务端位置，保留上一刻的位置供帧间插值。
        clientTarget = new Vec3(x, y, z);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (clientRetracted) return;
            if (clientTarget != null) {
                setPos(clientTarget);
                clientTarget = null;
            }
            // 收到服务端确认的命中面后，用本地实时位置减速，避免网络延迟让玩家冲过钩头。
            int side = entityData.get(ATTACHED_FACE);
            if (side >= 0 && tickCount < MAX_AGE && getOwner() instanceof Player player && player.isLocalPlayer()
                    && player.isAlive() && !player.isPassenger() && !player.isSpectator() && !player.isSleeping()) {
                Direction face = Direction.from3DDataValue(side);
                steer(player, position().relative(face, -TIP_OFFSET), face);
            }
            return;
        }
        // 区块暂停实体更新时，原有钩索也要按游戏时间失效。
        if (level().getGameTime() >= expiresAt || !(getOwner() instanceof ServerPlayer player)
                || !player.isAlive() || player.level() != level()) {
            discard();
            return;
        }
        if (player.isPassenger() || player.isSpectator() || player.isSleeping()
                || (!brokeOnCast && (grapple.isEmpty() || player.getItemInHand(hand()) != grapple))
                || player.getEyePosition().distanceToSqr(position()) > maxDistanceSqr()) {
            retract(player);
            return;
        }
        if (anchor == null) fly(player);
        else pull(player);
    }

    private int maxDistanceSqr() {
        int limit = range(isLivingHook()) + 32;
        return limit * limit;
    }

    private void fly(ServerPlayer player) {
        // 每刻检查整段轨迹，只钩住有碰撞体的方块，穿过生物和流体。
        Vec3 next = position().add(getDeltaMovement());
        if (!level().isAreaLoaded(blockPosition(), 4)) {
            retract(player);
            return;
        }
        BlockHitResult hit = level().clip(new ClipContext(position(), next, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (hit.getType() == HitResult.Type.MISS) {
            if (tickCount >= flightTicks()) retract(player);
            else setPos(next);
            return;
        }
        if (!level().getWorldBorder().isWithinBounds(hit.getBlockPos()) || ForgeEventFactory.onProjectileImpact(this, hit)) {
            retract(player);
            return;
        }
        anchor = hit;
        setDeltaMovement(Vec3.ZERO);
        setPos(hit.getLocation().relative(hit.getDirection(), TIP_OFFSET));
        entityData.set(ATTACHED_FACE, (byte) hit.getDirection().get3DDataValue());
        playSound(SoundEvents.TRIPWIRE_ATTACH, 0.9F, 1.2F);
        pull(player);
    }

    private void pull(ServerPlayer player) {
        BlockPos block = anchor.getBlockPos();
        Vec3 point = anchor.getLocation();
        var face = anchor.getDirection();
        // 只复查钩尖处的碰撞面，方块被挖走或活板门翻开时脱钩。
        if (!level().isLoaded(block) || level().getBlockState(block).getCollisionShape(level(), block, CollisionContext.of(player))
                .clip(position(), point.relative(face, -TIP_OFFSET), block) == null) {
            retract(player);
            return;
        }

        double gapSqr = steer(player, point, face);
        if (gapSqr <= ARRIVAL_DISTANCE * ARRIVAL_DISTANCE) {
            player.connection.send(new ClientboundSetEntityMotionPacket(player));
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, slowFallTicks(isLivingHook())));
            playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.7F, 1.3F);
            retract(player);
            return;
        }
        if (gapSqr < closestSqr - 0.0025) {
            closestSqr = gapSqr;
            stalled = 0;
        } else if (++stalled >= 10) {
            retract(player);
        }
    }

    private double steer(Player player, Vec3 point, Direction face) {
        AABB body = player.getBoundingBox();
        double gapSqr = body.distanceToSqr(point);
        player.resetFallDistance();
        // 客户端多收一点，消除实体位置同步时的量化误差。
        double stop = player.isLocalPlayer() ? ARRIVAL_DISTANCE - 0.02 : ARRIVAL_DISTANCE;
        if (gapSqr <= stop * stop) {
            player.setDeltaMovement(Vec3.ZERO);
            return gapSqr;
        }
        // 对准方块外侧能容纳玩家的位置，靠近时减速，位移沿用原版碰撞处理。
        double radius = (face.getAxis().isVertical() ? player.getBbHeight() : player.getBbWidth()) * 0.5;
        Vec3 offset = point.relative(face, radius + 0.03).subtract(body.getCenter());
        double speed = isLivingHook() ? 1.75 : 1.25;
        player.setDeltaMovement(offset.scale(Math.min(0.45, speed / Math.max(0.001, offset.length()))));
        return gapSqr;
    }

    private void retract(Player player) {
        untrack();
        var item = isLivingHook() ? ForestMobs.LIVING_GRAPPLE.get() : ForestMobs.SILK_GRAPPLE.get();
        player.getCooldowns().addCooldown(item, 10);
        discard();
    }

    @Override
    public boolean isPushedByFluid(FluidType type) {
        return false;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        var owner = getOwner();
        return owner == null ? getBoundingBox() : getBoundingBox().minmax(owner.getBoundingBox());
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < MAX_SEPARATION * MAX_SEPARATION;
    }
}
