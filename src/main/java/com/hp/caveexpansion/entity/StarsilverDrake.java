package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

import static com.hp.caveexpansion.entity.DrakeSkill.*;

public final class StarsilverDrake extends Monster {
    private static final String CONFIGURED = "caveexpansion:starsilver_drake_configured";
    private static final byte ALERT = 0, DORMANT = 1, WAKING = 2;
    public static final int WAKE_TICKS = 16;
    private static final int PALACE_RADIUS = 18;

    private static final EntityDataAccessor<Byte> REST = SynchedEntityData.defineId(StarsilverDrake.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Byte> SKILL = SynchedEntityData.defineId(StarsilverDrake.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(StarsilverDrake.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> AIM = SynchedEntityData.defineId(StarsilverDrake.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> REACH = SynchedEntityData.defineId(StarsilverDrake.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Integer> MASK = SynchedEntityData.defineId(StarsilverDrake.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Vector3f> MARK = SynchedEntityData.defineId(StarsilverDrake.class, EntityDataSerializers.VECTOR3);
    private final ServerBossEvent bar = new ServerBossEvent(getDisplayName(), BossEvent.BossBarColor.BLUE, BossEvent.BossBarOverlay.PROGRESS);
    private final Set<ServerPlayer> viewers = new HashSet<>();
    private final Set<UUID> struck = new HashSet<>();
    private int nextAttack, nextStar, nextBeam, nextSpires, nextSweep;
    private DrakeSkill previous = IDLE;

    public StarsilverDrake(EntityType<? extends StarsilverDrake> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 26)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.75).add(Attributes.ATTACK_KNOCKBACK, 0)
                .add(Attributes.MAX_HEALTH, StarsilverDrakeConfig.DEFAULT_HEALTH)
                .add(Attributes.ATTACK_DAMAGE, StarsilverDrakeConfig.DEFAULT_ATTACK)
                .add(Attributes.ARMOR, StarsilverDrakeConfig.DEFAULT_ARMOR);
    }

    @Override
    public void onAddedToWorld() {
        super.onAddedToWorld();
        if (level().isClientSide || getPersistentData().getBoolean(CONFIGURED)) return;

        // 保留召唤时已指定的属性，后续读档也不再套用配置。
        var health = getAttribute(Attributes.MAX_HEALTH);
        if (health.getBaseValue() == StarsilverDrakeConfig.DEFAULT_HEALTH) {
            float fraction = getHealth() / getMaxHealth();
            health.setBaseValue(StarsilverDrakeConfig.HEALTH.get());
            setHealth(fraction * getMaxHealth());
        }
        var attack = getAttribute(Attributes.ATTACK_DAMAGE);
        if (attack.getBaseValue() == StarsilverDrakeConfig.DEFAULT_ATTACK) {
            attack.setBaseValue(StarsilverDrakeConfig.ATTACK.get());
        }
        var armor = getAttribute(Attributes.ARMOR);
        if (armor.getBaseValue() == StarsilverDrakeConfig.DEFAULT_ARMOR) {
            armor.setBaseValue(StarsilverDrakeConfig.ARMOR.get());
        }
        getPersistentData().putBoolean(CONFIGURED, true);
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        // 长尾和双角超出躯干碰撞箱，只扩大渲染裁剪范围。
        float scale = getScale();
        return super.getBoundingBoxForCulling().inflate(4.25 * scale, 2.25 * scale, 4.25 * scale);
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(REST, ALERT);
        this.entityData.define(SKILL, (byte) 0);
        this.entityData.define(START, 0L);
        this.entityData.define(AIM, 0F);
        this.entityData.define(REACH, 0F);
        this.entityData.define(MASK, 0);
        this.entityData.define(MARK, new Vector3f());
    }

    public boolean guardPalace(BlockPos post) {
        if (!StarsilverDrakeConfig.PALACE.get()) return false;
        restrictTo(post.immutable(), PALACE_RADIUS);
        entityData.set(REST, DORMANT);
        return true;
    }

    public boolean dormant() {
        return entityData.get(REST) == DORMANT;
    }

    public boolean waking() {
        return entityData.get(REST) == WAKING;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (hasRestriction()) tag.putLong("PalacePost", getRestrictCenter().asLong());
        if (dormant()) tag.putBoolean("PalaceDormant", true);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("PalacePost")) restrictTo(BlockPos.of(tag.getLong("PalacePost")), PALACE_RADIUS);
        entityData.set(REST, tag.getBoolean("PalaceDormant") ? DORMANT : ALERT);
    }

    public DrakeSkill skill() {
        return DrakeSkill.byId(entityData.get(SKILL));
    }

    public float elapsed(float partial) {
        return Math.max(0, level().getGameTime() - entityData.get(START)) + partial;
    }

    public float aim() {
        return entityData.get(AIM);
    }

    public Vec3 forward() {
        return Vec3.directionFromRotation(0, aim());
    }

    public Vec3 mark() {
        return new Vec3(entityData.get(MARK));
    }

    public float reach() {
        return entityData.get(REACH);
    }

    public int mask() {
        return entityData.get(MASK);
    }

    public boolean enraged() {
        return getHealth() <= getMaxHealth() * 0.5F;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, 4, true, false,
                target -> isWithinRestriction(target.blockPosition())) {
            @Override public boolean canUse() { return entityData.get(REST) == ALERT && isWithinRestriction() && super.canUse(); }
        });
    }

    private boolean enemy(LivingEntity target) {
        return target instanceof Player player && target.level() == level() && target.isAlive()
                && !player.isCreative() && !player.isSpectator() && canAttack(player) && !isAlliedTo(player);
    }

    private void awaken(Player player) {
        entityData.set(START, level().getGameTime());
        entityData.set(REST, WAKING);
        if (isWithinRestriction(player.blockPosition())) setTarget(player);
        playSound(ForestSounds.DRAKE_AWAKEN.get(), 1.25F, 1);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hit = super.hurt(source, amount);
        if (hit && isAlive() && !level().isClientSide && dormant()
                && source.getEntity() instanceof Player player && enemy(player)) awaken(player);
        return hit;
    }

    @Override
    public boolean canBeSeenAsEnemy() {
        return !dormant() && super.canBeSeenAsEnemy();
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (dormant()) {
            if (tickCount % 5 == 0) {
                int range = StarsilverDrakeConfig.WAKE_RANGE.get();
                Player visitor = level().getNearestPlayer(getX(), getY(), getZ(), range,
                        other -> other instanceof Player player && distanceToSqr(player) < range * range
                                && enemy(player) && hasLineOfSight(player));
                if (visitor != null) awaken(visitor);
            }
            return;
        }
        if (waking()) {
            if (elapsed(0) < WAKE_TICKS) return;
            entityData.set(REST, ALERT);
        }
        if (skill() != IDLE) {
            advance(skill(), (int) elapsed(0));
            return;
        }
        LivingEntity target = getTarget();
        if (!enemy(target) || !isWithinRestriction(target.blockPosition()) || !isWithinRestriction()) {
            if (target != null) {
                setTarget(null);
                getNavigation().stop();
            }
            if (hasRestriction() && tickCount % 20 == 0 && !getRestrictCenter().closerToCenterThan(position(), 2)) {
                BlockPos post = getRestrictCenter();
                getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 1);
            }
            return;
        }
        Vec3 delta = target.position().subtract(position());
        double range = delta.horizontalDistance();
        if (tickCount >= nextAttack && onGround() && range <= BEAM_RANGE && hasLineOfSight(target)) {
            float yaw = (float) Mth.atan2(-delta.x, delta.z) * Mth.RAD_TO_DEG;
            if (chooseAttack(target, range, yaw)) return;
        }
        getLookControl().setLookAt(target, 40, 30);
        if (range <= 3 && Math.abs(delta.y) <= 1.25 && hasLineOfSight(target)) getNavigation().stop();
        else if (tickCount % 6 == 0) getNavigation().moveTo(target, enraged() ? 1.22 : 1.05);
    }

    private boolean chooseAttack(LivingEntity target, double range, float yaw) {
        Vec3 front = Vec3.directionFromRotation(0, yaw);
        if (enraged() && tickCount >= nextStar && range <= 13) {
            Vec3 p = target.position();
            var floor = level().clip(new ClipContext(p.add(0, 0.3, 0), p.add(0, -4, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
            if (floor.getType() == HitResult.Type.BLOCK) {
                Vec3 center = floor.getLocation();
                int sites = 1;
                for (int i = 1; i <= 4; i++) {
                    Vec3 spot = star(center, front, i);
                    if (clearFloor(center, spot)) sites |= 1 << i;
                }
                entityData.set(MARK, center.subtract(position()).toVector3f());
                entityData.set(MASK, sites);
                nextStar = tickCount + StarsilverDrakeConfig.STAR_DELAY.get();
                return begin(STARFALL, yaw, ForestSounds.DRAKE_STARFALL.get());
            }
        }
        double dy = target.getY() - getY();
        if (dy > 2.0 || dy < -1.25) return false;
        if (range <= 3.9 && previous != BITE && previous != SWEEP) return begin(BITE, yaw, ForestSounds.DRAKE_BITE_WINDUP.get());
        if (range <= TAIL_REACH && dy < 0.78 && tickCount >= nextSweep) {
            nextSweep = tickCount + 68;
            return begin(SWEEP, yaw, SoundEvents.TRIDENT_RETURN);
        }
        if (range <= 9.5 && tickCount >= nextSpires) {
            int sites = 0;
            for (int lane = -1; lane <= 1; lane++) {
                for (int row = 0; row < ROWS; row++) {
                    if (!clearFloor(position(), position().add(spire(front, row, lane)))) break;
                    sites |= spireBit(row, lane);
                }
            }
            int targetRow = Mth.clamp((int) Math.round((range - SPIRE_START) / SPIRE_GAP), 0, ROWS - 1);
            if ((sites & spireBit(targetRow, 0)) != 0) {
                entityData.set(MASK, sites);
                nextSpires = tickCount + 78;
                return begin(SPIRES, yaw, ForestSounds.DRAKE_SPIRES.get());
            }
        }
        if (range >= 4 && tickCount >= nextBeam) {
            Vec3 start = position().add(0, BEAM_HEIGHT, 0);
            Vec3 end = level().clip(new ClipContext(start, start.add(front.scale(BEAM_RANGE)),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
            float length = (float) end.subtract(start).length();
            if (length > 3.2 && length >= range) {
                entityData.set(REACH, length);
                nextBeam = tickCount + 72;
                return begin(BREATH, yaw, ForestSounds.DRAKE_CHARGE.get());
            }
        }
        return range <= BITE_REACH && begin(BITE, yaw, ForestSounds.DRAKE_BITE_WINDUP.get());
    }

    private boolean clearFloor(Vec3 from, Vec3 to) {
        BlockPos floor = BlockPos.containing(to.add(0, -0.1, 0));
        return level().isLoaded(floor) && level().getBlockState(floor).isFaceSturdy(level(), floor, Direction.UP)
                && level().clip(new ClipContext(from.add(0, 0.35, 0), to.add(0, 0.35, 0),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private boolean begin(DrakeSkill move, float yaw, SoundEvent sound) {
        getNavigation().stop();
        struck.clear();
        entityData.set(AIM, yaw);
        entityData.set(START, level().getGameTime());
        entityData.set(SKILL, (byte) move.ordinal());
        previous = move;
        playSound(sound, 1.15F, move == SWEEP ? 0.88F : 1);
        return true;
    }

    @Override
    public void travel(Vec3 input) {
        if (isEffectiveAi() && entityData.get(REST) != ALERT) {
            setYBodyRot(getYRot());
            setYHeadRot(getYRot());
            setDeltaMovement(0, getDeltaMovement().y, 0);
            super.travel(Vec3.ZERO);
        } else if (isEffectiveAi() && skill() != IDLE) {
            setYRot(aim());
            setYBodyRot(aim());
            setYHeadRot(aim());
            setDeltaMovement(0, getDeltaMovement().y, 0);
            super.travel(Vec3.ZERO);
        } else super.travel(input);
    }

    private void advance(DrakeSkill move, int time) {
        if (time >= move.duration || (!onGround() && getDeltaMovement().y < -0.4)) {
            entityData.set(SKILL, (byte) 0);
            int delay = StarsilverDrakeConfig.RECOVERY.get();
            nextAttack = tickCount + (enraged() ? delay * 3 / 4 : delay);
            return;
        }
        if (time == move.hit - 3) playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.15F, 1.7F);
        if (!move.active(time)) return;
        if (time == move.hit) {
            playSound(switch (move) {
                case BITE -> ForestSounds.DRAKE_BITE.get();
                case SWEEP -> SoundEvents.PLAYER_ATTACK_SWEEP;
                case BREATH -> ForestSounds.DRAKE_BREATH.get();
                default -> SoundEvents.WARDEN_ATTACK_IMPACT;
            }, 1.55F, move == BITE || move == BREATH ? 1 : 0.85F);
            playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 1.1F, 0.75F);
        }
        if (move == SPIRES || move == STARFALL) {
            int row = (time - move.hit) / 2;
            if (move == SPIRES && (mask() & (7 << (row * 3))) == 0) return;
            Vec3 point = position().add(move == SPIRES ? spire(forward(), row, 0) : mark());
            level().playSound(null, BlockPos.containing(point), SoundEvents.GLASS_BREAK, getSoundSource(),
                    0.85F, 0.8F + (time - move.hit) * 0.08F);
        }
        double multiplier = switch (move) {
            case BITE -> StarsilverDrakeConfig.BITE.get();
            case SWEEP -> StarsilverDrakeConfig.SWEEP.get();
            case SPIRES -> StarsilverDrakeConfig.SPIRES.get();
            case BREATH -> StarsilverDrakeConfig.BREATH.get();
            case STARFALL -> StarsilverDrakeConfig.STARFALL.get();
            case IDLE -> 0;
        };
        Vec3 axis = forward(), center = mark();
        for (var player : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(19, 8, 19))) {
            if (!enemy(player) || struck.contains(player.getUUID())
                    || !move.touches(time, player.position().subtract(position()), axis, center, mask(), reach())
                    || !hasLineOfSight(player)) continue;
            struck.add(player.getUUID());
            if (multiplier > 0) player.hurt(damageSources().mobAttack(this),
                    (float) (getAttributeValue(Attributes.ATTACK_DAMAGE) * multiplier));
        }
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        viewers.add(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        viewers.remove(player);
        bar.removePlayer(player);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive() || dormant()) return;
        if (isNoAi() && skill() != IDLE) entityData.set(SKILL, (byte) 0);
        bar.setProgress(Mth.clamp(getHealth() / getMaxHealth(), 0, 1));
        if (tickCount % 5 != 1) return;
        bar.setName(getDisplayName());
        bar.setColor(enraged() ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.BLUE);
        for (var viewer : viewers) {
            boolean nearby = viewer.isAlive() && viewer.level() == level() && distanceToSqr(viewer) <= 32 * 32;
            if (nearby && !bar.getPlayers().contains(viewer)) bar.addPlayer(viewer);
            else if (!nearby && bar.getPlayers().contains(viewer)) bar.removePlayer(viewer);
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (dead && !level().isClientSide) bar.removeAllPlayers();
    }

    @Override
    public void onRemovedFromWorld() {
        bar.removeAllPlayers();
        viewers.clear();
        super.onRemovedFromWorld();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ForestSounds.DRAKE_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ForestSounds.DRAKE_DEATH.get();
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 1.9F;
    }
}
