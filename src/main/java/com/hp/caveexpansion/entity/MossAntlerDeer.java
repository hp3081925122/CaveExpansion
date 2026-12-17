package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import java.util.EnumSet;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.BreedGoal;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.FollowParentGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.IForgeShearable;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class MossAntlerDeer extends Animal implements IForgeShearable {
    private static final EntityDataAccessor<Integer> BROWSES_LEFT =
            SynchedEntityData.defineId(MossAntlerDeer.class, EntityDataSerializers.INT);
    private static final byte CALM = 0, GRAZE = 1, ALERT = 2, FLEE = 3;
    private static final EntityDataAccessor<Byte> POSTURE =
            SynchedEntityData.defineId(MossAntlerDeer.class, EntityDataSerializers.BYTE);
    private int alarmUntil, guardUntil;
    private Vec3 threat;
    private MossAntlerDeer calf;
    private float graze, oldGraze;

    public MossAntlerDeer(EntityType<? extends MossAntlerDeer> type, Level level) {
        super(type, level);
        setMaxUpStep(1.0F);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 22).add(Attributes.MOVEMENT_SPEED, 0.255)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    private static boolean pasture(BlockState state) {
        return state.is(HUMUS.get()) || state.is(Blocks.MOSS_BLOCK);
    }

    public static boolean canSpawn(EntityType<MossAntlerDeer> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        if (!level.getBiome(pos).is(FOREST) || !pasture(level.getBlockState(pos.below()))) return false;
        var box = type.getAABB(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
        return level.noCollision(box.inflate(0.18, 0, 0.18).expandTowards(0, 0.65, 0))
                && !level.containsAnyLiquid(box);
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                         SpawnGroupData data, CompoundTag tag) {
        return super.finalizeSpawn(level, difficulty, reason, data == null ? new AgeableMobGroupData(0.25F) : data, tag);
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return pasture(level.getBlockState(pos.below())) ? 4 : 0;
    }

    @Override
    public boolean isFood(ItemStack stack) {
        return stack.is(FRUIT.get().asItem());
    }

    @Override
    public MossAntlerDeer getBreedOffspring(ServerLevel level, AgeableMob partner) {
        return ForestMobs.MOSS_ANTLER_DEER.get().create(level);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new EscapeGoal());
        goalSelector.addGoal(2, new BreedGoal(this, 1.0));
        goalSelector.addGoal(3, new TemptGoal(this, 1.05, Ingredient.of(FRUIT.get()), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.16));
        goalSelector.addGoal(5, new RegroupGoal());
        goalSelector.addGoal(6, new BrowseGoal());
        goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.78));
        goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 6));
        goalSelector.addGoal(9, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(POSTURE, CALM);
        this.entityData.define(BROWSES_LEFT, 0);
    }

    public boolean mossy() {
        return !isBaby() && entityData.get(BROWSES_LEFT) == 0;
    }

    @Override
    public boolean isShearable(ItemStack tool, Level level, BlockPos pos) {
        return isAlive() && mossy();
    }

    @Override
    public List<ItemStack> onSheared(Player player, ItemStack tool, Level level, BlockPos pos, int fortune) {
        if (level.isClientSide || !isShearable(tool, level, pos)) return List.of();
        entityData.set(BROWSES_LEFT, 3);
        playSound(SoundEvents.MOOSHROOM_SHEAR, 0.7F, 1.15F);
        return List.of(new ItemStack(ForestMobs.ANTLER_MOSS.get(), 1 + random.nextInt(3)));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MossBrowsesLeft", entityData.get(BROWSES_LEFT));
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        RanchGoal.restoreYard(this);
        entityData.set(BROWSES_LEFT, Mth.clamp(tag.getInt("MossBrowsesLeft"), 0, 3));
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            oldGraze = graze;
            graze = Mth.approach(graze, entityData.get(POSTURE) == GRAZE ? 1 : 0, 0.105F);
        }
    }

    public float grazing(float partial) { return Mth.lerp(partial, oldGraze, graze); }
    public boolean alarmed() { return entityData.get(POSTURE) == ALERT; }
    public boolean fleeing() { return entityData.get(POSTURE) == FLEE; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (tickCount >= guardUntil) calf = null;
        if (tickCount < alarmUntil || (tickCount + getId()) % 20 != 0) return;
        for (Monster predator : level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(6, 3, 6))) {
            if (predator.isAlive() && hasLineOfSight(predator)) {
                warnHerd(predator.position());
                return;
            }
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (!level().isClientSide) {
            Vec3 danger = source.getSourcePosition();
            warnHerd(danger == null ? position() : danger);
        }
        return true;
    }

    private void warnHerd(Vec3 danger) {
        var herd = level().getEntitiesOfClass(MossAntlerDeer.class, getBoundingBox().inflate(13, 5, 13));
        MossAntlerDeer young = null, guardian = null;
        for (var deer : herd) {
            if (!deer.isAlive()) continue;
            deer.calf = null;
            deer.threat = danger;
            deer.alarmUntil = deer.tickCount + 82;
            if (deer.isBaby() && (young == null || deer.distanceToSqr(danger) < young.distanceToSqr(danger))) young = deer;
        }
        if (young == null) return;
        // 最近的一只成鹿短暂挡在幼鹿与威胁之间，随后和鹿群一起撤离。
        for (var deer : herd) {
            if (deer.isBaby() || !deer.isAlive() || deer.isLeashed() || deer.distanceToSqr(young) > 49) continue;
            if (guardian == null || deer.distanceToSqr(young) < guardian.distanceToSqr(young)) guardian = deer;
        }
        if (guardian != null) {
            guardian.calf = young;
            guardian.guardUntil = guardian.tickCount + 16;
        }
    }

    private final class EscapeGoal extends Goal {
        private int nextPath;

        EscapeGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            return threat != null && tickCount < alarmUntil && !isLeashed();
        }

        @Override
        public void start() {
            getNavigation().stop();
            nextPath = 0;
        }

        @Override
        public void tick() {
            if (threat == null) return;
            if (tickCount < guardUntil && calf != null && calf.isAlive() && calf.level() == level()) {
                entityData.set(POSTURE, ALERT);
                getLookControl().setLookAt(threat);
                if (tickCount >= nextPath) {
                    Vec3 p = calf.position().lerp(threat, Math.min(0.3, 1.5 / Math.max(1, calf.position().distanceTo(threat))));
                    getNavigation().moveTo(p.x, calf.getY(), p.z, 1.22);
                    nextPath = tickCount + 7;
                }
                return;
            }
            if (!fleeing()) {
                entityData.set(POSTURE, FLEE);
                nextPath = 0;
            }
            if (tickCount < nextPath) return;
            Vec3 away = DefaultRandomPos.getPosAway(MossAntlerDeer.this, 10, 4, threat);
            if (away != null) getNavigation().moveTo(away.x, away.y, away.z, isBaby() ? 1.52 : 1.42);
            nextPath = tickCount + 15;
        }

        @Override
        public void stop() {
            calf = null;
            getNavigation().stop();
            entityData.set(POSTURE, CALM);
        }
    }

    private final class RegroupGoal extends Goal {
        private MossAntlerDeer lead;
        private int checkAt, deadline;

        RegroupGoal() { setFlags(EnumSet.of(Flag.MOVE)); }

        @Override
        public boolean canUse() {
            if (tickCount < checkAt || isBaby() || isLeashed()) return false;
            checkAt = tickCount + 48 + random.nextInt(32);
            lead = null;
            for (var deer : level().getEntitiesOfClass(MossAntlerDeer.class, getBoundingBox().inflate(15, 5, 15))) {
                if (deer.isAlive() && !deer.isBaby() && deer.getId() < getId()
                        && (lead == null || deer.getId() < lead.getId())) lead = deer;
            }
            return lead != null && distanceToSqr(lead) > 49;
        }

        @Override
        public void start() {
            deadline = tickCount + 60;
            getNavigation().moveTo(lead, 1.04);
        }

        @Override
        public boolean canContinueToUse() {
            return lead != null && lead.isAlive() && lead.level() == level() && distanceToSqr(lead) > 16
                    && tickCount < deadline && !getNavigation().isDone();
        }

        @Override
        public void stop() {
            lead = null;
            getNavigation().stop();
        }
    }

    private final class BrowseGoal extends Goal {
        private int done, retry;

        BrowseGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        @Override
        public boolean canUse() {
            return tickCount >= retry && tickCount >= alarmUntil && random.nextInt(45) == 0 && onGround()
                    && pasture(level().getBlockState(blockPosition().below()));
        }

        @Override
        public void start() {
            getNavigation().stop();
            done = tickCount + 54;
            retry = done + 100 + random.nextInt(100);
            entityData.set(POSTURE, GRAZE);
        }

        @Override
        public boolean canContinueToUse() { return tickCount < done && onGround() && tickCount >= alarmUntil; }

        @Override
        public void tick() {
            if (done - tickCount == 20 && pasture(level().getBlockState(blockPosition().below()))) {
                int left = entityData.get(BROWSES_LEFT);
                if (!isBaby() && left > 0) entityData.set(BROWSES_LEFT, left - 1);
                heal(1);
                playSound(SoundEvents.GRASS_BREAK, 0.36F, 1.35F);
            }
        }

        @Override
        public boolean requiresUpdateEveryTick() { return true; }

        @Override
        public void stop() { entityData.set(POSTURE, CALM); }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RABBIT_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.RABBIT_DEATH; }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return isBaby() ? 1.51F * 0.5F : 1.51F;
    }
}
