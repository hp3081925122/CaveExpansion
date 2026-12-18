package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.level.ClipContext;
import com.hp.caveexpansion.StarfruitBlock;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.event.ForgeEventFactory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.*;

public final class StarMoth extends AmbientCreature {
    private static final EntityDataAccessor<Boolean> POLLEN = SynchedEntityData.defineId(StarMoth.class, EntityDataSerializers.BOOLEAN);
    private BlockPos flower;
    private int forageDelay, flowerTicks, loadedTicks, warningDelay;
    private static final EntityDataAccessor<Byte> ACTIVITY = SynchedEntityData.defineId(StarMoth.class, EntityDataSerializers.BYTE);
    private static final byte FLY = 0, ROOST = 1, SCATTER = 2;
    private BlockPos fruit;
    private BlockPos meal;
    private int mealDelay, approachTicks;
    private BlockPos perch;
    private Player lure;
    private int fruitCarrier = -1;
    private float carrierAngle;
    private Vec3 destination;
    private Vec3 escape;
    private int flightTicks, searchDelay, perchDelay, restTicks, alarmTicks;
    private float fold, oldFold;
    private final float radius = 0.92F + random.nextFloat() * 0.92F;
    private final float orbit = (0.044F + random.nextFloat() * 0.021F) * (random.nextBoolean() ? 1 : -1);
    private float phase = random.nextFloat() * 6.283F;

    public StarMoth(EntityType<? extends StarMoth> type, Level level) {
        super(type, level);
        perchDelay = 100 + random.nextInt(180);
        mealDelay = 300 + random.nextInt(301);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 4);
    }

    public static boolean canSpawn(EntityType<StarMoth> type, LevelAccessor level, MobSpawnType reason,
                                   BlockPos pos, RandomSource random) {
        return level.isEmptyBlock(pos) && level.getWorldBorder().isWithinBounds(pos)
                && level.getBrightness(LightLayer.BLOCK, pos) >= 5 && level.getBiome(pos).is(FOREST)
                && level.isAreaLoaded(pos, 5)
                && BlockPos.findClosestMatch(pos, 5, 5, p -> StarfruitBlock.isFruit(level.getBlockState(p))).isPresent();
    }

    @Override
    public int getMaxSpawnClusterSize() {
        return 7;
    }

    @Override
    protected void defineSynchedData() {
        super.defineSynchedData();
        this.entityData.define(ACTIVITY, FLY);
        this.entityData.define(POLLEN, false);
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (!held.is(Items.GLASS_BOTTLE) || !entityData.get(POLLEN) || !isAlive()) return super.mobInteract(player, hand);
        if (!level().isClientSide) {
            spendPollen();
            player.setItemInHand(hand, ItemUtils.createFilledResult(held, player, new ItemStack(ForestMobs.MOTH_DUST.get())));
            playSound(SoundEvents.BOTTLE_FILL, 0.7F, 1.25F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    boolean hasPollen() {
        return entityData.get(POLLEN);
    }

    void spendPollen() {
        entityData.set(POLLEN, false);
        loadedTicks = 0;
        forageDelay = 600 + random.nextInt(400);
    }

    private boolean clearPath(Vec3 point) {
        return level().clip(new ClipContext(getEyePosition(), point, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS;
    }

    private boolean visitFlower() {
        if (entityData.get(POLLEN) || forageDelay > 0) return false;
        if (flower == null) {
            forageDelay = 120 + random.nextInt(100);
            if (!level().isAreaLoaded(blockPosition(), 6)) return false;
            flower = BlockPos.findClosestMatch(blockPosition(), 6, 6, p -> level().getBlockState(p).is(MOONBELL.get())
                    && level().isEmptyBlock(p.above()) && clearPath(p.getCenter().add(0, 0.65, 0)))
                    .map(BlockPos::immutable).orElse(null);
            if (flower == null) return false;
            forageDelay = 0;
            flowerTicks = 120;
        }
        if (--flowerTicks <= 0 || !level().isLoaded(flower) || !level().getBlockState(flower).is(MOONBELL.get())) {
            flower = null;
            forageDelay = 140;
            return false;
        }
        Vec3 point = flower.getCenter().add(0, 0.65, 0);
        steer(point.subtract(position()), 0.155);
        if (distanceToSqr(point) < 0.32 && clearPath(point)) {
            entityData.set(POLLEN, true);
            loadedTicks = 0;
            flower = null;
            playSound(SoundEvents.BEE_POLLINATE, 0.38F, 1.35F);
        }
        return true;
    }

    private void pollinate() {
        if (!entityData.get(POLLEN) || loadedTicks < 160 || distanceToSqr(fruit.getCenter()) > 4.5
                || (tickCount + getId()) % 40 != 0 || !clearPath(fruit.getCenter())) return;
        BlockPos end = StarfruitBlock.growthTip(level(), fruit);
        if (end == null || !ForgeEventFactory.getMobGriefingEvent(level(), this)) return;
        if (random.nextInt(3) == 0) StarfruitBlock.grow(level(), end);
        spendPollen();
    }

    // 只吃果串末端的普通果，避免中间断开导致下方果实一同脱落。
    private boolean edibleTip(BlockPos pos) {
        return level().getBlockState(pos).is(FRUIT.get())
                && !StarfruitBlock.isFruit(level().getBlockState(pos.below()))
                && level().getWorldBorder().isWithinBounds(pos);
    }

    private boolean visitMeal() {
        if (mealDelay > 0 || hasPollen()) return false;
        if (meal == null) {
            if (fruit == null) return false;
            mealDelay = 200 + random.nextInt(100);
            if (!ForgeEventFactory.getMobGriefingEvent(level(), this)) return false;
            // 优先沿正在盘旋的果串下探，末端是附魔果时再找附近其他果串。
            BlockPos tip = fruit;
            for (int i = 0; i < 9 && StarfruitBlock.isFruit(level().getBlockState(tip.below())); i++) {
                tip = tip.below();
            }
            if (edibleTip(tip) && clearPath(tip.getCenter())) {
                meal = tip;
            } else if (level().isAreaLoaded(blockPosition(), 6)) {
                meal = BlockPos.findClosestMatch(blockPosition(), 6, 6, p -> edibleTip(p) && clearPath(p.getCenter()))
                        .map(BlockPos::immutable).orElse(null);
            }
            if (meal == null) return false;
            mealDelay = 0;
            approachTicks = 120;
        }
        if (--approachTicks <= 0 || !level().isLoaded(meal) || !edibleTip(meal)
                || distanceToSqr(meal.getCenter()) > 225) {
            meal = null;
            mealDelay = 100;
            return false;
        }

        // 从果实下端靠近，给变大后的身体留出空间。
        Vec3 point = Vec3.atBottomCenterOf(meal).add(0, -0.35, 0);
        steer(point.subtract(position()), 0.155);
        if (distanceToSqr(point) > 0.16) return true;
        var giant = ForestMobs.GIANT_STAR_MOTH.get();
        var bounds = giant.getDimensions().makeBoundingBox(position());
        if (!level().noCollision(this, bounds) || level().containsAnyLiquid(bounds)) return true;
        BlockPos bite = meal;
        meal = null;
        mealDelay = 100;
        if (!clearPath(bite.getCenter()) || !ForgeEventFactory.getMobGriefingEvent(level(), this)
                || !edibleTip(bite) || !level().removeBlock(bite, false)) return false;

        // 只有成功移除一颗果实的那只蛾才进行一次判定，失败也进入饱食期。
        mealDelay = 2400 + random.nextInt(1201);
        fruit = null;
        searchDelay = 0;
        playSound(SoundEvents.GENERIC_EAT, 0.55F, 1.35F);
        if (random.nextInt(10) == 0) {
            var grown = convertTo(giant, true);
            if (grown != null) grown.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.8F, 1.2F);
        }
        return true;
    }

    public boolean scattering() {
        return entityData.get(ACTIVITY) == SCATTER;
    }

    public float folded(float partialTick) {
        return Mth.lerp(partialTick, oldFold, fold);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (entityData.get(POLLEN) && tickCount % 5 == 0) {
                level().addParticle(ParticleTypes.FALLING_NECTAR, getX(), getY(0.5), getZ(), 0, 0, 0);
            }
            oldFold = fold;
            fold = Mth.clamp(fold + (entityData.get(ACTIVITY) == ROOST ? 0.1F : -0.14F), 0, 1);
        }
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        phase += orbit;
        if (forageDelay > 0) forageDelay--;
        if (mealDelay > 0) mealDelay--;
        if (entityData.get(POLLEN) && ++loadedTicks >= 2400) spendPollen();
        if (warningDelay > 0) warningDelay--;
        if (warningDelay == 0 && alarmTicks == 0 && (tickCount + getId()) % 20 == 0) {
            for (var mimic : level().getEntitiesOfClass(LanternMimic.class, getBoundingBox().inflate(3))) {
                if (!mimic.isAlive() || !mimic.disguised() || !hasLineOfSight(mimic)) continue;
                warningDelay = 120;
                scatterFrom(mimic.position());
                break;
            }
        }
        if (alarmTicks > 0) {
            if (horizontalCollision || verticalCollision) escape = new Vec3(-escape.z, -escape.y, escape.x);
            steer(escape, 0.31);
            if (--alarmTicks == 0) entityData.set(ACTIVITY, FLY);
            return;
        }
        if (isInWaterOrBubble() || isInLava()) {
            leavePerch();
            setDeltaMovement(0, 0.16, 0);
            return;
        }
        if ((tickCount + getId()) % 10 == 0) {
            lure = level().getNearestPlayer(getX(), getY(), getZ(), 10,
                    e -> distanceToSqr(e) < 100 && canFollow(e) && hasLineOfSight(e));
        }
        if (lure != null && (!canFollow(lure) || distanceToSqr(lure) > 121)) lure = null;
        if (lure != null) {
            leavePerch();
            circle(lure.getEyePosition().add(0, -0.56, 0), 1.33 + radius * 0.56, 0.21, phase);
            return;
        }
        if (RanchGoal.outsideYard(this, blockPosition())) {
            leavePerch();
            fruitCarrier = -1;
            fruit = flower = null;
            circle(RanchGoal.anchor(this).getCenter(), 1.3, 0.19, phase);
            return;
        }
        if (fruitCarrier != -1) {
            if (level().getEntity(fruitCarrier) instanceof Tuftail beast && beast.isAlive() && beast.carrying()
                    && distanceToSqr(beast) < 64 && (tickCount % 8 != 0 || hasLineOfSight(beast))) {
                leavePerch();
                circle(beast.getEyePosition().add(0, 0.72, 0), 0.68 + 0.35 * radius, 0.175,
                        beast.tickCount * 0.053F + carrierAngle);
                return;
            }
            fruitCarrier = -1;
        }
        if (perch != null) {
            if (visitPerch()) return;
            leavePerch();
        }
        if (visitFlower()) return;
        if (fruit != null && (distanceToSqr(fruit.getCenter()) > 225 || !level().isLoaded(fruit)
                || !StarfruitBlock.isFruit(level().getBlockState(fruit)))) fruit = null;
        // 果串只在失去锚点后重找，找不到时降低频率。每只灯蛾的相位、转向和飞行半径不同。
        if (fruit == null && --searchDelay <= 0) {
            searchDelay = 65 + random.nextInt(45);
            if (level().isAreaLoaded(blockPosition(), 6)) {
                fruit = BlockPos.findClosestMatch(blockPosition(), 6, 6, p -> StarfruitBlock.isFruit(level().getBlockState(p)))
                        .map(BlockPos::immutable).orElse(null);
            }
        }
        if (visitMeal()) return;
        if (--perchDelay <= 0) {
            perchDelay = 200 + random.nextInt(260);
            if (level().isAreaLoaded(blockPosition(), 4)) {
                // 只在选树叶时看一次同伴已占用或正在飞往的位置。
                var neighbors = level().getEntitiesOfClass(StarMoth.class, getBoundingBox().inflate(9),
                        other -> other != this && other.perch != null);
                perch = BlockPos.findClosestMatch(blockPosition(), 4, 7, p -> p.getY() >= getY()
                        && level().getBlockState(p).is(LEAVES.get()) && level().isEmptyBlock(p.below())
                        && neighbors.stream().noneMatch(other -> p.equals(other.perch)))
                        .map(BlockPos::immutable).orElse(null);
                flightTicks = 80;
            }
        }
        if (fruit != null && !horizontalCollision && !verticalCollision) {
            pollinate();
            circle(fruit.getCenter(), radius, 0.116, phase);
        } else {
            if (destination == null || --flightTicks <= 0 || horizontalCollision || verticalCollision
                    || distanceToSqr(destination) < 0.36) {
                double lift = onGround() ? 1.3 : random.nextDouble() * 3.2 - 1.5;
                destination = position().add(random.nextDouble() * 5 - 2.5, lift, random.nextDouble() * 5 - 2.5);
                flightTicks = 28 + random.nextInt(22);
            }
            steer(destination.subtract(position()), 0.09);
        }
    }

    private boolean canFollow(Entity entity) {
        return entity instanceof Player player && player.level() == level() && player.isAlive() && !player.isSpectator()
                && (player.isHolding(FRUIT.get().asItem()) || player.isHolding(ENCHANTED_FRUIT.get().asItem()));
    }

    void noticeFruit(Tuftail beast, float angle) {
        if (alarmTicks == 0 && (fruitCarrier == -1 || fruitCarrier == beast.getId()) && !isNoAi() && hasLineOfSight(beast)) {
            fruitCarrier = beast.getId();
            carrierAngle = angle;
        }
    }

    private boolean visitPerch() {
        if (!level().isLoaded(perch) || !level().getBlockState(perch).is(LEAVES.get())
                || !level().isEmptyBlock(perch.below())) return false;
        Vec3 anchor = Vec3.atBottomCenterOf(perch).add(0, -getBbHeight(), 0);
        if (restTicks > 0) {
            if (distanceToSqr(anchor) > 0.16 || --restTicks == 0) return false;
            setDeltaMovement(Vec3.ZERO);
            return true;
        }
        if (distanceToSqr(anchor) < 0.015) {
            setPos(anchor);
            setDeltaMovement(Vec3.ZERO);
            restTicks = 85 + random.nextInt(110);
            entityData.set(ACTIVITY, ROOST);
            return true;
        }
        if (--flightTicks <= 0) return false;
        steer(anchor.subtract(position()), 0.107);
        return true;
    }

    private void leavePerch() {
        if (perch != null) {
            perch = null;
            restTicks = 0;
            entityData.set(ACTIVITY, FLY);
            perchDelay = 180 + random.nextInt(260);
        }
    }

    private void circle(Vec3 center, double r, double speed, float angle) {
        Vec3 point = center.add(r * Mth.cos(angle), Mth.sin(phase * 1.9F + getId() * 1.2F) * 0.41, r * Mth.sin(angle));
        steer(point.subtract(position()), speed);
    }

    private void steer(Vec3 delta, double speed) {
        Vec3 wanted = delta.lengthSqr() < 0.09 ? delta.scale(speed / 0.3) : delta.normalize().scale(speed);
        Vec3 motion = getDeltaMovement().lerp(wanted, 0.32);
        setDeltaMovement(motion);
        if (motion.horizontalDistanceSqr() > 0.00006) {
            float yaw = (float) Math.toDegrees(Mth.atan2(motion.z, motion.x)) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 19));
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!super.hurt(source, amount)) return false;
        if (!level().isClientSide) {
            Vec3 danger = source.getSourcePosition();
            if (danger == null) danger = position();
            for (StarMoth moth : level().getEntitiesOfClass(StarMoth.class, getBoundingBox().inflate(8))) {
                if (moth.isAlive() && !moth.isNoAi()) moth.scatterFrom(danger);
            }
        }
        return true;
    }

    private void scatterFrom(Vec3 danger) {
        leavePerch();
        lure = null;
        fruitCarrier = -1;
        escape = position().subtract(danger).normalize()
                .add(random.nextDouble() * 1.7 - 0.85, random.nextDouble() - 0.28, random.nextDouble() * 1.7 - 0.85);
        alarmTicks = 23 + random.nextInt(17);
        entityData.set(ACTIVITY, SCATTER);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("PollenTicks", entityData.get(POLLEN) ? loadedTicks + 1 : 0);
        tag.putInt("FlowerDelay", forageDelay);
        tag.putInt("MealDelay", mealDelay);
        if (fruit != null) tag.putLong("Starfruit", fruit.asLong());
        if (perch != null && restTicks > 0) {
            tag.putLong("Leaf", perch.asLong());
            tag.putInt("RestTicks", restTicks);
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        int pollen = tag.getInt("PollenTicks");
        entityData.set(POLLEN, pollen > 0);
        loadedTicks = Math.max(0, pollen - 1);
        forageDelay = Mth.clamp(tag.getInt("FlowerDelay"), 0, 1000);
        if (tag.contains("MealDelay")) mealDelay = Mth.clamp(tag.getInt("MealDelay"), 0, 3600);
        fruit = tag.contains("Starfruit") ? BlockPos.of(tag.getLong("Starfruit")) : null;
        if (tag.contains("Leaf") && tag.getInt("RestTicks") > 0) {
            perch = BlockPos.of(tag.getLong("Leaf"));
            restTicks = Math.min(200, tag.getInt("RestTicks"));
            entityData.set(ACTIVITY, ROOST);
        }
    }

    @Override
    public boolean isNoGravity() {
        return true;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    protected void pushEntities() {}

    @Override
    protected void checkFallDamage(double distance, boolean onGround, BlockState state, BlockPos pos) {}

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.BEE_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.AMETHYST_BLOCK_CHIME;
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.19F;
    }

    @Override
    public MobType getMobType() {
        return MobType.ARTHROPOD;
    }
}
