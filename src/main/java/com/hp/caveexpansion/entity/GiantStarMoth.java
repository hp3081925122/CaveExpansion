package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.MothFeed;
import com.hp.caveexpansion.mixin.MothRiderAccess;
import com.mojang.logging.LogUtils;
import java.util.EnumMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.event.ForgeEventFactory;
import org.slf4j.Logger;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class GiantStarMoth extends TamableAnimal {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final EntityDataAccessor<Integer> STAMINA =
            SynchedEntityData.defineId(GiantStarMoth.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> FLIGHT_SECONDS =
            SynchedEntityData.defineId(GiantStarMoth.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> RECOVERY =
            SynchedEntityData.defineId(GiantStarMoth.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> AMBER =
            SynchedEntityData.defineId(GiantStarMoth.class, EntityDataSerializers.BOOLEAN);
    // 每秒结算四次。体力以 1/40 秒为单位，恢复速度以每秒恢复 1/20 秒为单位。
    private static final int UNITS_PER_SECOND = 40;
    private static final double BASE_MOVEMENT_SPEED = 0.16;

    public static final byte ANIM_NONE = 0;
    // 自定义动画事件编号避开原版 EntityEvent（如 63 会被客户端直接强转为 Sniffer 导致协议断连）。
    public static final byte ANIM_NIBBLE = 101;
    public static final byte ANIM_SILVER = 102;
    public static final byte ANIM_ENCHANTED_FRUIT = 103;
    public static final byte ANIM_ESSENCE = 104;
    public static final byte ANIM_AMBER = 105;
    public static final byte ANIM_HEART = 106;
    public static final byte ANIM_REJECT = 107;

    private final EnumMap<MothFeed, Integer> feeds = new EnumMap<>(MothFeed.class);
    private final MothPotions potions = new MothPotions();
    private int trust, patrolTicks, hintTicks;
    private int nextRejectTick;
    private int recoveryRemainder;
    private boolean descentHeld;
    private Vec3 patrol = Vec3.ZERO;
    private Player lure;
    private boolean climbing;
    private float flight, oldFlight, glide, oldGlide, climb, oldClimb;
    private float bank, oldBank, speed, oldSpeed, flapPhase, oldFlapPhase;
    private byte feedAnim;
    private int feedAnimTick, feedAnimDuration;

    public GiantStarMoth(EntityType<? extends GiantStarMoth> type, Level level) {
        super(type, level);
        if (!level().isClientSide) {
            entityData.set(FLIGHT_SECONDS, 40 + random.nextInt(21));
            entityData.set(RECOVERY, 30 + random.nextInt(21));
            entityData.set(STAMINA, capacity());
            getAttribute(Attributes.FLYING_SPEED).setBaseValue((140 + random.nextInt(41)) / 200.0);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 30)
                .add(Attributes.MOVEMENT_SPEED, BASE_MOVEMENT_SPEED).add(Attributes.FLYING_SPEED, 0.8);
    }

    public static boolean canSpawn(EntityType<GiantStarMoth> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        return level.getBiome(pos).is(FOREST) && level.getBlockState(pos.below()).is(LEAVES.get())
                && level.isEmptyBlock(pos) && level.isEmptyBlock(pos.above());
    }

    @Override
    public SpawnGroupData finalizeSpawn(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType reason,
                                        SpawnGroupData group, CompoundTag tag) {
        return super.finalizeSpawn(level, difficulty, reason, group == null ? new AgeableMobGroupData(false) : group, tag);
    }

    @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) { return null; }
    @Override public boolean isFood(ItemStack stack) { return false; }
    @Override public int getMaxSpawnClusterSize() { return 1; }
    @Override public float getWalkTargetValue(BlockPos pos, LevelReader level) { return 0; }
    @Override public boolean removeWhenFarAway(double distance) {
        return !isTame() && distance > ForestFloorSpawner.KEEP_DISTANCE_SQUARED;
    }
    @Override public boolean isNoGravity() { return true; }
    @Override protected void checkFallDamage(double distance, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STAMINA, 50 * UNITS_PER_SECOND);
        entityData.define(FLIGHT_SECONDS, 50);
        entityData.define(RECOVERY, 40);
        entityData.define(AMBER, false);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getItem() instanceof StarMothCocoonItem cocoon) return cocoon.capture(stack, player, this);
        MothFeed feed = MothFeed.of(stack);
        boolean owner = !isVehicle() && isOwnedBy(player);
        boolean canFeed = owner && !level().isClientSide;
        // 两端都接住喂食交互，避免拒食时转为玩家自己吃果子或使用药水。
        if (stack.is(ForestMobs.MOTH_DUST.get())) {
            if (!isVehicle() && !isTame() && !level().isClientSide) {
                if (trust == 2 && ForgeEventFactory.onAnimalTame(this, player)) return InteractionResult.FAIL;
                if (!player.getAbilities().instabuild) stack.shrink(1);
                if (++trust == 3) {
                    tame(player);
                    lure = null;
                    level().broadcastEntityEvent(this, (byte) 7);
                } else {
                    level().broadcastEntityEvent(this, ANIM_NIBBLE);
                }
            }
        } else if (feed != null) {
            if (canFeed) train(player, stack, feed);
        } else if (stack.is(FRUIT.get().asItem())) {
            if (canFeed) {
                if (getHealth() < getMaxHealth() || entityData.get(STAMINA) < capacity()) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    heal(5);
                    entityData.set(STAMINA, Math.min(capacity(), entityData.get(STAMINA) + capacity() / 4));
                    level().broadcastEntityEvent(this, ANIM_NIBBLE);
                } else {
                    rejectFeed();
                }
            }
        } else if (MothPotions.isPotion(stack)) {
            if (canFeed) {
                if (potions.drink(this, player, stack)) {
                    if (!player.getAbilities().instabuild) {
                        player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                    }
                    level().broadcastEntityEvent(this, ANIM_NIBBLE);
                } else {
                    rejectFeed();
                }
            }
        } else if (stack.is(ForestMobs.TREANT_HEART.get())) {
            if (canFeed) {
                if (potions.preserve(this, player)) {
                    if (!player.getAbilities().instabuild) stack.shrink(1);
                    if (player instanceof ServerPlayer ownerPlayer) ForestTriggers.MOTH_PRESERVED.trigger(ownerPlayer);
                    level().broadcastEntityEvent(this, ANIM_HEART);
                } else {
                    rejectFeed();
                }
            }
        } else if (owner && stack.isEmpty() && !player.isShiftKeyDown()) {
            if (!level().isClientSide) {
                if (!level().noCollision(player, player.getBoundingBox().move(
                        getX() - player.getX(), getY() + 1.15 - player.getY(), getZ() - player.getZ()))) {
                    message(player, "blocked");
                } else if (player.startRiding(this)) {
                    hintTicks = 80;
                    message(player, "controls");
                }
            }
        } else return super.mobInteract(player, hand);
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private int capacity() {
        return flightSeconds() * UNITS_PER_SECOND;
    }

    public int flightSeconds() { return entityData.get(FLIGHT_SECONDS); }
    public double recoveryRate() { return recoveryTwentieths() / 20.0; }
    public double flightSpeed() { return effectiveFlyingSpeed() * 20; }

    // 按当前移速相对基础移速的倍率缩放飞行速度，使迅捷/缓慢等移速效果同步生效。
    private double movementSpeedFactor() {
        return Math.max(0.0, getAttributeValue(Attributes.MOVEMENT_SPEED) / BASE_MOVEMENT_SPEED);
    }

    private double effectiveFlyingSpeed() {
        return getAttributeValue(Attributes.FLYING_SPEED) * movementSpeedFactor();
    }

    private void rejectFeed() {
        if (tickCount < nextRejectTick) return;
        nextRejectTick = tickCount + animDuration(ANIM_REJECT);
        level().broadcastEntityEvent(this, ANIM_REJECT);
        LOGGER.debug("GiantStarMoth {} rejected feed, next rejection allowed at tick {}", getId(), nextRejectTick);
    }

    private void train(Player player, ItemStack stack, MothFeed feed) {
        int count = feeds.getOrDefault(feed, 0);
        if (count >= feed.limit) {
            rejectFeed();
            return;
        }
        byte anim;
        switch (feed) {
            case FRUIT -> {
                entityData.set(RECOVERY, entityData.get(RECOVERY) + 20);
                anim = ANIM_ENCHANTED_FRUIT;
            }
            case SILVER -> {
                entityData.set(FLIGHT_SECONDS, flightSeconds() + 10);
                entityData.set(STAMINA, entityData.get(STAMINA) + 10 * UNITS_PER_SECOND);
                anim = ANIM_SILVER;
            }
            case ESSENCE -> {
                var speedAttr = getAttribute(Attributes.FLYING_SPEED);
                speedAttr.setBaseValue(speedAttr.getBaseValue() + 2.0 / 20);
                anim = ANIM_ESSENCE;
            }
            case AMBER -> {
                entityData.set(AMBER, true);
                anim = ANIM_AMBER;
            }
            default -> anim = ANIM_NIBBLE;
        }
        feeds.put(feed, count + 1);
        if (!player.getAbilities().instabuild) stack.shrink(1);
        if (feeds.size() == MothFeed.values().length && player instanceof ServerPlayer owner) {
            ForestTriggers.MOTH_TRAINED.trigger(owner);
        }
        level().broadcastEntityEvent(this, anim);
    }

    private int recoveryTwentieths() {
        return entityData.get(RECOVERY) * (entityData.get(AMBER) && !supported() ? 2 : 1);
    }

    // 看向别处和松键后的惯性都不算操控，顶住障碍持续按键仍算操控。
    private boolean steering() {
        if (!(getControllingPassenger() instanceof Player rider)) return false;
        return descentHeld || rider.xxa != 0 || rider.zza != 0 || ((MothRiderAccess) rider).caveexpansion$mothRiderJumping();
    }

    private void updateEnergy() {
        int energy = entityData.get(STAMINA);
        if (!steering()) {
            if (energy >= capacity()) return;
            // 单次结算不足一个体力单位的余数留给下次，避免奇数档位被截断。
            int gain = recoveryTwentieths() + recoveryRemainder;
            int next = Math.min(capacity(), energy + gain / 2);
            recoveryRemainder = next == capacity() ? 0 : gain % 2;
            entityData.set(STAMINA, next);
        } else if (energy > 0 && !supported()) {
            entityData.set(STAMINA, Math.max(0, energy - UNITS_PER_SECOND / 4));
        }
    }

    private static void message(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.caveexpansion.giant_star_moth." + key, args), true);
    }

    @Override
    public LivingEntity getControllingPassenger() {
        return getFirstPassenger() instanceof Player player && isOwnedBy(player) ? player : null;
    }

    @Override
    public double getPassengersRidingOffset() {
        return 1.14;
    }

    private boolean inForest() {
        return level().getBiome(blockPosition()).is(FOREST);
    }

    // 载具由骑手客户端移动，服务端用实际碰撞判断落地，避免依赖不同版本的载具着地标记。
    private boolean supported() {
        return !level().noCollision(this, getBoundingBox().move(0, -0.055, 0));
    }

    public static int animDuration(byte anim) {
        return switch (anim) {
            case ANIM_NIBBLE -> 22;
            case ANIM_SILVER -> 30;
            case ANIM_ENCHANTED_FRUIT -> 32;
            case ANIM_ESSENCE -> 28;
            case ANIM_AMBER -> 36;
            case ANIM_HEART -> 34;
            case ANIM_REJECT -> 18;
            default -> 0;
        };
    }

    private void startFeedAnim(byte anim) {
        // 网络延迟可能让两次拒食事件挤在一起，先播完当前动作。
        if (anim == ANIM_REJECT && feedAnim == ANIM_REJECT) return;
        feedAnim = anim;
        feedAnimTick = 0;
        feedAnimDuration = animDuration(anim);
        LOGGER.debug("GiantStarMoth {} started feed anim eventId={} duration={}", getId(), anim, feedAnimDuration);
    }

    @Override
    public void handleEntityEvent(byte id) {
        if (id == 7) {
            super.handleEntityEvent(id);
            startFeedAnim(ANIM_ENCHANTED_FRUIT);
        } else if (id >= ANIM_NIBBLE && id <= ANIM_REJECT) {
            startFeedAnim(id);
        } else {
            super.handleEntityEvent(id);
        }
    }

    private void spawnFeedParticles() {
        float rad = -getYRot() * Mth.DEG_TO_RAD;
        double fx = Mth.sin(rad), fz = Mth.cos(rad);
        double hx = getX() + fx * 0.85, hy = getY() + 0.72, hz = getZ() + fz * 0.85;
        double tx = getX() - fx * 0.95, ty = getY() + 0.76, tz = getZ() - fz * 0.95;
        switch (feedAnim) {
            case ANIM_NIBBLE -> {
                if (feedAnimTick == 4 || feedAnimTick == 11) {
                    for (int i = 0; i < 3; i++) {
                        level().addParticle(ParticleTypes.GLOW,
                                hx + (random.nextDouble() - 0.5) * 0.35, hy + (random.nextDouble() - 0.5) * 0.25,
                                hz + (random.nextDouble() - 0.5) * 0.35, 0, 0.02, 0);
                    }
                }
            }
            case ANIM_SILVER -> {
                if (feedAnimTick == 15 || feedAnimTick == 22) {
                    for (int i = 0; i < 5; i++) {
                        level().addParticle(ParticleTypes.END_ROD,
                                tx + (random.nextDouble() - 0.5) * 0.45, ty + (random.nextDouble() - 0.5) * 0.35,
                                tz + (random.nextDouble() - 0.5) * 0.45,
                                (random.nextDouble() - 0.5) * 0.05, 0.03 + random.nextDouble() * 0.03,
                                (random.nextDouble() - 0.5) * 0.05);
                    }
                }
            }
            case ANIM_ENCHANTED_FRUIT -> {
                if (feedAnimTick >= 12 && feedAnimTick <= 24 && feedAnimTick % 3 == 0) {
                    for (int i = 0; i < 3; i++) {
                        level().addParticle(ParticleTypes.ENCHANT,
                                getX() + (random.nextDouble() - 0.5) * 1.6, getY() + 0.9 + random.nextDouble() * 0.4,
                                getZ() + (random.nextDouble() - 0.5) * 1.6, 0, 0.05, 0);
                    }
                    level().addParticle(ParticleTypes.GLOW,
                            getX() + (random.nextDouble() - 0.5) * 1.4, getY() + 0.85,
                            getZ() + (random.nextDouble() - 0.5) * 1.4, 0, 0.03, 0);
                }
            }
            case ANIM_ESSENCE -> {
                if (feedAnimTick == 8 || feedAnimTick == 13 || feedAnimTick == 18) {
                    for (int i = 0; i < 4; i++) {
                        level().addParticle(ParticleTypes.CLOUD,
                                getX() + (random.nextDouble() - 0.5) * 1.5, getY() + 0.55,
                                getZ() + (random.nextDouble() - 0.5) * 1.5,
                                (random.nextDouble() - 0.5) * 0.08, -0.02, (random.nextDouble() - 0.5) * 0.08);
                    }
                    for (int i = 0; i < 2; i++) {
                        level().addParticle(ParticleTypes.HAPPY_VILLAGER,
                                getX() + (random.nextDouble() - 0.5) * 1.2, getY() + 0.8 + random.nextDouble() * 0.3,
                                getZ() + (random.nextDouble() - 0.5) * 1.2, 0, 0.04, 0);
                    }
                }
            }
            case ANIM_AMBER -> {
                if (feedAnimTick >= 9 && feedAnimTick <= 27 && feedAnimTick % 3 == 0) {
                    for (int i = 0; i < 2; i++) {
                        level().addParticle(ParticleTypes.WAX_ON,
                                getX() + (random.nextDouble() - 0.5) * 1.5, getY() + 0.7 + random.nextDouble() * 0.4,
                                getZ() + (random.nextDouble() - 0.5) * 1.5, 0, 0.04, 0);
                        level().addParticle(ParticleTypes.END_ROD,
                                getX() + (random.nextDouble() - 0.5) * 1.3, getY() + 0.5,
                                getZ() + (random.nextDouble() - 0.5) * 1.3, 0, 0.055, 0);
                    }
                }
            }
            case ANIM_HEART -> {
                if (feedAnimTick == 11 || feedAnimTick == 17) {
                    for (int i = 0; i < 2; i++) {
                        level().addParticle(ParticleTypes.HEART,
                                getX() + (random.nextDouble() - 0.5) * 0.8, getY() + 1.05 + random.nextDouble() * 0.2,
                                getZ() + (random.nextDouble() - 0.5) * 0.8, 0, 0.04, 0);
                    }
                } else if (feedAnimTick == 23) {
                    for (int i = 0; i < 5; i++) {
                        level().addParticle(ParticleTypes.HAPPY_VILLAGER,
                                getX() + (random.nextDouble() - 0.5) * 1.5, getY() + 0.85 + random.nextDouble() * 0.3,
                                getZ() + (random.nextDouble() - 0.5) * 1.5, 0, 0.04, 0);
                    }
                }
            }
        }
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            oldFlight = flight;
            oldGlide = glide;
            oldClimb = climb;
            oldBank = bank;
            oldSpeed = speed;
            oldFlapPhase = flapPhase;
            double dy = getY() - yo;
            double horiz = Math.hypot(getX() - xo, getZ() - zo);
            flight = Mth.approach(flight, supported() ? 0 : 1, 0.125F);
            // 用实际下降速度渐入缓降振翅，垂直落下和向前俯飞共用连续相位。
            float descending = (float) Mth.clamp((-dy - 0.025) / 0.08, 0.0, 1.0);
            glide = Mth.approach(glide, descending, 0.18F);
            climb = Mth.approach(climb, dy > 0.06 ? 1 : 0, 0.1F);
            speed = Mth.approach(speed, (float) Mth.clamp(horiz / 0.80, 0.0, 1.6), 0.16F);
            float yawDelta = Mth.wrapDegrees(getYRot() - yRotO);
            bank = Mth.approach(bank, Mth.clamp(yawDelta * 0.11F, -1.0F, 1.0F) * flight, 0.14F);
            float flapStep = (Mth.PI / 6.0F) * (0.92F + 0.24F * speed + 0.18F * climb);
            flapPhase += Mth.lerp(glide, flapStep, Mth.TWO_PI / 10.0F);
            if (flapPhase > Mth.TWO_PI * 64.0F) {
                flapPhase -= Mth.TWO_PI * 64.0F;
                oldFlapPhase -= Mth.TWO_PI * 64.0F;
            }
            if (feedAnim != ANIM_NONE) {
                feedAnimTick++;
                spawnFeedParticles();
                if (feedAnimTick >= feedAnimDuration || isVehicle()) {
                    feedAnim = ANIM_NONE;
                    feedAnimTick = 0;
                    feedAnimDuration = 0;
                }
            }
        } else if (tickCount % 5 == 0) {
            updateEnergy();
            if (hintTicks > 0) hintTicks -= 5;
            if (hintTicks <= 0 && getControllingPassenger() instanceof Player player && tickCount % 20 == 0) {
                int energy = entityData.get(STAMINA);
                int max = capacity();
                if (!inForest()) message(player, "outside");
                else if (energy == 0) message(player, "tired");
                else if (energy < max) message(player, "stamina", Math.min(99, (energy * 100 + max - 1) / max));
            }
        }
    }

    public void setClimbing(boolean pressed) { climbing = pressed; }

    public boolean setDescending(boolean pressed) {
        if (descentHeld == pressed) return false;
        descentHeld = pressed;
        return true;
    }

    @Override
    protected void removePassenger(Entity passenger) {
        super.removePassenger(passenger);
        descentHeld = false;
        climbing = false;
    }

    @Override
    protected Vec3 getRiddenInput(Player rider, Vec3 input) {
        boolean ascend = climbing;
        boolean resting = rider.xxa == 0 && rider.zza == 0 && !ascend && !descentHeld;
        boolean powered = (resting || entityData.get(STAMINA) > 0) && inForest();
        double forward = rider.zza < 0 ? rider.zza * 0.55 : rider.zza;
        // 手动升降优先于视角，两键同时按下时保持高度。
        double rise = (ascend ? 0.72 : 0) - (descentHeld ? 0.72 : 0);
        if (!ascend && !descentHeld && forward > 0) rise = Mth.clamp(-rider.getXRot() / 65.0, -0.85, 0.75);
        if (Math.abs(rise) < 0.16) rise = 0;
        boolean grounded = supported();
        if (!powered || grounded && rise <= 0) {
            return new Vec3(rider.xxa * 0.6, grounded ? -0.4 : -0.7, forward)
                    .scale(getAttributeValue(Attributes.MOVEMENT_SPEED));
        }
        Vec3 direction = new Vec3(rider.xxa * 0.7, rise, forward);
        if (direction.lengthSqr() > 0.95) direction = direction.normalize();
        return direction.scale(effectiveFlyingSpeed());
    }

    @Override
    protected void tickRidden(Player rider, Vec3 input) {
        super.tickRidden(rider, input);
        setYRot(rider.getYRot());
        setYBodyRot(getYRot());
        setYHeadRot(getYRot());
    }

    @Override
    public void travel(Vec3 input) {
        if (!isControlledByLocalInstance()) return;
        if (getControllingPassenger() instanceof Player rider) {
            Vec3 velocity = getDeltaMovement().lerp(input.yRot(-getYRot() * Mth.DEG_TO_RAD),
                    input.lengthSqr() == 0 ? 0.72 : 0.32);
            // 除蛾身外也检查骑手头部，避免在低矮树枝下上升时窒息。
            var seat = rider.getBoundingBox().move(getX() - rider.getX(), getY() + 1.15 - rider.getY(), getZ() - rider.getZ());
            if (!level().noCollision(rider, seat.move(velocity))) {
                velocity = velocity.y > 0 && level().noCollision(rider, seat.move(velocity.x, 0, velocity.z))
                        ? new Vec3(velocity.x, 0, velocity.z) : new Vec3(0, Math.min(0, velocity.y), 0);
            }
            setDeltaMovement(velocity);
        } else if (!isNoAi()) {
            Vec3 wanted = idleMotion();
            setDeltaMovement(getDeltaMovement().lerp(wanted, 0.26));
            if (wanted.horizontalDistanceSqr() > 0.001) {
                float yaw = (float) Math.toDegrees(Mth.atan2(wanted.z, wanted.x)) - 90;
                setYRot(Mth.approachDegrees(getYRot(), yaw, 12));
                setYBodyRot(getYRot());
                setYHeadRot(getYRot());
            }
        }
        move(MoverType.SELF, getDeltaMovement());
    }

    private boolean tempting(Player player) {
        return player.isAlive() && !player.isSpectator() && (!isTame() || isOwnedBy(player))
                && (player.isHolding(FRUIT.get().asItem()) || !isTame() && player.isHolding(ForestMobs.MOTH_DUST.get()));
    }

    private Vec3 idleMotion() {
        if (isInWater()) return new Vec3(0, 0.1, 0);
        if (tickCount % 20 == 0) {
            lure = level().getNearestPlayer(getX(), getY(), getZ(), 14, entity -> entity instanceof Player p && tempting(p));
        }
        if (lure != null && tempting(lure) && distanceToSqr(lure) < 225 && hasLineOfSight(lure) && inForest()) {
            Vec3 delta = lure.position().add(0, 0.6, 0).subtract(position());
            return delta.lengthSqr() < 4 ? Vec3.ZERO : delta.normalize().scale(0.17 * movementSpeedFactor());
        }
        // 驯服后降落在下马处。野生个体短距离巡飞，随后重新落回树冠。
        if (!isTame() && inForest()) {
            if (horizontalCollision) patrolTicks = 0;
            if (patrolTicks > 0) {
                patrolTicks--;
                return patrol.scale(movementSpeedFactor());
            }
            if (supported() && random.nextInt(240) == 0) {
                patrolTicks = 40 + random.nextInt(45);
                patrol = new Vec3(random.nextDouble() - 0.5, 0.15, random.nextDouble() - 0.5).normalize().scale(0.11);
            }
        }
        return new Vec3(0, -0.115, 0);
    }

    public float flight(float partial) { return Mth.lerp(partial, oldFlight, flight); }
    public float glide(float partial) { return Mth.lerp(partial, oldGlide, glide); }
    public float climb(float partial) { return Mth.lerp(partial, oldClimb, climb); }
    public float bank(float partial) { return Mth.lerp(partial, oldBank, bank); }
    public float moveSpeed(float partial) { return Mth.lerp(partial, oldSpeed, speed); }
    public float flapPhase(float partial) { return Mth.lerp(partial, oldFlapPhase, flapPhase); }
    public byte feedAnim() { return feedAnim; }
    public float feedAnimAge(float partial) { return feedAnim == ANIM_NONE ? 0.0F : feedAnimTick + partial; }
    public float glowBoost(float partial) {
        if (feedAnim == ANIM_NONE || feedAnimDuration <= 0) return 0.0F;
        float u = Mth.clamp((feedAnimTick + partial) / feedAnimDuration, 0.0F, 1.0F);
        return switch (feedAnim) {
            case ANIM_SILVER, ANIM_ENCHANTED_FRUIT, ANIM_AMBER, ANIM_HEART -> Mth.sin(u * Mth.PI);
            default -> 0.0F;
        };
    }
    public float staminaFraction() { return entityData.get(STAMINA) / (float) capacity(); }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("MothTrust", trust);
        tag.putInt("MothFlightSeconds", flightSeconds());
        tag.putInt("MothRecovery", entityData.get(RECOVERY));
        tag.putInt("MothEnergy", entityData.get(STAMINA));
        feeds.forEach((feed, count) -> tag.putInt(feed.key, count));
        potions.save(this, tag);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trust = Mth.clamp(tag.getInt("MothTrust"), 0, 2);
        feeds.clear();
        for (var feed : MothFeed.values()) {
            int count = Mth.clamp(tag.getInt(feed.key), 0, feed.limit);
            if (count > 0) feeds.put(feed, count);
        }
        entityData.set(AMBER, feeds.containsKey(MothFeed.AMBER));
        int seconds = tag.contains("MothFlightSeconds") ? tag.getInt("MothFlightSeconds") : flightSeconds();
        int recovery = tag.contains("MothRecovery") ? tag.getInt("MothRecovery") : entityData.get(RECOVERY);
        entityData.set(FLIGHT_SECONDS, Mth.clamp(seconds, 40, 110));
        entityData.set(RECOVERY, Mth.clamp(recovery, 30, 150));
        int energy = tag.contains("MothEnergy") ? tag.getInt("MothEnergy") : capacity();
        entityData.set(STAMINA, Mth.clamp(energy, 0, capacity()));
        potions.load(this, tag);
    }
}
