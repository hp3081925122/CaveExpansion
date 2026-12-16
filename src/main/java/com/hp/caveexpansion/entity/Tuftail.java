package com.hp.caveexpansion.entity;

import com.mojang.logging.LogUtils;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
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
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.slf4j.Logger;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class Tuftail extends PathfinderMob {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final EntityDataAccessor<Byte> MOOD = SynchedEntityData.defineId(Tuftail.class, EntityDataSerializers.BYTE);
    private static final byte IDLE = 0, SIFTING = 1, CHEWING = 2, RUNNING = 3, HIDING = 4;
    private int mealTicks, fullTicks, alertTicks;
    private Vec3 lastThreat;
    private float curl, previousCurl, dig, previousDig;

    public Tuftail(EntityType<? extends Tuftail> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 18);
    }

    public static boolean canSpawn(EntityType<Tuftail> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        BlockState floor = level.getBlockState(pos.below());
        return level.getBiome(pos).is(FOREST) && (floor.is(HUMUS.get())
                || floor.is(Blocks.MOSS_BLOCK) || floor.is(DECAYED.get()));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(MOOD, IDLE);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new ShelterGoal());
        goalSelector.addGoal(2, new FruitGoal());
        goalSelector.addGoal(3, new SiftGoal());
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.85));
        goalSelector.addGoal(5, new LookAtPlayerGoal(this, Player.class, 5));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    public boolean carrying() {
        return getMainHandItem().is(FRUIT.get().asItem());
    }

    public boolean chewing() {
        return entityData.get(MOOD) == CHEWING;
    }

    public boolean fleeing() {
        return entityData.get(MOOD) == RUNNING;
    }

    public float curled(float partial) {
        return Mth.lerp(partial, previousCurl, curl);
    }

    public float sifting(float partial) {
        return Mth.lerp(partial, previousDig, dig);
    }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide) return;
        previousCurl = curl;
        previousDig = dig;
        curl = Mth.clamp(curl + (entityData.get(MOOD) == HIDING ? 0.13F : -0.18F), 0, 1);
        dig = Mth.clamp(dig + (entityData.get(MOOD) == SIFTING ? 0.16F : -0.2F), 0, 1);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (!level().isClientSide && isAlive()) {
            lastThreat = source.getSourcePosition();
            if (lastThreat == null) lastThreat = position();
            alertTicks = 90;
        }
        return true;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (fullTicks > 0) fullTicks--;
        if (alertTicks > 0) alertTicks--;
        if (!carrying() || mealTicks <= 0) {
            mealTicks = 0;
            if (chewing()) entityData.set(MOOD, IDLE);
            return;
        }
        if (fleeing() || entityData.get(MOOD) == HIDING) return;
        // 叼果时由绒尾兽通知附近的灯蛾，避免每只灯蛾持续搜索洞底。
        if (mealTicks % 20 == 0) {
            var moths = level().getEntitiesOfClass(StarMoth.class, getBoundingBox().inflate(6))
                    .stream().sorted(Comparator.comparingInt(StarMoth::getId)).toList();
            for (int i = 0; i < moths.size(); i++) {
                moths.get(i).noticeFruit(this, Mth.TWO_PI * i / moths.size());
            }
        }
        if (--mealTicks <= 30) {
            entityData.set(MOOD, CHEWING);
            if (mealTicks % 10 == 0) playSound(SoundEvents.FOX_EAT, 0.43F, 1.4F);
            if (mealTicks == 0) {
                getMainHandItem().shrink(1);
                if (getMainHandItem().isEmpty()) setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                heal(3);
                fullTicks = 450 + random.nextInt(250);
                entityData.set(MOOD, IDLE);
            }
        }
    }

    private void carry(ItemStack fruit) {
        setItemSlot(EquipmentSlot.MAINHAND, fruit);
        setGuaranteedDrop(EquipmentSlot.MAINHAND);
        mealTicks = 90 + random.nextInt(40);
        playSound(SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, 0.45F, 1.22F);
    }

    @Override
    public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || mealTicks > 0;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MealTicks", mealTicks);
        tag.putInt("FullTicks", fullTicks);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        mealTicks = Mth.clamp(tag.getInt("MealTicks"), 0, 130);
        fullTicks = Mth.clamp(tag.getInt("FullTicks"), 0, 700);
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.RABBIT_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.RABBIT_DEATH;
    }

    // 每次只叼走一颗。保留掉落物的原始实体，以免重置其年龄、归属或拾取延迟。
    private final class FruitGoal extends Goal {
        private int checkAt, timeout;
        private ItemEntity target;

        private FruitGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        private boolean edible(ItemEntity item) {
            return item != null && item.isAlive() && item.level() == level() && item.getTarget() == null
                    && !item.hasPickUpDelay() && item.getItem().is(FRUIT.get().asItem())
                    && ItemStack.isSameItemSameComponents(item.getItem(), FRUIT.get().asItem().getDefaultInstance());
        }

        @Override
        public boolean canUse() {
            if (tickCount < checkAt || fullTicks > 0 || !getMainHandItem().isEmpty()) return false;
            checkAt = tickCount + 16 + random.nextInt(9);
            if (!EventHooks.canEntityGrief(level(), Tuftail.this)) return false;
            target = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(9, 3, 9), this::edible)
                    .stream().min(Comparator.comparingDouble(Tuftail.this::distanceToSqr)).orElse(null);
            return target != null;
        }

        @Override
        public boolean canContinueToUse() {
            return tickCount < timeout && edible(target) && getMainHandItem().isEmpty()
                    && distanceToSqr(target) < 169;
        }

        @Override
        public void start() {
            timeout = tickCount + 90;
            if (edible(target)) getNavigation().moveTo(target, 1.16);
        }

        @Override
        public void tick() {
            ItemEntity item = target;
            if (!edible(item) || !getMainHandItem().isEmpty()) return;
            getLookControl().setLookAt(item, 38, 30);
            if (distanceToSqr(item) < 1.4 && hasLineOfSight(item)) {
                if (EventHooks.canEntityGrief(level(), Tuftail.this)) {
                    ItemStack stack = item.getItem();
                    onItemPickup(item);
                    carry(stack.copyWithCount(1));
                    take(item, 1);
                    if (stack.getCount() == 1) item.discard();
                    else item.setItem(stack.copyWithCount(stack.getCount() - 1));
                }
                target = null;
            } else if ((timeout - tickCount) % 10 < 2) {
                getNavigation().moveTo(item, 1.16);
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            target = null;
            checkAt = tickCount + 36;
        }
    }

    private final class SiftGoal extends MoveToBlockGoal {
        private int strokes;

        private SiftGoal() {
            super(Tuftail.this, 0.93, 8, 3);
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            return getMainHandItem().isEmpty() && level().isAreaLoaded(blockPosition(), 8) && super.canUse();
        }

        @Override
        protected int nextStartTick(PathfinderMob mob) {
            return reducedTickDelay(90 + random.nextInt(110));
        }

        @Override
        protected boolean isValidTarget(LevelReader world, BlockPos pos) {
            return world.getBlockState(pos.above()).is(LITTER.get());
        }

        @Override
        public boolean canContinueToUse() {
            return strokes < 46 && tryTicks < 100 && getMainHandItem().isEmpty() && super.canContinueToUse();
        }

        @Override
        public void tick() {
            if (!isValidTarget(level(), blockPos) || strokes >= 46) return;
            super.tick();
            if (!isReachedTarget()) {
                if (strokes > 0) entityData.set(MOOD, IDLE);
                return;
            }
            getNavigation().stop();
            getLookControl().setLookAt(blockPos.above().getCenter());
            entityData.set(MOOD, SIFTING);
            if (++strokes % 10 == 0 && level() instanceof ServerLevel server) {
                Vec3 dirt = Vec3.atBottomCenterOf(blockPos.above());
                server.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, LITTER.get().defaultBlockState()),
                        dirt.x, dirt.y + 0.1, dirt.z, 3, 0.17, 0.04, 0.17, 0.035);
                playSound(SoundEvents.AZALEA_LEAVES_HIT, 0.5F, 1.27F);
            }
            if (strokes == 46 && fullTicks == 0 && getMainHandItem().isEmpty()
                    && random.nextInt(4) == 0 && EventHooks.canEntityGrief(level(), Tuftail.this)) {
                carry(FRUIT.get().asItem().getDefaultInstance());
            }
        }

        @Override
        public void stop() {
            strokes = 0;
            getNavigation().stop();
            entityData.set(MOOD, IDLE);
        }
    }

    private final class ShelterGoal extends Goal {
        private int lookAtTick, stopAt, reviewAt;
        private double previousDistance;
        private BlockPos refuge;
        private Vec3 danger;

        private ShelterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        @Override
        public boolean canUse() {
            // 击退会让原来能踏上的木阶落到身侧，等实际落地再选路。
            if (!onGround() || alertTicks > 84) return false;
            if (alertTicks > 0 && lastThreat != null) {
                danger = lastThreat;
                return true;
            }
            if (tickCount < lookAtTick) return false;
            lookAtTick = tickCount + 17;
            for (Monster enemy : level().getEntitiesOfClass(Monster.class, getBoundingBox().inflate(5.5, 3, 5.5))) {
                if (enemy.isAlive() && hasLineOfSight(enemy)) {
                    danger = enemy.position();
                    return true;
                }
            }
            return false;
        }

        @Override
        public void start() {
            alertTicks = 0;
            stopAt = tickCount + 160;
            entityData.set(MOOD, RUNNING);
            getNavigation().stop();
            Path path = findRefuge();
            if (path != null && path.canReach()) {
                refuge = path.getTarget();
                previousDistance = distanceToSqr(Vec3.atBottomCenterOf(refuge));
                reviewAt = tickCount + 23;
                getNavigation().moveTo(path, 1.52);
            } else {
                Vec3 away = DefaultRandomPos.getPosAway(Tuftail.this, 9, 4, danger);
                if (away != null) getNavigation().moveTo(away.x, away.y, away.z, 1.45);
            }
        }

        // 横倒的腐朽树干有木质地板和拱顶。只在受惊时为一小批净空位置做一次多目标寻路。
        private Path findRefuge() {
            if (!level().isAreaLoaded(blockPosition(), 11)) return null;
            Set<BlockPos> spots = new HashSet<>();
            Set<BlockPos> edges = new HashSet<>();
            for (BlockPos floor : BlockPos.withinManhattan(blockPosition().below(), 10, 4, 10)) {
                if (!wooden(floor)) continue;
                BlockPos pos = floor.above();
                if (!level().isEmptyBlock(pos)) continue;
                BlockState roof = level().getBlockState(pos.above(4));
                if (!roof.is(DECAYED.get()) && !roof.is(LOG.get())) roof = level().getBlockState(pos.above(3));
                if (roof.is(DECAYED.get()) || roof.is(LOG.get()) || roof.is(GILLS.get())) {
                    if (wooden(floor.north()) && wooden(floor.south()) && wooden(floor.east()) && wooden(floor.west())
                            && level().isEmptyBlock(pos.north()) && level().isEmptyBlock(pos.south())
                            && level().isEmptyBlock(pos.east()) && level().isEmptyBlock(pos.west())) {
                        spots.add(pos.immutable());
                    } else if (edges.size() < 8) {
                        edges.add(pos.immutable());
                    }
                    if (spots.size() == 12) break;
                }
            }
            if (spots.isEmpty()) spots = edges;
            return spots.isEmpty() ? null : getNavigation().createPath(spots, 0);
        }

        private boolean wooden(BlockPos pos) {
            BlockState state = level().getBlockState(pos);
            return state.is(DECAYED.get()) || state.is(LOG.get());
        }

        @Override
        public boolean canContinueToUse() {
            return alertTicks == 0 && tickCount < stopAt && (refuge != null || !getNavigation().isDone());
        }

        @Override
        public void tick() {
            if (refuge == null) return;
            if (!fleeing()) {
                if (danger != null) getLookControl().setLookAt(danger);
                return;
            }
            double distance = distanceToSqr(Vec3.atBottomCenterOf(refuge));
            if (onGround() && distance < 0.92) {
                getNavigation().stop();
                entityData.set(MOOD, HIDING);
                stopAt = tickCount + 95;
            } else if (onGround() && tickCount >= reviewAt) {
                if (distance >= previousDistance - 0.1 || getNavigation().isDone()) {
                    LOGGER.debug("Tuftail {} recalculating shelter path from {} to {}", getId(), blockPosition(), refuge);
                    getNavigation().stop();
                    // 与首次寻路保持相同的到达精度，避免重算时在目标一格之外提前停止。
                    if (!getNavigation().moveTo(refuge.getX() + 0.5, refuge.getY(), refuge.getZ() + 0.5, 0, 1.32)) {
                        refuge = null;
                    }
                }
                previousDistance = distance;
                reviewAt = tickCount + 23;
            }
        }

        @Override
        public void stop() {
            getNavigation().stop();
            refuge = null;
            lookAtTick = tickCount + 42;
            entityData.set(MOOD, IDLE);
        }
    }
}
