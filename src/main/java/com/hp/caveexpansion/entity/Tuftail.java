package com.hp.caveexpansion.entity;

import com.mojang.logging.LogUtils;
import com.hp.caveexpansion.LifeEssenceOre;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.EventHooks;
import org.slf4j.Logger;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class Tuftail extends TamableAnimal {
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
        return Animal.createAnimalAttributes().add(Attributes.MAX_HEALTH, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.24).add(Attributes.FOLLOW_RANGE, 18);
    }

    public static boolean canSpawn(EntityType<Tuftail> type, LevelAccessor level, EntitySpawnReason reason,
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
        goalSelector.addGoal(1, new AvoidOreGoal());
        goalSelector.addGoal(2, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(3, new ShelterGoal());
        goalSelector.addGoal(4, new RetrieveGoal());
        goalSelector.addGoal(5, new FollowOwnerGoal(this, 1.18, 5, 2) {
            @Override public boolean canUse() { return command == FOLLOW && super.canUse(); }
            @Override public boolean canContinueToUse() { return command == FOLLOW && super.canContinueToUse(); }
        });
        goalSelector.addGoal(6, new FruitGoal());
        goalSelector.addGoal(7, new SiftGoal());
        goalSelector.addGoal(8, new WaterAvoidingRandomStrollGoal(this, 0.85));
        goalSelector.addGoal(9, new LookAtPlayerGoal(this, Player.class, 5));
        goalSelector.addGoal(10, new RandomLookAroundGoal(this));
    }

    private static final byte FOLLOW = 0, STAY = 1, ROAM = 2;
    private byte command;
    private int trust, forageCooldown, warningUntil;
    private Mosskin guide;
    private int guideUntil;

    boolean readyToSift() {
        return !isTame() && !fleeing() && fullTicks == 0 && forageCooldown == 0
                && getMainHandItem().isEmpty() && tickCount >= guideUntil;
    }

    void guideToLitter(Mosskin keeper) {
        guide = keeper;
        guideUntil = tickCount + 420;
    }

    private boolean guided() {
        return guide != null && tickCount < guideUntil && RanchGoal.belongs(guide, this)
                && distanceToSqr(guide) < 144;
    }
    private Vec3 ore;

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, EntitySpawnReason reason,
                                        SpawnGroupData group) {
        return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMobGroupData(false) : group);
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) { return null; }

    @Override
    public boolean isFood(ItemStack stack) { return false; }

    @Override
    public float getWalkTargetValue(BlockPos pos, LevelReader level) { return 0; }

    @Override
    public boolean removeWhenFarAway(double distanceSquared) {
        return !isTame() && distanceSquared > ForestFloorSpawner.KEEP_DISTANCE_SQUARED;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (held.is(FRUIT.get().asItem()) && (!isTame() || isOwnedBy(player) && getHealth() < getMaxHealth())) {
            if (!level().isClientSide()) {
                held.consume(1, player);
                playSound(SoundEvents.FOX_EAT, 0.65F, 1.3F);
                heal(3);
                if (!isTame()) {
                    trust = Math.min(3, trust + 1);
                    if (trust == 3 && !EventHooks.onAnimalTame(this, player)) {
                        tame(player);
                        RanchGoal.release(this);
                        getNavigation().stop();
                        level().broadcastEntityEvent(this, (byte) 7);
                    } else level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.SUCCESS;
        }
        if (held.isEmpty() && isOwnedBy(player)) {
            if (!level().isClientSide()) {
                if (hasParcel()) deliver(player);
                else {
                    command = (byte) ((command + 1) % 3);
                    setOrderedToSit(command == STAY);
                    getNavigation().stop();
                    player.sendOverlayMessage(Component.translatable("message.caveexpansion.tuftail." +
                            (command == FOLLOW ? "follow" : command == STAY ? "stay" : "roam")));
                }
            }
            return InteractionResult.SUCCESS;
        }
        return super.mobInteract(player, hand);
    }

    public boolean hasParcel() {
        return (isTame() || RanchGoal.livestock(this)) && !getMainHandItem().isEmpty() && !carrying();
    }

    private void deliver(Player owner) {
        ItemStack stack = getMainHandItem();
        setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        owner.addItem(stack);
        if (!stack.isEmpty() && level() instanceof ServerLevel server) {
            var item = spawnAtLocation(server, stack);
            if (item != null) item.setTarget(owner.getUUID());
        }
        playSound(SoundEvents.FOX_SPIT, 0.5F, 1.35F);
    }

    // 借用矿石原本的吸收周期，避免宠物逐只搜索附近的方块。
    public void senseOre(Vec3 center) {
        if (!isTame() || !isAlive() || isNoAi()) return;
        if (ore == null || tickCount >= warningUntil) playSound(SoundEvents.FOX_AGGRO, 0.6F, 1.55F);
        if (ore == null || tickCount >= warningUntil || distanceToSqr(center) <= distanceToSqr(ore)) ore = center;
        warningUntil = tickCount + 50;
    }

    private boolean nearOre() { return ore != null && tickCount < warningUntil; }

    private final class AvoidOreGoal extends Goal {
        private int next;
        AvoidOreGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return nearOre() && !isLeashed(); }
        @Override public void start() {
            getNavigation().stop();
            setInSittingPose(false);
            entityData.set(MOOD, RUNNING);
            next = 0;
        }
        @Override public void tick() {
            getLookControl().setLookAt(ore);
            int warning = LifeEssenceOre.WARNING_RADIUS;
            if (tickCount < next || distanceToSqr(ore) >= warning * warning) return;
            // 预警范围扩大后仍分段逃离，避免一次寻路跨过太多未加载地形。
            Vec3 away = DefaultRandomPos.getPosAway(Tuftail.this, 13, 3, ore);
            if (away != null && away.distanceToSqr(ore) > distanceToSqr(ore)) {
                getNavigation().moveTo(away.x, away.y, away.z, 1.38);
            }
            next = tickCount + 15;
        }
        @Override public void stop() {
            getNavigation().stop();
            entityData.set(MOOD, IDLE);
        }
    }

    private final class RetrieveGoal extends Goal {
        private ItemEntity item;
        private int searchAt, deadline, repath;
        RetrieveGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        private boolean wanted(ItemEntity drop) {
            if (drop == null || !drop.isAlive() || drop.level() != level() || drop.hasPickUpDelay()
                    || drop.getTarget() != null || drop.getOwner() != getOwner()) return false;
            ItemStack stack = drop.getItem();
            return stack.isStackable() && !stack.is(FRUIT.get().asItem())
                    && ItemStack.isSameItemSameComponents(stack, stack.getItem().getDefaultInstance());
        }

        private boolean available() {
            return isTame() && command == FOLLOW && !isLeashed() && getOwner() instanceof Player owner
                    && owner.isAlive() && !owner.isSpectator() && distanceToSqr(owner) < 144;
        }

        @Override public boolean canUse() {
            if (!available() || tickCount < searchAt) return false;
            if (hasParcel()) return true;
            if (!getMainHandItem().isEmpty()) return false;
            searchAt = tickCount + 28;
            if (!(level() instanceof ServerLevel server) || !EventHooks.canEntityGrief(server, Tuftail.this)) return false;
            item = level().getEntitiesOfClass(ItemEntity.class, getBoundingBox().inflate(9, 3, 9), this::wanted)
                    .stream().min(Comparator.comparingDouble(Tuftail.this::distanceToSqr)).orElse(null);
            return item != null;
        }

        @Override public void start() {
            deadline = tickCount + 140;
            repath = 0;
        }

        @Override public boolean canContinueToUse() {
            return tickCount < deadline && available() && (hasParcel() || getMainHandItem().isEmpty() && wanted(item));
        }

        @Override public void tick() {
            if (!(getOwner() instanceof Player owner)) return;
            Entity target = hasParcel() ? owner : item;
            if (target == null) return;
            getLookControl().setLookAt(target, 35, 35);
            if (distanceToSqr(target) < 2 && hasLineOfSight(target)) {
                if (hasParcel()) deliver(owner);
                else if (wanted(item) && getMainHandItem().isEmpty()
                        && level() instanceof ServerLevel server && EventHooks.canEntityGrief(server, Tuftail.this)) {
                    ItemStack stack = item.getItem();
                    onItemPickup(item);
                    take(item, stack.getCount());
                    setItemSlot(EquipmentSlot.MAINHAND, stack.copy());
                    setGuaranteedDrop(EquipmentSlot.MAINHAND);
                    item.discard();
                    item = null;
                    repath = 0;
                }
            } else if (tickCount >= repath) {
                getNavigation().moveTo(target, 1.22);
                repath = tickCount + 10;
            }
        }

        @Override public void stop() {
            item = null;
            searchAt = tickCount + 25;
            getNavigation().stop();
        }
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
        if (!level().isClientSide()) return;
        previousCurl = curl;
        previousDig = dig;
        curl = Mth.clamp(curl + (entityData.get(MOOD) == HIDING ? 0.13F : -0.18F), 0, 1);
        dig = Mth.clamp(dig + (entityData.get(MOOD) == SIFTING ? 0.16F : -0.2F), 0, 1);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!super.hurtServer(level, source, amount)) return false;
        if (isAlive()) {
            lastThreat = source.getSourcePosition();
            if (lastThreat == null) lastThreat = position();
            alertTicks = 90;
        }
        return true;
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (fullTicks > 0) fullTicks--;
        if (forageCooldown > 0) forageCooldown--;
        if (guide != null && !guided()) guide = null;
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
        return super.requiresCustomPersistence() || isTame() || mealTicks > 0;
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putInt("MealTicks", mealTicks);
        output.putInt("FullTicks", fullTicks);
        output.putInt("TuftailTrust", trust);
        output.putInt("TuftailCommand", command);
        output.putInt("TuftailForage", forageCooldown);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        if (isTame()) RanchGoal.release(this);
        else RanchGoal.restoreYard(this);
        mealTicks = Mth.clamp(input.getIntOr("MealTicks", 0), 0, 130);
        fullTicks = Mth.clamp(input.getIntOr("FullTicks", 0), 0, 700);
        trust = Mth.clamp(input.getIntOr("TuftailTrust", 0), 0, 3);
        command = (byte) Mth.clamp(input.getIntOr("TuftailCommand", FOLLOW), FOLLOW, ROAM);
        setOrderedToSit(isTame() && command == STAY);
        forageCooldown = Mth.clamp(input.getIntOr("TuftailForage", 0), 0, 1200);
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
            if (!(level() instanceof ServerLevel server) || !EventHooks.canEntityGrief(server, Tuftail.this)) return false;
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
                if (level() instanceof ServerLevel server && EventHooks.canEntityGrief(server, Tuftail.this)) {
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
            return reducedTickDelay(guided() ? 24 : 90 + random.nextInt(110));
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
                    && random.nextInt(4) == 0 && level() instanceof ServerLevel server
                    && EventHooks.canEntityGrief(server, Tuftail.this)) {
                if (forageCooldown == 0 && (isTame() && getOwner() instanceof Player || guided()) && random.nextBoolean()) {
                    int roll = random.nextInt(10);
                    ItemStack find = new ItemStack(roll == 0 ? Items.AMETHYST_SHARD
                            : roll < 4 ? Items.GLOW_BERRIES : Items.BROWN_MUSHROOM);
                    setItemSlot(EquipmentSlot.MAINHAND, find);
                    setGuaranteedDrop(EquipmentSlot.MAINHAND);
                    forageCooldown = 1200;
                } else carry(FRUIT.get().asItem().getDefaultInstance());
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
