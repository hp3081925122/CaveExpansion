package com.hp.caveexpansion.entity;

import com.mojang.logging.LogUtils;
import java.util.EnumSet;
import java.util.Iterator;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

import static com.hp.caveexpansion.Caveexpansion.FOREST;
import static com.hp.caveexpansion.Caveexpansion.LEAVES;

public final class AnglerSpider extends Monster {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final EntityDataAccessor<Optional<BlockPos>> ANCHOR =
            SynchedEntityData.defineId(AnglerSpider.class, EntityDataSerializers.OPTIONAL_BLOCK_POS);
    private static final EntityDataAccessor<Byte> POSE =
            SynchedEntityData.defineId(AnglerSpider.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Integer> CAST =
            SynchedEntityData.defineId(AnglerSpider.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> CAST_AT =
            SynchedEntityData.defineId(AnglerSpider.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Optional<EntityReference<LivingEntity>>> CAPTIVE =
            SynchedEntityData.defineId(AnglerSpider.class, EntityDataSerializers.OPTIONAL_LIVING_ENTITY_REFERENCE);
    private static final EntityDataAccessor<Float> PIN_Y =
            SynchedEntityData.defineId(AnglerSpider.class, EntityDataSerializers.FLOAT);
    private static final byte REEL = 0, FISH = 1, DROP = 2, FEED = 3;
    private static final int SILK_LENGTH = 56, SEARCH_HEIGHT = 56;
    private BlockPos home;
    private int nextSearch, outOfSight;
    private float line, lastLine, inversion, lastInversion, tension, lastTension;

    public AnglerSpider(EntityType<? extends AnglerSpider> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 18)
                .add(Attributes.MOVEMENT_SPEED, 0.27).add(Attributes.FOLLOW_RANGE, 36)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    private static BlockPos leafAbove(LevelReader level, BlockPos start, int height) {
        var cursor = start.mutable();
        for (int up = 1; up <= height; up++) {
            var state = level.getBlockState(cursor.move(Direction.UP));
            if (state.is(LEAVES.get())) return cursor.immutable();
            if (!state.isAir()) break;
        }
        return null;
    }

    public static boolean canSpawn(EntityType<AnglerSpider> type, LevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        return level.getDifficulty() != Difficulty.PEACEFUL && level.isEmptyBlock(pos)
                && level.isEmptyBlock(pos.below()) && level.isEmptyBlock(pos.below(2))
                && leafAbove(level, pos, 4) != null && level.getBiome(pos).is(FOREST)
                && level.isAreaLoaded(pos, 8)
                && level.getEntitiesOfClass(AnglerSpider.class, new AABB(pos).inflate(8, 12, 8)).isEmpty();
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 1;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ANCHOR, Optional.empty());
        data.define(POSE, REEL);
        data.define(CAST, 0);
        data.define(CAST_AT, 0L);
        data.define(CAPTIVE, Optional.empty());
        data.define(PIN_Y, 0F);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FishingGoal());
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.18, true));
        goalSelector.addGoal(4, new WaterAvoidingRandomStrollGoal(this, 0.8));
        targetSelector.addGoal(1, new HurtByTargetGoal(this) {
            @Override
            public boolean canUse() {
                return anchor() == null && getTarget() == null && super.canUse();
            }
        });
    }

    public BlockPos anchor() {
        return entityData.get(ANCHOR).orElse(null);
    }

    public float lineLength(float partial) {
        return Mth.lerp(partial, lastLine, line);
    }

    public float hanging(float partial) {
        return Mth.lerp(partial, lastInversion, inversion);
    }

    public float coiled(float partial) {
        return Mth.lerp(partial, lastTension, tension);
    }

    private UUID captiveId() {
        return entityData.get(CAPTIVE).map(EntityReference::getUUID).orElse(null);
    }

    public LivingEntity captive() {
        if (getFirstPassenger() instanceof Mob mob && mob.getUUID().equals(captiveId())) {
            return mob;
        }
        return null;
    }

    // 若猎物接管移动控制，原版每五刻检查控制权时就会中断收丝。
    @Override
    public LivingEntity getControllingPassenger() {
        return captive() == null ? super.getControllingPassenger() : null;
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity rider) {
        return rider.getUUID().equals(captiveId())
                ? rider.position() : super.getDismountLocationForPassenger(rider);
    }

    // 用原版乘客同步带回猎物，不改写它的重力、寻路或人工智能标记。收线前先固定在触丝高度。
    @Override
    public Vec3 getPassengerRidingPosition(Entity rider) {
        if (rider != captive()) return super.getPassengerRidingPosition(rider);
        double y = entityData.get(POSE) == DROP ? entityData.get(PIN_Y) : getY() - rider.getBbHeight() - 0.10;
        return new Vec3(getX(), y, getZ()).add(rider.getVehicleAttachmentPoint(this));
    }

    private void releasePrey() {
        LivingEntity caught = captive();
        if (caught != null) caught.stopRiding();
        entityData.set(CAPTIVE, Optional.empty());
    }

    @Override
    public boolean shouldRender(double cameraX, double cameraY, double cameraZ) {
        if (super.shouldRender(cameraX, cameraY, cameraZ)) return true;
        // 挂点可能在实体视距以外，按镜头到整条丝的最近距离判断，仍遵守玩家的实体距离设置。
        return anchor() != null && shouldRenderAtSqrDistance(
                getBoundingBoxForCulling().distanceToSqr(new Vec3(cameraX, cameraY, cameraZ)));
    }

    public AABB getBoundingBoxForCulling() {
        AABB box = getBoundingBox();
        BlockPos leaf = anchor();
        if (leaf == null) return box;
        LivingEntity caught = captive();
        double lower = caught != null ? caught.getY() - getY() - 0.4 : -Math.max(lastLine, line);
        return box.expandTowards(0, lower, 0).expandTowards(leaf.getX() + 0.5 - getX(),
                leaf.getY() - getY(), leaf.getZ() + 0.5 - getZ());
    }

    @Override
    public void travel(Vec3 input) {
        if (isEffectiveAi() && anchor() != null) {
            move(MoverType.SELF, getDeltaMovement());
            fallDistance = 0;
            calculateEntityAnimation(true);
        } else {
            super.travel(input);
        }
    }

    @Override
    public boolean isNoGravity() {
        return anchor() != null || super.isNoGravity();
    }

    private boolean validPrey(LivingEntity victim) {
        if (victim == null || !victim.isAlive() || victim.level() != level() || !canAttack(victim)
                || isAlliedTo(victim)) return false;
        if (victim instanceof Player player) return !player.isCreative() && !player.isSpectator();
        return victim instanceof Mob mob && !(mob instanceof AnglerSpider) && !(mob instanceof WaystationKeeper)
                && !(mob instanceof ForestBroodmother) && !(mob instanceof Broodling)
                && !mob.hasCustomName() && !mob.isLeashed() && !mob.isVehicle() && !RanchGoal.livestock(mob)
                && (!mob.isPassenger() || mob.getVehicle() == this)
                && !(mob instanceof OwnableEntity owned && owned.getOwnerReference() != null);
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        LivingEntity target = getTarget();
        if (anchor() != null || target == null) {
            outOfSight = 0;
            return;
        }
        if (hasLineOfSight(target)) outOfSight = 0;
        else outOfSight++;
        if (!validPrey(target) || distanceToSqr(target) > 40 * 40 || outOfSight >= 100) {
            setTarget(null);
            getNavigation().stop();
            nextSearch = tickCount;
        }
    }

    @Override
    public void tick() {
        super.tick();
        lastLine = line;
        byte pose = entityData.get(POSE);
        long elapsed = Math.max(0, level().getGameTime() - entityData.get(CAST_AT) + 1);
        line = anchor() == null || pose != FISH ? 0 : Math.min(entityData.get(CAST), elapsed * 0.38F);
        if (level().isClientSide()) {
            lastInversion = inversion;
            lastTension = tension;
            boolean up = anchor() != null && pose != DROP;
            inversion = Mth.clamp(inversion + (up ? 0.13F : -0.25F), 0, 1);
            boolean folded = pose == DROP || captive() != null;
            tension = Mth.clamp(tension + (folded ? 0.19F : -0.15F), 0, 1);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        if (home != null) output.putLong("CanopyHome", home.asLong());
        if (anchor() != null) {
            output.putLong("CanopyAnchor", anchor().asLong());
            if (!super.isNoGravity()) output.discard("NoGravity");
        }
        if (captive() != null) {
            output.store("SilkPrey", UUIDUtil.CODEC, captive().getUUID());
            if (entityData.get(POSE) == DROP) output.putFloat("SilkHeight", entityData.get(PIN_Y));
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getLong("CanopyHome").ifPresent(pos -> home = BlockPos.of(pos));
        var savedAnchor = input.getLong("CanopyAnchor");
        if (savedAnchor.isEmpty()) return;
        home = BlockPos.of(savedAnchor.get());
        entityData.set(ANCHOR, Optional.of(home));
        input.read("SilkPrey", UUIDUtil.CODEC).ifPresent(id -> {
            entityData.set(CAPTIVE, Optional.of(EntityReference.of(id)));
            float height = input.getFloatOr("SilkHeight", Float.NaN);
            if (!Float.isNaN(height)) {
                entityData.set(PIN_Y, height);
                entityData.set(POSE, DROP);
            }
        });
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.SPIDER_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.SPIDER_DEATH;
    }

    private final class FishingGoal extends Goal {
        private BlockPos leaf, origin;
        private Iterator<BlockPos.MutableBlockPos> search;
        private int readyAt, limit, nextBite, stalled;
        private double previousDistance;

        FishingGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
        }

        // 先检查原挂点和正上方，再分批向外找。每轮最多查四列，跳过未加载区块。
        private BlockPos findLeaf() {
            if (home != null && reachable(home)) return home;
            home = null;
            if (search == null || distanceToSqr(origin.getCenter()) > 9) {
                origin = blockPosition();
                search = BlockPos.spiralAround(origin, 8, Direction.EAST, Direction.SOUTH).iterator();
            }
            for (int i = 0; i < 4 && search.hasNext(); i++) {
                BlockPos pos = search.next();
                if (!level().isLoaded(pos)) continue;
                BlockPos candidate = leafAbove(level(), pos, SEARCH_HEIGHT);
                if (candidate != null && reachable(candidate)) return candidate;
            }
            if (!search.hasNext()) {
                search = null;
                nextSearch = tickCount + 50;
            }
            return null;
        }

        private boolean reachable(BlockPos pos) {
            if (pos.getY() <= getY() || distanceToSqr(pos.getCenter()) > 60 * 60
                    || !level().isLoaded(pos) || !level().getBlockState(pos).is(LEAVES.get())
                    || !level().isEmptyBlock(pos.below()) || !level().isEmptyBlock(pos.below(2))) return false;
            Vec3 from = position().add(0, 0.36, 0);
            Vec3 to = Vec3.atBottomCenterOf(pos).add(0, -0.40, 0);
            return level().clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                    AnglerSpider.this)).getType() == HitResult.Type.MISS;
        }

        @Override
        public boolean canUse() {
            if (isPassenger() || getTarget() != null || tickCount < nextSearch) return false;
            nextSearch = tickCount + 5;
            leaf = anchor();
            if (leaf == null) leaf = findLeaf();
            return leaf != null;
        }

        @Override
        public void start() {
            getNavigation().stop();
            search = null;
            home = leaf;
            entityData.set(ANCHOR, Optional.of(leaf));
            if (captive() != null && entityData.get(POSE) == DROP) {
                limit = tickCount + 44;
            } else {
                reel(10);
            }
        }

        @Override
        public boolean canContinueToUse() {
            return leaf != null && !isPassenger() && level().isLoaded(leaf)
                    && level().getBlockState(leaf).is(LEAVES.get()) && distanceToSqr(leaf.getCenter()) < 62 * 62;
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        private void reel(int pause) {
            entityData.set(CAST, 0);
            entityData.set(POSE, REEL);
            readyAt = tickCount + pause;
            limit = tickCount + 160;
            previousDistance = Double.MAX_VALUE;
            stalled = 0;
        }

        private void climb(Vec3 toLeaf) {
            double remaining = toLeaf.length();
            if (remaining < 0.055) {
                setDeltaMovement(Vec3.ZERO);
                entityData.set(POSE, captive() == null ? FISH : FEED);
                nextBite = tickCount + 7;
                return;
            }
            if (remaining < previousDistance - 0.01) stalled = 0;
            else stalled++;
            if (stalled > 10 || tickCount > limit) {
                home = null;
                stop();
                return;
            }
            previousDistance = remaining;
            double speed = captive() == null ? 0.59 : 0.48;
            setDeltaMovement(remaining < speed ? toLeaf : toLeaf.scale(speed / remaining));
        }

        private int clearance() {
            var cursor = leaf.below().mutable();
            int free = 0;
            while (free < SILK_LENGTH && level().isEmptyBlock(cursor.move(Direction.DOWN))) free++;
            return free;
        }

        private void watch() {
            if (tickCount < readyAt) return;
            int previous = entityData.get(CAST);
            if (previous == 0 || (tickCount + getId()) % 12 == 0) {
                int room = clearance();
                if (room > 0 && previous == 0) {
                    entityData.set(CAST_AT, level().getGameTime());
                    LOGGER.debug("Angler spider {} casting from {}: length={}, limit={}", getId(), leaf, room, SILK_LENGTH);
                }
                entityData.set(CAST, room);
                if (room == 0) readyAt = tickCount + 25;
            }
            double length = Math.min(line, entityData.get(CAST));
            if (length < 0.25 || (tickCount + getId()) % 2 != 0) return;
            double x = getX(), z = getZ();
            // 每只蜘蛛只检测自己放出的这一段线，不能隔墙触发。
            AABB thread = new AABB(x - 0.16, getY() - length, z - 0.16, x + 0.16, getY() + 0.25, z + 0.16);
            for (LivingEntity candidate : level().getEntitiesOfClass(LivingEntity.class, thread, AnglerSpider.this::validPrey)) {
                if (candidate == AnglerSpider.this || !hasLineOfSight(candidate)) continue;
                if (!wrap(candidate)) {
                    setTarget(candidate);
                    if (getTarget() != candidate) continue;
                }
                entityData.set(CAST, 0);
                entityData.set(POSE, DROP);
                limit = tickCount + 44;
                candidate.playSound(SoundEvents.TRIPWIRE_CLICK_ON, 0.85F, 0.78F);
                playSound(SoundEvents.FISHING_BOBBER_THROW, 0.6F, 0.75F);
                break;
            }
        }

        private boolean wrap(LivingEntity prey) {
            if (!(prey instanceof Mob) || prey.getBbWidth() > 1 || prey.getBbHeight() > 1
                    || prey.isPassenger() || isVehicle()) return false;
            AABB centered = prey.getBoundingBox().move(getX() - prey.getX(), 0, getZ() - prey.getZ());
            if (!level().noCollision(prey, centered) || !prey.startRiding(AnglerSpider.this)) return false;
            entityData.set(CAPTIVE, Optional.of(EntityReference.of(prey)));
            entityData.set(PIN_Y, (float)prey.getY());
            LOGGER.debug("Angler spider {} wrapped prey {} at {}", getId(), prey.getId(), prey.blockPosition());
            prey.playSound(SoundEvents.WOOL_PLACE, 1, 0.72F);
            return true;
        }

        private void dive() {
            LivingEntity caught = captive();
            LivingEntity prey = caught == null ? getTarget() : caught;
            if (!validPrey(prey)) {
                releasePrey();
                setTarget(null);
                reel(24);
                return;
            }
            getLookControl().setLookAt(prey, 55, 50);
            if (caught != null) {
                double gap = getY() - entityData.get(PIN_Y) - caught.getBbHeight() - 0.10;
                if (gap <= 0.07 || tickCount >= limit || onGround()) {
                    if (gap > 0.22) releasePrey();
                    setDeltaMovement(Vec3.ZERO);
                    playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.75F, 0.8F);
                    reel(18);
                } else setDeltaMovement(0, -Math.min(1.55, gap), 0);
                return;
            }
            double drop = getY() - prey.getY(0.25);
            boolean contact = isWithinMeleeAttackRange(prey) && hasLineOfSight(prey);
            if (contact || drop < 0.12 || tickCount >= limit || onGround() || isInWater()) {
                if (contact && level() instanceof ServerLevel server) {
                    swing(InteractionHand.MAIN_HAND);
                    doHurtTarget(server, prey);
                }
                // 脱离挂点但保留触丝目标，交由近战和寻路持续追击。
                stop();
                return;
            }
            setDeltaMovement(Mth.clamp(prey.getX() - getX(), -0.48, 0.48), -Math.min(1.55, drop),
                    Mth.clamp(prey.getZ() - getZ(), -0.48, 0.48));
        }

        @Override
        public void tick() {
            if (leaf == null) return;
            Vec3 toLeaf = Vec3.atBottomCenterOf(leaf).add(0, -0.77, 0).subtract(position());
            LivingEntity caught = captive();
            if (entityData.get(CAPTIVE).isPresent() && !validPrey(caught)) {
                LOGGER.debug("Angler spider {} ended capture at {} in state {}", getId(), blockPosition(), entityData.get(POSE));
                releasePrey();
                reel(35);
            }
            switch (entityData.get(POSE)) {
                case REEL -> climb(toLeaf);
                case DROP -> dive();
                case FEED -> {
                    setDeltaMovement(Vec3.ZERO);
                    if (caught == null || toLeaf.lengthSqr() > 0.05) reel(35);
                    else if (tickCount >= nextBite && level() instanceof ServerLevel server) {
                        swing(InteractionHand.MAIN_HAND);
                        doHurtTarget(server, caught);
                        nextBite = tickCount + 20;
                    }
                }
                case FISH -> {
                    setDeltaMovement(Vec3.ZERO);
                    if (toLeaf.lengthSqr() > 0.05) reel(8);
                    else watch();
                }
            }
        }

        @Override
        public void stop() {
            if (leaf == null) return;
            leaf = null;
            releasePrey();
            entityData.set(ANCHOR, Optional.empty());
            entityData.set(CAST, 0);
            entityData.set(POSE, REEL);
            setDeltaMovement(Vec3.ZERO);
            nextSearch = tickCount + 6;
        }
    }
}
