package com.hp.caveexpansion.entity;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.common.IShearable;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class ParasolCrab extends PathfinderMob implements IShearable {
    private static final EntityDataAccessor<Boolean> RIPE =
            SynchedEntityData.defineId(ParasolCrab.class, EntityDataSerializers.BOOLEAN);
    private int growTicks;
    private static final EntityDataAccessor<Boolean> TUCKED =
            SynchedEntityData.defineId(ParasolCrab.class, EntityDataSerializers.BOOLEAN);
    private static final int SNAP_LENGTH = 13;
    private static final byte SNAP_EVENT = 4;
    private BlockPos stipe;
    private int searchTicks, awakeTicks, restTicks, angryTicks, nextAttack;
    private int snapTicks;
    private float fold, previousFold;

    public ParasolCrab(EntityType<? extends ParasolCrab> type, Level level) {
        super(type, level);
        awakeTicks = 35 + random.nextInt(55);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 18).add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.21).add(Attributes.FOLLOW_RANGE, 16)
                .add(Attributes.ATTACK_DAMAGE, 3).add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    private static BlockPos nearbyStipe(LevelReader world, BlockPos pos) {
        if (!world.isAreaLoaded(pos, 8)) return null;
        return BlockPos.findClosestMatch(pos, 8, 3, p -> world.getBlockState(p).is(STIPE.get())
                && world.getBlockState(p.above()).is(STIPE.get())).map(BlockPos::immutable).orElse(null);
    }

    public static boolean canSpawn(EntityType<ParasolCrab> type, LevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        var floor = level.getBlockState(pos.below());
        return (floor.is(HUMUS.get()) || floor.is(Blocks.MOSS_BLOCK) || floor.is(STIPE.get()))
                && level.getBiome(pos).is(FOREST) && nearbyStipe(level, pos) != null;
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return distanceSquared > ForestFloorSpawner.KEEP_DISTANCE_SQUARED;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SnapGoal());
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1.05));
        goalSelector.addGoal(3, new DisguiseGoal());
        var stroll = new WaterAvoidingRandomStrollGoal(this, 0.84);
        stroll.setInterval(65);
        goalSelector.addGoal(4, stroll);
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(TUCKED, false);
        data.define(RIPE, true);
    }

    public boolean ripe() { return entityData.get(RIPE); }

    @Override
    public boolean isShearable(Player player, ItemStack tool, Level level, BlockPos pos) {
        return isAlive() && ripe() && getTarget() == null;
    }

    @Override
    public List<ItemStack> onSheared(Player player, ItemStack tool, Level level, BlockPos pos) {
        if (level.isClientSide() || !isShearable(player, tool, level, pos)) return List.of();
        growTicks = 1200;
        entityData.set(RIPE, false);
        entityData.set(TUCKED, false);
        restTicks = 0;
        awakeTicks = 140;
        playSound(SoundEvents.MOOSHROOM_SHEAR, 0.7F, 1.35F);
        if (player != null && !isLeashed() && !isNoAi()) {
            var away = DefaultRandomPos.getPosAway(this, 7, 3, player.position());
            if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1.35);
        }
        return List.of(new ItemStack(ForestMobs.AMBER_FUNGUS.get()));
    }

    public boolean disguised() {
        return entityData.get(TUCKED);
    }

    public float concealment(float partial) {
        return Mth.lerp(partial, previousFold, fold);
    }

    public float snapTime(float partial) {
        return snapTicks <= 0 ? 0 : SNAP_LENGTH - snapTicks + partial;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide()) {
            previousFold = fold;
            fold = Mth.clamp(fold + (disguised() ? 1 / 12.0F : -0.125F), 0, 1);
            if (snapTicks > 0) snapTicks--;
        }
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == SNAP_EVENT) snapTicks = SNAP_LENGTH;
        else super.handleEntityEvent(event);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!super.hurtServer(level, source, amount)) return false;
        if (isAlive() && !isNoAi()) {
            if (disguised()) {
                entityData.set(TUCKED, false);
                nextAttack = Math.max(nextAttack, tickCount + 9);
                playSound(SoundEvents.ARMADILLO_UNROLL_START, 0.5F, 1.2F);
            }
            awakeTicks = 130;
            restTicks = 0;
            if (source.getEntity() instanceof LivingEntity attacker && validEnemy(attacker)) {
                angryTicks = 220;
                setTarget(attacker);
            }
        }
        return true;
    }

    private boolean validEnemy(LivingEntity enemy) {
        return enemy != null && enemy.level() == level() && enemy.isAlive() && !enemy.isRemoved()
                && !(enemy instanceof ParasolCrab) && canAttack(enemy) && !isAlliedTo(enemy)
                && distanceToSqr(enemy) <= 256 && (stipe == null || stipe.distSqr(enemy.blockPosition()) < 324);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (angryTicks > 0) angryTicks--;
        if (awakeTicks > 0) awakeTicks--;
        if (growTicks > 0 && disguised()) {
            growTicks -= stipe != null && stipe.distSqr(blockPosition()) <= 36 ? 2 : 1;
            if (growTicks <= 0) entityData.set(RIPE, true);
        }
        LivingEntity enemy = getTarget();
        if (enemy != null && (angryTicks <= 0 || !validEnemy(enemy))) setTarget(null);
        if (isLeashed()) return;
        // 仅检查原来选中的菌柄。菌柄消失或被带离菌林后才重新查找。
        if (stipe != null && (tickCount % 20 == 0 || tickCount == 1)) {
            if (stipe.distSqr(blockPosition()) > 576 || !level.isLoaded(stipe)
                    || !level.getBlockState(stipe).is(STIPE.get())) {
                if (stipe.equals(getHomePosition())) clearHome();
                stipe = null;
            } else if (!hasHome()) {
                setHomeTo(stipe, 8);
            }
        }
        if (stipe == null && --searchTicks <= 0) {
            searchTicks = 170 + random.nextInt(85);
            stipe = nearbyStipe(level, blockPosition());
            if (stipe != null) setHomeTo(stipe, 8);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (stipe != null) output.putLong("Stipe", stipe.asLong());
        output.putInt("AwakeTicks", awakeTicks);
        output.putInt("FungusGrowth", Math.max(0, growTicks));
        output.putInt("RestTicks", disguised() ? restTicks : 0);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        growTicks = Mth.clamp(input.getIntOr("FungusGrowth", 0), 0, 1200);
        entityData.set(RIPE, growTicks == 0);
        stipe = input.getLong("Stipe").map(BlockPos::of).orElse(null);
        input.getInt("AwakeTicks").ifPresent(v -> awakeTicks = Mth.clamp(v, 0, 200));
        restTicks = Mth.clamp(input.getIntOr("RestTicks", 0), 0, 400);
        entityData.set(TUCKED, restTicks > 0);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SHROOMLIGHT_HIT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SHROOMLIGHT_BREAK;
    }

    private final class DisguiseGoal extends Goal {
        private DisguiseGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return awakeTicks <= 0 && getTarget() == null && onGround() && !isInWater()
                    && !isOnFire() && !isLeashed() && isWithinHome()
                    && (disguised() || getNavigation().isDone() && getDeltaMovement().horizontalDistanceSqr() < 0.0025);
        }

        @Override
        public void start() {
            getNavigation().stop();
            if (restTicks <= 0) restTicks = (stipe == null ? 85 : 155) + random.nextInt(145);
            entityData.set(TUCKED, true);
        }

        @Override
        public boolean canContinueToUse() {
            return restTicks > 0 && disguised() && canUse();
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (restTicks > 0) restTicks--;
        }

        @Override
        public void stop() {
            entityData.set(TUCKED, false);
            restTicks = 0;
            awakeTicks = Math.max(awakeTicks, 70 + random.nextInt(85));
        }
    }

    private final class SnapGoal extends Goal {
        private int strikeAt, repathAt;
        private LivingEntity committed;

        private SnapGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return angryTicks > 0 && validEnemy(getTarget());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (angryTicks <= 0 || !validEnemy(target)) return;
            getLookControl().setLookAt(target, 35, 25);
            boolean inReach = isWithinMeleeAttackRange(target) && hasLineOfSight(target);
            if (committed != null) {
                if (tickCount >= strikeAt) {
                    // 先张螯，再复核目标和距离。普通夹击使用原版攻击属性、伤害事件与击退抗性。
                    if (committed == target && inReach && level() instanceof ServerLevel server) doHurtTarget(server, target);
                    playSound(SoundEvents.ARMADILLO_SCUTE_DROP, 0.7F, 1.6F);
                    committed = null;
                }
                return;
            }
            if (inReach) {
                getNavigation().stop();
                if (tickCount >= nextAttack) {
                    level().broadcastEntityEvent(ParasolCrab.this, SNAP_EVENT);
                    playSound(SoundEvents.ARMADILLO_BRUSH, 0.55F, 1.55F);
                    committed = target;
                    strikeAt = tickCount + 6;
                    nextAttack = tickCount + 28;
                }
            } else if (tickCount >= repathAt) {
                getNavigation().moveTo(target, 1.24);
                repathAt = tickCount + 9;
            }
        }

        @Override
        public void stop() {
            committed = null;
            getNavigation().stop();
        }
    }
}
