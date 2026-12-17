package com.hp.caveexpansion.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.entity.RotwoodBeetle.*;

// 每次施放只同步一个短命实体。根数为零表示盾牌回旋，伤害与目标记录只留在服务端。
public final class RotwoodPulse extends Entity {
    private static final EntityDataAccessor<Byte> ROOTS = SynchedEntityData.defineId(RotwoodPulse.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Float> AIM = SynchedEntityData.defineId(RotwoodPulse.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(RotwoodPulse.class, EntityDataSerializers.LONG);
    private final Set<UUID> hit = new HashSet<>();
    private Player caster;
    private float power;

    public RotwoodPulse(EntityType<? extends RotwoodPulse> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    static int countRoots(Entity source, Vec3 direction) {
        Level level = source.level();
        for (int i = 1; i <= ROOT_COUNT; i++) {
            Vec3 tip = source.position().add(direction.scale(i * ROOT_GAP));
            BlockPos floor = BlockPos.containing(tip.add(0, -0.1, 0));
            if (!level.isLoaded(floor) || !level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)
                    || level.clip(new ClipContext(source.position().add(0, 0.35, 0), tip.add(0, 0.35, 0),
                    ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, source)).getType() != HitResult.Type.MISS) return i - 1;
        }
        return ROOT_COUNT;
    }

    static boolean cast(Player player, int roots, float power) {
        RotwoodPulse pulse = new RotwoodPulse(ForestMobs.ROTWOOD_PULSE.get(), player.level());
        pulse.caster = player;
        pulse.power = power;
        pulse.setPos(player.position());
        pulse.entityData.set(ROOTS, (byte) roots);
        pulse.entityData.set(AIM, player.getYRot());
        pulse.entityData.set(START, player.level().getGameTime());
        if (!player.level().addFreshEntity(pulse)) return false;
        pulse.playSound(roots == 0 ? SoundEvents.PLAYER_ATTACK_SWEEP : SoundEvents.MACE_SMASH_GROUND, 1, 0.82F);
        return true;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        data.define(ROOTS, (byte) 0);
        data.define(AIM, 0F);
        data.define(START, 0L);
    }

    public int roots() {
        return entityData.get(ROOTS);
    }

    public Vec3 direction() {
        return Vec3.directionFromRotation(0, entityData.get(AIM));
    }

    public float age(float partial) {
        return Math.max(0, level().getGameTime() - entityData.get(START)) + partial;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        boolean spin = roots() == 0;
        int age = (int) age(0);
        if (caster == null || !caster.isAlive() || caster.isSpectator() || caster.level() != level()
                || age > (spin ? 14 : 15 + (roots() - 1) * ROOT_INTERVAL)) {
            discard();
            return;
        }
        // 在格挡事件结束后才结算反震，避免在伤害回调里递归触发战斗事件。
        int step = age - 1;
        if (step < 0 || (spin ? step != 0 : step % ROOT_INTERVAL != 0 || step / ROOT_INTERVAL >= roots())) return;
        Vec3 center = spin ? position() : position().add(direction().scale((1 + step / ROOT_INTERVAL) * ROOT_GAP));
        float radius = spin ? SPIN_REACH : ROOT_RADIUS;
        playSound(spin ? SoundEvents.BAMBOO_WOOD_BREAK : SoundEvents.WOOD_BREAK, 0.8F, 0.8F + step * 0.04F);
        for (var mob : level().getEntitiesOfClass(Mob.class, new AABB(BlockPos.containing(center)).inflate(radius, 2, radius))) {
            if (!(mob instanceof Enemy) && mob.getTarget() != caster) continue;
            Vec3 delta = mob.position().subtract(center);
            if (!mob.isAlive() || Math.abs(delta.y) > 1.6 || delta.horizontalDistanceSqr() > radius * radius
                    || caster.isAlliedTo(mob) || !caster.canAttack(mob) || !caster.hasLineOfSight(mob)
                    || !hit.add(mob.getUUID())) continue;
            if (mob.hurtServer(server, damageSources().playerAttack(caster), power) && !spin && mob.isAlive()) {
                mob.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0), caster);
            }
        }
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {}
}
