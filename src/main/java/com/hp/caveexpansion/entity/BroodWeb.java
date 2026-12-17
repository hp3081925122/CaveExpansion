package com.hp.caveexpansion.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class BroodWeb extends Entity {
    private static final EntityDataAccessor<Long> ARMED =
            SynchedEntityData.defineId(BroodWeb.class, EntityDataSerializers.LONG);
    public static final int LIFETIME = 70;
    private final Set<UUID> struck = new HashSet<>();
    private final Set<ServerPlayer> slowed = new HashSet<>();
    private ForestBroodmother mother;
    private AttributeModifier drag;

    public BroodWeb(EntityType<? extends BroodWeb> type, Level level) {
        super(type, level);
        setNoGravity(true);
    }

    void bind(ForestBroodmother owner, Vec3 at) {
        mother = owner;
        setPos(at);
        entityData.set(ARMED, level().getGameTime() + ForestBroodmother.SPIN);
        drag = new AttributeModifier(getUUID(), MOD_ID + ":silk",
                -0.48, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    public float age(float partial) {
        return level().getGameTime() - entityData.get(ARMED) + partial;
    }

    @Override
    protected void defineSynchedData() {
        entityData.define(ARMED, 0L);
    }

    private boolean touches(ServerPlayer player) {
        return mother.opponent(player) && getBoundingBox().intersects(player.getBoundingBox())
                && position().subtract(player.position()).horizontalDistanceSqr() <= 1.8 * 1.8
                && level().clip(new ClipContext(position().add(0, 0.2, 0), player.getEyePosition(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) return;
        if (mother == null || !mother.isAlive() || mother.level() != level() || age(0) >= LIFETIME) {
            discard();
            return;
        }
        if (age(0) < 0) return;
        slowed.removeIf(player -> {
            if (touches(player)) return false;
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && drag != null) speed.removeModifier(drag);
            return true;
        });
        for (var player : level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox())) {
            if (slowed.contains(player) || !touches(player)) continue;
            if (struck.add(player.getUUID())) mother.strike(player, BroodConfig.SILK.get());
            if (isRemoved() || !player.isAlive()) continue;
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && drag != null) {
                speed.removeModifier(drag);
                speed.addTransientModifier(drag);
            }
            slowed.add(player);
        }
    }

    @Override
    public void onRemovedFromWorld() {
        for (var player : slowed) {
            var speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
            if (speed != null && drag != null) speed.removeModifier(drag);
        }
        slowed.clear();
        super.onRemovedFromWorld();
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
