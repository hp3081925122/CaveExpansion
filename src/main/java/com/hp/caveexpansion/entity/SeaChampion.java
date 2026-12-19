package com.hp.caveexpansion.entity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static com.hp.caveexpansion.entity.TideMove.*;

public final class SeaChampion extends SeaFoe {
    private static final EntityDataAccessor<Integer> PHASE = SynchedEntityData.defineId(SeaChampion.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<BlockPos> ORIGIN = SynchedEntityData.defineId(SeaChampion.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<Vector3f> MARK = SynchedEntityData.defineId(SeaChampion.class, EntityDataSerializers.VECTOR3);
    private static final EntityDataAccessor<Vector3f> OFFSET = SynchedEntityData.defineId(SeaChampion.class, EntityDataSerializers.VECTOR3);
    private final TideEncounter kind;
    private final ServerBossEvent bar;
    private final Set<ServerPlayer> tracking = new HashSet<>();
    private final Set<UUID> struck = new HashSet<>();
    private final ArrayList<Zone> zones = new ArrayList<>(8);
    private BlockPos home;
    private Vec3 sidestep = Vec3.ZERO;
    private boolean configured, bound, duplicate;
    private int rotation, nextMelee, idleTicks, slideUntil;

    SeaChampion(EntityType<? extends SeaChampion> type, Level level, TideEncounter encounter) {
        super(type, level);
        kind = encounter;
        bar = new ServerBossEvent(getDisplayName(), kind.color, BossEvent.BossBarOverlay.PROGRESS);
        xpReward = kind.boss() ? 75 : 28;
        setPersistenceRequired();
    }

    static AttributeSupplier.Builder attributes(TideEncounter encounter) {
        return stats(encounter.health, encounter.attack, encounter.speed, encounter.armor, encounter.arena * 1.7)
                .add(Attributes.KNOCKBACK_RESISTANCE, encounter.boss() ? 0.85 : 0.52);
    }

    @Override protected void registerGoals() {}

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(PHASE, 1);
        data.define(ORIGIN, BlockPos.ZERO);
        data.define(MARK, new Vector3f());
        data.define(OFFSET, new Vector3f());
    }

    public TideEncounter kind() { return kind; }
    public int phase() { return entityData.get(PHASE); }
    public TideMove move() { return TideMove.byId(action()); }
    public Vec3 origin() { return Vec3.atBottomCenterOf(entityData.get(ORIGIN)).add(new Vec3(entityData.get(OFFSET))); }
    public Vec3 forward() { return Vec3.directionFromRotation(0, bearing()); }
    public Vec3 mark() { return origin().add(new Vec3(entityData.get(MARK))); }
    @Override public boolean canUsePortal(boolean allowPassengers) { return false; }
    @Override public boolean isNoGravity() { return kind != null && kind.boss(); }

    public void bind(BlockPos altar) {
        bound = true;
        home = altar.immutable();
    }

    @Override public void onAddedToLevel() {
        super.onAddedToLevel();
        if (!(level() instanceof ServerLevel server)) return;
        if (home == null) home = blockPosition().below();
        if (bound && !TideBattles.get(server).claim(home, getUUID())) {
            duplicate = true;
            return;
        }
        if (configured || !kind.enabled()) return;
        // 首次生成也尊重指令明确给出的属性。读档以后，无论属性怎样变化都不再覆盖。
        var hp = getAttribute(Attributes.MAX_HEALTH);
        if (hp.getBaseValue() == kind.health) {
            float ratio = getHealth() / getMaxHealth();
            hp.setBaseValue(kind.maximum.get());
            setHealth(ratio * getMaxHealth());
        }
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack.getBaseValue() == kind.attack) attack.setBaseValue(kind.base.get());
        var armor = getAttribute(Attributes.ARMOR);
        if (armor.getBaseValue() == kind.armor) armor.setBaseValue(kind.protection.get());
        configured = true;
        readyAt = tickCount + 15;
        if (kind.boss() && !isNoAi()) {
            start(WAKE, null);
            playSound(kind == TideEncounter.LEVIATHAN ? ForestSounds.WHALE_CALL.get() : SoundEvents.BEACON_POWER_SELECT, 1.65F, 0.65F);
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("SeaAttributesApplied", configured);
        if (home != null) tag.putLong("ArenaOrigin", home.asLong());
        tag.putBoolean("AltarBound", bound);
        tag.putInt("SeaPhase", phase());
        tag.putInt("SeaRotation", rotation);
        tag.putInt("ReadyAfter", Math.max(0, readyAt - tickCount));
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        configured = tag.getBoolean("SeaAttributesApplied");
        if (tag.contains("ArenaOrigin")) home = BlockPos.of(tag.getLong("ArenaOrigin"));
        bound = home != null && tag.getBoolean("AltarBound");
        entityData.set(PHASE, Mth.clamp(tag.getInt("SeaPhase"), 1, 3));
        rotation = Math.floorMod(tag.getInt("SeaRotation"), kind.moves.length - 1);
        readyAt = tickCount + Mth.clamp(tag.getInt("ReadyAfter"), 0, 1200);
    }

    @Override public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        tracking.add(player);
    }

    @Override public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        tracking.remove(player);
        bar.removePlayer(player);
    }

    @Override public void onRemovedFromLevel() {
        if (level() instanceof ServerLevel server && bound && getRemovalReason() != null && getRemovalReason().shouldDestroy()) {
            TideBattles.get(server).release(home, getUUID());
        }
        bar.removeAllPlayers();
        tracking.clear();
        super.onRemovedFromLevel();
    }

    @Override public void die(DamageSource source) {
        super.die(source);
        if (dead) bar.removeAllPlayers();
    }

    private boolean participant(Player player) {
        return player.level() == level() && player.isAlive() && !player.isSpectator() && !player.isCreative()
                && home != null && home.closerToCenterThan(player.position(), kind.arena)
                && Math.abs(home.getY() + 1 - player.getY()) <= 7 && !isAlliedTo(player);
    }

    @Override public void tick() {
        if (level() instanceof ServerLevel && (duplicate || !kind.enabled())) {
            discard();
            return;
        }
        super.tick();
        if (!(level() instanceof ServerLevel server) || !isAlive() || home == null) return;
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        if (tickCount % 5 != 1) return;
        if (!isNoAi()) {
            Player best = null;
            double score = Double.POSITIVE_INFINITY;
            for (var player : server.getEntitiesOfClass(ServerPlayer.class, new AABB(home).inflate(kind.arena, 8, kind.arena))) {
                if (!participant(player)) continue;
                double range = distanceToSqr(player) + (hasLineOfSight(player) ? 0 : 625);
                if (range < score) {
                    best = player;
                    score = range;
                }
            }
            if (best != getTarget()) setTarget(best);
        }
        bar.setName(getDisplayName());
        bar.setColor(phase() == 3 ? BossEvent.BossBarColor.RED : phase() == 2 ? BossEvent.BossBarColor.YELLOW : kind.color);
        for (var viewer : tracking) {
            boolean show = viewer.isAlive() && viewer.level() == server && home.closerToCenterThan(viewer.position(), kind.arena + 5);
            if (show == bar.getPlayers().contains(viewer)) continue;
            if (show) bar.addPlayer(viewer);
            else bar.removePlayer(viewer);
        }
    }

    @Override public boolean hurt(DamageSource source, float damage) {
        if (!source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)
                && (move() == WAKE || source.getEntity() instanceof SeaFoe
                || bound && source.getEntity() instanceof Player player && !participant(player) && !player.isCreative())) return false;
        return super.hurt(source, damage);
    }

    @Override public AABB getBoundingBoxForCulling() {
        return super.getBoundingBoxForCulling().inflate(kind == TideEncounter.LEVIATHAN ? 5.8 : 1.5);
    }

    private void start(TideMove next, LivingEntity target) {
        if (target != null) face(target);
        BlockPos anchor = blockPosition();
        Vec3 center = position();
        if (kind.boss() && bound) {
            // 两座祭坛都比周围地面高，飞行时仍在脚下标出危险范围。
            center = new Vec3(getX(), home.getY() - 1, getZ());
        }
        entityData.set(ORIGIN, anchor);
        entityData.set(OFFSET, center.subtract(Vec3.atBottomCenterOf(anchor)).toVector3f());
        entityData.set(MARK, target == null ? new Vector3f() : target.position().subtract(center).toVector3f());
        struck.clear();
        setDeltaMovement(Vec3.ZERO);
        begin(next.ordinal());
        if (next != WAKE) playSound(kind.warning, 1.12F, 0.8F + phase() * 0.09F);
    }

    @Override protected void fight(LivingEntity current) {
        if (home == null) return;
        if (!home.closerToCenterThan(position(), kind.arena + 3) || getY() < home.getY() - 6) {
            if (level().isLoaded(home)) {
                var to = Vec3.atBottomCenterOf(home.above());
                if (level().noCollision(this, getBoundingBox().move(to.subtract(position())))) {
                    moveTo(to.x, to.y, to.z);
                    rest(25);
                }
            }
            return;
        }
        if (move() != IDLE) {
            perform(move());
            return;
        }
        if (!(current instanceof Player target) || !participant(target)) {
            if (kind.boss()) hover(Vec3.atBottomCenterOf(home.above()).add(0, 0.75, 0));
            else if (tickCount % 35 == 0 && !home.closerToCenterThan(position(), 2.4)) {
                getNavigation().moveTo(home.getX() + 0.5, home.getY() + 1, home.getZ() + 0.5, 0.96);
            }
            if (++idleTicks > 300 && idleTicks % 40 == 0 && getHealth() < getMaxHealth()) {
                heal(getMaxHealth() * 0.03F);
            }
            return;
        }
        idleTicks = 0;
        float fraction = getHealth() / getMaxHealth();
        if (phase() == 1 && fraction <= 0.5F || phase() == 2 && fraction <= 0.25F) {
            entityData.set(PHASE, phase() + 1);
            rotation = kind.moves.length - (phase() == 2 ? 3 : 2);
            start(CHANGE, target);
            return;
        }
        double distance = distanceToSqr(target);
        boolean clear = getSensing().hasLineOfSight(target);
        if (kind == TideEncounter.LEVIATHAN && tickCount < slideUntil && distance < 16) {
            orbit(target);
        } else if (clear && tickCount >= readyAt) {
            int available = Math.min(kind.moves.length - 1, phase() + 1);
            TideMove skill = kind.moves[1 + rotation % available];
            rotation = (rotation + 1) % available;
            start(skill, target);
        } else if (clear && tickCount >= nextMelee && distance <= kind.moves[0].reach * kind.moves[0].reach) {
            start(kind.moves[0], target);
        } else if (kind.boss()) {
            orbit(target);
        } else pursue(target, phase() == 3 ? 1.19 : 1.04);
    }

    // 目标点落在玩家周围的圆弧上。长吻贴住视角时先拉开距离，再准备下一次攻击。
    private void orbit(Player target) {
        Vec3 radial = position().subtract(target.position()).multiply(1, 0, 1);
        if (radial.lengthSqr() < 0.01) radial = forward().scale(-1);
        boolean whale = kind == TideEncounter.LEVIATHAN;
        Vec3 offset = radial.normalize().yRot((rotation & 1) == 0 ? 0.41F : -0.41F).scale(whale ? 6.45 : 3.45);
        Vec3 destination = target.position().add(offset).add(0, whale ? 0.12 : 0.58, 0);
        // 冲到圣堂边缘时，沿墙滑出柱间的窄位。选定一侧后坚持几刻，避免贴墙反复换向。
        if (whale && radial.horizontalDistanceSqr() < 20 && (horizontalCollision || tickCount < slideUntil)) {
            if (tickCount >= slideUntil) {
                Vec3 across = radial.normalize().yRot(Mth.PI / 2);
                if (across.dot(Vec3.atBottomCenterOf(home).subtract(position())) < 0) across = across.scale(-1);
                if (!level().noCollision(this, getBoundingBox().move(across.scale(0.6)))) across = across.scale(-1);
                sidestep = across.scale(4.4);
                slideUntil = tickCount + 10;
            }
            destination = position().add(sidestep);
        }
        if (!home.closerToCenterThan(destination, kind.arena - 1)) destination = Vec3.atBottomCenterOf(home.above());
        hover(destination, whale && radial.horizontalDistanceSqr() < 20 ? 1.55 : 1);
        float heading = (float)Mth.atan2(radial.x, -radial.z) * Mth.RAD_TO_DEG;
        setYRot(Mth.approachDegrees(getYRot(), heading, 16));
        setYBodyRot(getYRot());
        getLookControl().setLookAt(target, 28, 22);
    }

    private void hover(Vec3 goal) {
        hover(goal, 1);
    }

    private void hover(Vec3 goal, double pace) {
        Vec3 delta = goal.subtract(position());
        double speed = getAttributeValue(Attributes.MOVEMENT_SPEED) * pace;
        var travel = delta.normalize().scale(Math.min(speed, delta.length() * 0.16));
        if (horizontalCollision && getY() < home.getY() + 4) travel = travel.add(0, 0.24, 0);
        setDeltaMovement(getDeltaMovement().lerp(travel, 0.31));
    }

    private void perform(TideMove skill) {
        int t = elapsed();
        // 收招时允许转身。持续写回起手角度会抵消绕行，把长吻卡在玩家视角内。
        if (!kind.boss() || t < skill.wind + skill.duration) holdBearing();
        if (t >= skill.end()) {
            int wait = skill == WAKE || skill == CHANGE ? 9 : kind.cooldown(phase());
            if (skill == kind.moves[0]) {
                nextMelee = tickCount + 14;
                begin(0);
            } else rest(wait);
            struck.clear();
            return;
        }
        if (!skill.active(t)) {
            if (kind.boss() && t >= skill.wind + skill.duration && getTarget() instanceof Player player
                    && participant(player)) orbit(player);
            else setDeltaMovement(0, kind.boss() ? 0 : getDeltaMovement().y, 0);
            return;
        }
        if (t == skill.wind) playSound(kind.impact, 1.32F, kind == TideEncounter.LEVIATHAN ? 0.62F : 1.08F);
        if (skill.dash()) {
            var rush = forward().scale(skill.reach / skill.duration);
            setDeltaMovement(rush.x, kind.boss() ? 0 : getDeltaMovement().y, rush.z);
        }
        zones.clear();
        skill.zones(origin(), forward(), mark(), t, phase(), zones::add);
        for (var player : level().getEntitiesOfClass(ServerPlayer.class, new AABB(home).inflate(kind.arena, 8, kind.arena))) {
            if (!participant(player) || struck.contains(player.getUUID())) continue;
            if (skill.dash() && !getBoundingBox().inflate(0.78, 1, 0.78).intersects(player.getBoundingBox())) continue;
            for (var zone : zones) {
                double dy = player.getY() - zone.center().y;
                if (dy < -2.5 || dy > (skill.wave() ? 0.85 : 3.4) || !zone.contains(player.position())) continue;
                struck.add(player.getUUID());
                if (hit(player, kind.multiplier(skill))) impact(player, skill);
                break;
            }
        }
    }

    private void impact(ServerPlayer player, TideMove skill) {
        boolean pull = skill == RETURN_TOLL || skill == DIRGE;
        if (pull || skill.dash() || skill == HAMMER || skill == TOLL) {
            double sign = pull ? -1 : 1;
            player.knockback(pull ? 0.22 : 0.26, sign * (getX() - player.getX()), sign * (getZ() - player.getZ()));
            player.hurtMarked = true;
        }
        if (skill == CORAL || skill == CLAWS || skill == RIBS) {
            player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 36, 0));
        }
    }

    @Override protected SoundEvent getHurtSound(DamageSource source) {
        return switch (kind) {
            case WARDEN -> SoundEvents.IRON_GOLEM_HURT;
            case CAPTAIN -> SoundEvents.DROWNED_HURT;
            case CROWN -> SoundEvents.TURTLE_HURT;
            case NAVIGATOR -> SoundEvents.GUARDIAN_HURT;
            case LEVIATHAN -> SoundEvents.ELDER_GUARDIAN_HURT;
        };
    }

    @Override protected SoundEvent getDeathSound() {
        return switch (kind) {
            case WARDEN -> SoundEvents.IRON_GOLEM_DEATH;
            case CAPTAIN -> SoundEvents.CHAIN_BREAK;
            case CROWN -> SoundEvents.TURTLE_DEATH;
            case NAVIGATOR -> SoundEvents.GUARDIAN_DEATH;
            case LEVIATHAN -> ForestSounds.WHALE_SONG.get();
        };
    }
}
