package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.StarvineSilver;
import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class BoughMonkey extends PathfinderMob {
    public static final int ENCHANTED_GIFT_PERCENT = 5;
    private static final byte FREE = 0, PERCH = 1, HANG = 2, LEAP = 3, SWING = 4;
    private static final EntityDataAccessor<Byte> POSE_ID = SynchedEntityData.defineId(BoughMonkey.class, EntityDataSerializers.BYTE);
    private static final EntityDataAccessor<Boolean> SNACK = SynchedEntityData.defineId(BoughMonkey.class, EntityDataSerializers.BOOLEAN);
    private record Grip(BlockPos wood, boolean hanging) {}

    private Grip grip, landing;
    private Vec3 from, to;
    private BlockPos fruit;
    private double arc;
    private int duration, step, nextMove, nextMeal, nextSearch, eatUntil;
    private float hang, oldHang, leap, oldLeap, nibble, oldNibble;

    public BoughMonkey(EntityType<? extends BoughMonkey> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14)
                .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.STEP_HEIGHT, 1);
    }

    static boolean branch(BlockState state) {
        return state.is(LOG.get()) || state.is(LEAVES.get());
    }

    public static boolean canSpawn(EntityType<BoughMonkey> type, LevelAccessor level, EntitySpawnReason reason,
                                   BlockPos pos, RandomSource random) {
        if (pos.getY() < -24 || pos.getY() > 26 || !level.isAreaLoaded(pos, 2)
                || !level.getBiome(pos).is(FOREST) || !level.isEmptyBlock(pos)) return false;
        return branch(level.getBlockState(pos.above())) && level.isEmptyBlock(pos.below())
                || branch(level.getBlockState(pos.below())) && level.isEmptyBlock(pos.above());
    }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return distanceSquared > ForestFloorSpawner.KEEP_DISTANCE_SQUARED;
    }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return branch(level.getBlockState(pos.below())) ? 5 : 0;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.3));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.85));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(POSE_ID, FREE);
        data.define(SNACK, false);
    }

    public float hanging(float partial) { return Mth.lerp(partial, oldHang, hang); }
    public float leaping(float partial) { return Mth.lerp(partial, oldLeap, leap); }
    public float nibbling(float partial) { return Mth.lerp(partial, oldNibble, nibble); }

    @Override
    public void tick() {
        super.tick();
        if (!level().isClientSide()) return;
        byte pose = entityData.get(POSE_ID);
        oldHang = hang;
        oldLeap = leap;
        oldNibble = nibble;
        float target = pose == HANG || pose == SWING ? 1 : 0;
        hang = tickCount <= 2 ? target : Mth.approach(hang, target, 0.125F);
        if (tickCount <= 2) oldHang = hang;
        leap = Mth.approach(leap, pose == LEAP || pose == SWING ? 1 : 0, 0.2F);
        nibble = Mth.approach(nibble, entityData.get(SNACK) ? 1 : 0, 0.18F);
    }

    private Vec3 feet(Grip perch) {
        return Vec3.atBottomCenterOf(perch.wood()).add(0, perch.hanging() ? -getBbHeight() : 1, 0);
    }

    private boolean usable(Grip perch) {
        BlockPos wood = perch.wood();
        if (RanchGoal.outsideYard(this, wood)) return false;
        if (!level().isLoaded(wood) || !branch(level().getBlockState(wood))) return false;
        BlockPos space = perch.hanging() ? wood.below() : wood.above();
        return level().isEmptyBlock(space) && level().isEmptyBlock(perch.hanging() ? space.below() : space.above());
    }

    private void rest(Grip perch) {
        grip = perch;
        landing = null;
        getNavigation().stop();
        setDeltaMovement(Vec3.ZERO);
        entityData.set(POSE_ID, perch.hanging() ? HANG : PERCH);
        nextMove = tickCount + 34 + random.nextInt(52);
    }

    private void release() {
        grip = landing = null;
        fruit = null;
        nextMove = tickCount + 24;
        entityData.set(SNACK, false);
        entityData.set(POSE_ID, FREE);
    }

    private ItemEntity offering;
    private Grip returnBranch;
    private int offerSearch, giveUp, tradeDelay, warnDelay, returnTicks;
    private java.util.UUID guest;

    private boolean accepted(ItemEntity item) {
        if (!item.isAlive() || item.level() != level() || item.getTarget() != null || item.hasPickUpDelay()
                || !(item.getOwner() instanceof Player player) || player.isSpectator()) return false;
        ItemStack stack = item.getItem();
        return (stack.is(Items.APPLE) || stack.is(Items.SWEET_BERRIES) || stack.is(Items.GLOW_BERRIES))
                && ItemStack.isSameItemSameComponents(stack, stack.getItem().getDefaultInstance());
    }

    private void warnOfMimic() {
        if (tickCount < warnDelay) return;
        warnDelay = tickCount + 32;
        for (var mimic : level().getEntitiesOfClass(LanternMimic.class, getBoundingBox().inflate(6))) {
            if (!mimic.isAlive() || !mimic.disguised() || !hasLineOfSight(mimic)) continue;
            playSound(SoundEvents.FOX_SCREECH, 0.52F, 1.5F);
            warnDelay = tickCount + 240;
            break;
        }
    }

    boolean acceptsFeed() {
        return guest == null && offering == null && landing == null && tickCount >= tradeDelay
                && !entityData.get(SNACK) && getMainHandItem().isEmpty() && (grip != null || onGround())
                && level() instanceof ServerLevel server
                && server.getGameRules().get(GameRules.MOB_DROPS)
                && EventHooks.canEntityGrief(server, this);
    }

    void feedAtRanch(Mosskin keeper) {
        returnBranch = grip;
        fruit = null;
        beginBarter(keeper.getUUID(), new ItemStack(Items.APPLE));
    }

    private void beginBarter(java.util.UUID recipient, ItemStack snack) {
        guest = recipient;
        setItemSlot(EquipmentSlot.MAINHAND, snack);
        setGuaranteedDrop(EquipmentSlot.MAINHAND);
        tradeDelay = tickCount + 1200;
        eatUntil = tickCount + 42;
        entityData.set(SNACK, true);
        getNavigation().stop();
    }

    private boolean barter(ServerLevel server) {
        if (guest != null) {
            if (!getMainHandItem().isEmpty()) {
                getNavigation().stop();
                entityData.set(SNACK, true);
                if (tickCount < eatUntil) {
                    if ((eatUntil - tickCount) % 12 == 0) playSound(SoundEvents.FOX_EAT, 0.4F, 1.5F);
                    return true;
                }
                setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
                entityData.set(SNACK, false);
                heal(2);
                returnTicks = 50;
                if (grip == null && onGround() && !isLeashed() && !isPassenger() && !isOnFire() && !isInWater() && !isInLava()) {
                    if (returnBranch != null && usable(returnBranch) && distanceToSqr(feet(returnBranch)) <= 64
                            && clearArc(feet(returnBranch), false, returnBranch.hanging())) {
                        startLeap(returnBranch, false);
                    } else findLeap();
                }
                return true;
            }
            // 挂点损坏或无法回到树上时就近交付，避免吞掉玩家的回礼。
            if (--returnTicks > 0 && (grip == null || returnTicks > 38)) return true;
            Player player = server.getPlayerByUUID(guest);
            if (player != null && distanceToSqr(player) < 400) face(player.position());
            var keeper = server.getEntity(guest) instanceof Mosskin mosskin ? mosskin : null;
            ItemStack gift = server.getGameRules().get(GameRules.MOB_DROPS) ? gift() : ItemStack.EMPTY;
            if (keeper != null && !gift.isEmpty() && RanchGoal.receiveGift(keeper, this, gift)) {
                face(keeper.position());
                gift = ItemStack.EMPTY;
            }
            var result = gift.isEmpty() ? null : spawnAtLocation(server, gift, 0.3F);
            if (result != null) {
                if (keeper == null) result.setTarget(guest);
                var direction = Vec3.directionFromRotation(0, getYRot());
                result.setDeltaMovement(direction.x * 0.32, 0.13, direction.z * 0.32);
            }
            guest = null;
            returnBranch = null;
            nextMove = tickCount + 20;
            return true;
        }
        if (entityData.get(SNACK) || !getMainHandItem().isEmpty() || tickCount < tradeDelay) return false;
        if (offering == null) {
            if (tickCount < offerSearch || grip == null && !onGround()) return false;
            offerSearch = tickCount + 24 + random.nextInt(15);
            if (!server.getGameRules().get(GameRules.MOB_DROPS)
                    || !EventHooks.canEntityGrief(server, this)) return false;
            offering = server.getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(6, 7, 6),
                    item -> accepted(item) && hasLineOfSight(item) && item.getY() <= getY() + 1.2)
                    .stream().min(java.util.Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
            if (offering == null) return false;
            giveUp = tickCount + 90;
            returnBranch = grip;
            fruit = null;
        }
        if (tickCount >= giveUp || !accepted(offering) || distanceToSqr(offering) > 105) {
            offering = null;
            offerSearch = tickCount + 60;
            getNavigation().stop();
            return false;
        }
        face(offering.position());
        if (distanceToSqr(offering) <= 1.8 && hasLineOfSight(offering)) {
            if (server.getGameRules().get(GameRules.MOB_DROPS) && EventHooks.canEntityGrief(server, this)) {
                var stack = offering.getItem();
                beginBarter(offering.getOwner().getUUID(), stack.copyWithCount(1));
                onItemPickup(offering);
                take(offering, 1);
                if (stack.getCount() == 1) offering.discard();
                else offering.setItem(stack.copyWithCount(stack.getCount() - 1));
            }
            offering = null;
        } else if (grip != null) {
            boolean under = grip.hanging();
            release();
            Vec3 direction = Vec3.directionFromRotation(0, getYRot());
            setDeltaMovement(direction.x * 0.32, under ? -0.12 : 0.25, direction.z * 0.32);
        } else if (onGround() && (giveUp - tickCount) % 8 == 0) getNavigation().moveTo(offering, 1.18);
        return true;
    }

    private ItemStack gift() {
        int roll = random.nextInt(100);
        if (roll < ENCHANTED_GIFT_PERCENT) return new ItemStack(ENCHANTED_FRUIT.get());
        if (roll < 40) return new ItemStack(FRUIT.get(), 2 + random.nextInt(3));
        if (roll < 60) return new ItemStack(LEAVES.get(), 2 + random.nextInt(3));
        if (roll < 75) return new ItemStack(MOONBELL.get());
        if (roll < 90) return new ItemStack(GILLS.get());
        if (roll < 98) return new ItemStack(Items.AMETHYST_SHARD, 1 + random.nextInt(2));
        return new ItemStack(StarvineSilver.RAW.get());
    }

    @Override
    protected void customServerAiStep(ServerLevel server) {
        super.customServerAiStep(server);
        warnOfMimic();
        if (isInWater() || isInLava() || isLeashed() || isPassenger() || isOnFire()) {
            offering = null;
            if (grip != null || landing != null) release();
            if (guest != null) barter(server);
            return;
        }
        if (landing != null) {
            getNavigation().stop();
            if (!usable(landing)) release();
            return;
        }
        if (grip != null && (!usable(grip) || distanceToSqr(feet(grip)) > 0.7)) release();
        if (barter(server)) return;
        if (grip == null) {
            if (tickCount < nextMove) return;
            BlockPos pos = blockPosition();
            Grip upper = new Grip(pos.above(), true);
            Grip lower = new Grip(pos.below(), false);
            if (usable(upper)) rest(upper);
            else if (usable(lower) && onGround()) rest(lower);
            else if (onGround()) {
                nextMove = tickCount + 34;
                findLeap();
            }
            return;
        }
        getNavigation().stop();
        if (entityData.get(SNACK)) {
            if (tickCount >= eatUntil) finishMeal(server);
            else if ((eatUntil - tickCount) % 12 == 0) playSound(SoundEvents.FOX_EAT, 0.35F, 1.45F);
            return;
        }
        if (fruit == null && tickCount >= nextMeal && tickCount >= nextSearch && server.isAreaLoaded(blockPosition(), 6)) {
            nextSearch = tickCount + 115 + random.nextInt(80);
            if (EventHooks.canEntityGrief(server, this)) {
                fruit = BlockPos.findClosestMatch(blockPosition(), 5, 3, p -> server.getBlockState(p).is(FRUIT.get()))
                        .map(BlockPos::immutable).orElse(null);
            }
        }
        if (fruit != null) {
            if (!server.isLoaded(fruit) || !server.getBlockState(fruit).is(FRUIT.get())) fruit = null;
            else if (distanceToSqr(fruit.getCenter()) <= 4.5) {
                Vec3 eye = grip.hanging() ? position().add(0, 0.2, 0) : getEyePosition();
                if (server.clip(new ClipContext(eye, fruit.getCenter(), ClipContext.Block.COLLIDER,
                        ClipContext.Fluid.NONE, this)).getType() != HitResult.Type.MISS || !EventHooks.canEntityGrief(server, this)) {
                    fruit = null;
                    return;
                }
                face(fruit.getCenter());
                entityData.set(SNACK, true);
                eatUntil = tickCount + 42;
                nextMeal = tickCount + 1600 + random.nextInt(1200);
                fruit = null;
                return;
            }
        }
        if (tickCount >= nextMove) {
            nextMove = tickCount + 28 + random.nextInt(35);
            findLeap();
        }
    }

    private void finishMeal(ServerLevel server) {
        entityData.set(SNACK, false);
        nextMove = tickCount + 16;
        // 只取一颗熟果，保留组成果串的方块，不切断整串或破坏玩家装饰。
        if (random.nextInt(5) == 0 && server.getGameRules().get(GameRules.MOB_DROPS)
                && EventHooks.canEntityGrief(server, this)) {
            var dropped = spawnAtLocation(server, FRUIT.get().asItem());
            if (dropped != null) {
                Vec3 forward = Vec3.directionFromRotation(0, getYRot());
                dropped.setDeltaMovement(forward.x * 0.23, 0.04, forward.z * 0.23);
            }
        } else heal(2);
    }

    private void face(Vec3 target) {
        Vec3 delta = target.subtract(position());
        if (delta.horizontalDistanceSqr() < 0.001) return;
        float yaw = (float) Mth.atan2(-delta.x, delta.z) * Mth.RAD_TO_DEG;
        setYRot(yaw);
        setYHeadRot(yaw);
        setYBodyRot(yaw);
    }

    // 只抽查附近已加载的枝叶。枝上起跳走上弧，枝下换抓走下弧。
    private void findLeap() {
        if (!level().isAreaLoaded(blockPosition(), 6)) return;
        double best = Double.MAX_VALUE;
        Grip choice = null;
        boolean hanging = grip != null && grip.hanging();
        for (int i = 0; i < 22; i++) {
            int dx = random.nextInt(9) - 4, dz = random.nextInt(9) - 4;
            if (dx * dx + dz * dz > 23 || dx * dx + dz * dz < 2) continue;
            BlockPos column = blockPosition().offset(dx, 0, dz);
            for (int dy = -3; dy <= 4; dy++) {
                BlockPos wood = column.above(dy);
                if (!branch(level().getBlockState(wood))) continue;
                for (int side = 0; side < 2; side++) {
                    Grip candidate = new Grip(wood, side == 0);
                    if (!usable(candidate)) continue;
                    Vec3 target = feet(candidate);
                    if (Math.abs(target.y - getY()) > 3.1) continue;
                    double score = fruit == null ? random.nextDouble() * 6 : target.distanceToSqr(fruit.getCenter());
                    if (candidate.hanging() == hanging) score += 1;
                    if (fruit != null && score >= distanceToSqr(fruit.getCenter())) continue;
                    if (score >= best || !clearArc(target, hanging, candidate.hanging())) continue;
                    if (!level().getEntitiesOfClass(BoughMonkey.class, getBoundingBox().move(target.subtract(position())).inflate(0.2)).isEmpty()) continue;
                    best = score;
                    choice = candidate;
                }
            }
        }
        if (choice == null) {
            fruit = null;
            return;
        }
        startLeap(choice, hanging);
    }

    private void startLeap(Grip choice, boolean hanging) {
        from = position();
        to = feet(choice);
        arc = bend(hanging, choice.hanging());
        landing = choice;
        grip = null;
        step = 0;
        duration = 8 + (int) (from.distanceTo(to) * 2);
        face(to);
        getNavigation().stop();
        entityData.set(POSE_ID, hanging ? SWING : LEAP);
        playSound(SoundEvents.AZALEA_LEAVES_STEP, 0.45F, 1.1F);
    }

    private double bend(boolean under, boolean destinationUnder) {
        return under == destinationUnder ? (under ? -0.85 : 1.05) : 0;
    }

    private Vec3 along(Vec3 start, Vec3 end, double height, double t) {
        return start.lerp(end, t).add(0, 4 * height * t * (1 - t), 0);
    }

    private boolean clearArc(Vec3 target, boolean under, boolean destinationUnder) {
        double height = bend(under, destinationUnder);
        Vec3 start = position();
        AABB box = getBoundingBox().deflate(0.002);
        for (int i = 1; i <= 9; i++) {
            Vec3 p = along(start, target, height, i / 9.0);
            AABB sample = box.move(p.subtract(start));
            if (!level().noCollision(this, sample) || level().containsAnyLiquid(sample)) return false;
        }
        return true;
    }

    @Override
    public void travel(Vec3 input) {
        if (!isEffectiveAi() || grip == null && landing == null) {
            super.travel(input);
            return;
        }
        if (landing != null && ++step >= duration / 2) {
            // 换抓时在半空翻身，让双脚先接触枝条。
            entityData.set(POSE_ID, landing.hanging() ? SWING : LEAP);
        }
        Vec3 next = landing == null ? feet(grip) : along(from, to, arc, step / (double) duration);
        Vec3 delta = next.subtract(position());
        if (delta.lengthSqr() > 1) {
            release();
            return;
        }
        setDeltaMovement(delta);
        move(MoverType.SELF, delta);
        fallDistance = 0;
        calculateEntityAnimation(true);
        if (distanceToSqr(next) > 0.015) release();
        else if (landing != null && step >= duration) rest(landing);
        else if (landing == null) setDeltaMovement(Vec3.ZERO);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!super.hurtServer(level, source, amount)) return false;
        release();
        return true;
    }

    @Override
    protected void checkFallDamage(double distance, boolean grounded, BlockState state, BlockPos pos) {}

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("ForageDelay", Math.max(0, nextMeal - tickCount));
        output.putInt("BarterDelay", Math.max(0, tradeDelay - tickCount));
        if (guest != null) {
            output.store("BarterPlayer", UUIDUtil.CODEC, guest);
            output.putInt("BarterEating", Math.max(0, eatUntil - tickCount));
            output.putInt("BarterReturn", returnTicks);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        nextMeal = tickCount + input.getIntOr("ForageDelay", 0);
        tradeDelay = tickCount + Mth.clamp(input.getIntOr("BarterDelay", 0), 0, 1200);
        var savedGuest = input.read("BarterPlayer", UUIDUtil.CODEC);
        if (savedGuest.isPresent()) {
            guest = savedGuest.get();
            eatUntil = tickCount + Mth.clamp(input.getIntOr("BarterEating", 0), 0, 42);
            returnTicks = Mth.clamp(input.getIntOr("BarterReturn", 0), 0, 50);
        }
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.FOX_HURT; }

    @Override
    protected SoundEvent getDeathSound() { return SoundEvents.FOX_DEATH; }
}
