package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import java.util.EnumSet;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.ai.navigation.WaterBoundPathNavigation;
import net.minecraft.world.entity.animal.AbstractSchoolingFish;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.ALGAE;
import static com.hp.caveexpansion.Caveexpansion.FOREST;

public final class LanternLoach extends AbstractSchoolingFish {
    private static final EntityDataAccessor<Boolean> GRAZING =
            SynchedEntityData.defineId(LanternLoach.class, EntityDataSerializers.BOOLEAN);
    private float previousGraze, graze;
    private int feeding;

    void feedAtRanch() {
        feeding = 36;
        entityData.set(GRAZING, true);
        heal(1);
    }

    public LanternLoach(EntityType<? extends LanternLoach> type, Level level) {
        super(type, level);
    }

    // 在底层水源中出生，头顶还需一格水。洞湖远低于原版鱼类的海平面生成区间。
    public static boolean canSpawn(EntityType<LanternLoach> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        if (!stillWater(level, pos) || !stillWater(level, pos.above())) return false;
        var bed = level.getBlockState(pos.below());
        return (bed.is(Blocks.CLAY) || bed.is(ALGAE.get())) && level.getBiome(pos).is(FOREST);
    }

    private static boolean stillWater(LevelReader level, BlockPos pos) {
        var state = level.getBlockState(pos);
        return state.is(Blocks.WATER) && state.getFluidState().isSource();
    }

    @Override
    public int getMaxSchoolSize() {
        return 5;
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        return new WaterBoundPathNavigation(this, level) {
            @Override
            @Nullable
            public Path createPath(Entity target, int accuracy) {
                // 跟随时允许在领游鱼附近结束路径，给长尾和须尖留出摆动空间。
                return super.createPath(target, target instanceof LanternLoach ? Math.max(accuracy, 2) : accuracy);
            }
        };
    }

    @Override
    public ItemStack getBucketItemStack() {
        return new ItemStack(ForestMobs.LOACH_BUCKET.get());
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.COD_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.COD_DEATH;
    }

    @Override
    protected SoundEvent getFlopSound() {
        return SoundEvents.COD_FLOP;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(3, new GrazeGoal());
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(GRAZING, false);
    }

    @Override
    public void tick() {
        super.tick();
        if (feeding > 0 && --feeding == 0) entityData.set(GRAZING, false);
        if (level().isClientSide) {
            previousGraze = graze;
            graze = Mth.clamp(graze + (entityData.get(GRAZING) ? 0.16F : -0.2F), 0, 1);
        }
    }

    public float grazing(float partialTick) {
        return Mth.lerp(partialTick, previousGraze, graze);
    }

    private final class GrazeGoal extends Goal {
        private static final int FEED_TICKS = 36;
        private BlockPos algae;
        private Vec3 feedingSpot;
        private int nextSearch, deadline, bites;

        GrazeGoal() {
            setFlags(EnumSet.of(Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            // 跟随者沿用鱼群寻路，只让领游鱼和独游鱼在已加载范围内寻找藻石。
            if (tickCount < nextSearch || isFollower() || !isInWater()) return false;
            nextSearch = tickCount + 100 + random.nextInt(90);
            if (!level().isAreaLoaded(blockPosition(), 5)) return false;
            algae = BlockPos.findClosestMatch(blockPosition().below(), 5, 4,
                    pos -> level().getBlockState(pos).is(ALGAE.get()) && stillWater(level(), pos.above()))
                    .map(BlockPos::immutable).orElse(null);
            if (algae == null) return false;
            feedingSpot = Vec3.atBottomCenterOf(algae.above()).add(0, 0.18, 0);
            return true;
        }

        @Override
        public void start() {
            bites = 0;
            deadline = tickCount + 130;
            getNavigation().moveTo(feedingSpot.x, feedingSpot.y, feedingSpot.z, 0.92);
        }

        @Override
        public boolean canContinueToUse() {
            if (tickCount >= deadline || isFollower() || !isInWater()) return false;
            if (bites >= FEED_TICKS) return !getNavigation().isDone();
            return level().isLoaded(algae) && level().getBlockState(algae).is(ALGAE.get())
                    && stillWater(level(), algae.above())
                    && (!getNavigation().isDone() || distanceToSqr(feedingSpot) < 1);
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void tick() {
            if (bites >= FEED_TICKS || distanceToSqr(feedingSpot) >= 1) return;
            getNavigation().stop();
            entityData.set(GRAZING, true);
            if (++bites == FEED_TICKS) {
                heal(1);
                entityData.set(GRAZING, false);
                deadline = tickCount + 70;
                nextSearch = deadline + 70 + random.nextInt(70);
                leaveBed();
            }
        }

        private void leaveBed() {
            // 只在一轮啄食结束后取样，最多尝试八个水位点，选好后只寻路一次。
            for (int i = 0; i < 8; i++) {
                int dx = random.nextInt(9) - 4;
                int dz = random.nextInt(9) - 4;
                if (dx * dx + dz * dz < 9) continue;
                BlockPos spot = algae.offset(dx, 2 + random.nextInt(2), dz);
                if (!level().isLoaded(spot) || !stillWater(level(), spot) || !stillWater(level(), spot.above())) continue;
                getNavigation().moveTo(spot.getX() + 0.5, spot.getY(), spot.getZ() + 0.5, 1.05);
                return;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            entityData.set(GRAZING, false);
            algae = null;
            feedingSpot = null;
        }
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.17F;
    }
}
