package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.Saltworks;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.ForgeEventFactory;

public final class Sailfox extends TamableAnimal {
    private static final EntityDataAccessor<Boolean> SNIFFING = SynchedEntityData.defineId(Sailfox.class, EntityDataSerializers.BOOLEAN);
    private static final int RANGE = 10, SIDE = RANGE * 2 + 1, DEPTH = 14;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private int trust, rest, hint, scan, best, guide;
    private float sit, oldSit, smell, oldSmell;
    private Block scent;
    private BlockPos start, target, stand;

    public Sailfox(EntityType<? extends Sailfox> type, Level level) {
        super(type, level);
        setMaxUpStep(1.05F);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 16).add(Attributes.MOVEMENT_SPEED, 0.3)
                .add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SNIFFING, false);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new SitWhenOrderedToGoal(this));
        goalSelector.addGoal(2, new SniffGoal());
        goalSelector.addGoal(3, new FollowOwnerGoal(this, 1.18, 6, 2, false));
        goalSelector.addGoal(4, new BreedGoal(this, 1.0));
        goalSelector.addGoal(5, new TemptGoal(this, 1.05, Ingredient.of(Saltworks.FISH.get()), false));
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.82));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        Sailfox kit = TideLife.FOX.get().create(level);
        if (kit != null && getOwnerUUID() != null) {
            kit.setOwnerUUID(getOwnerUUID());
            kit.setTame(true);
        }
        return kit;
    }

    @Override public boolean isFood(ItemStack stack) {
        return isTame() && (stack.is(Items.COD) || stack.is(Items.SALMON));
    }

    @Override public float getWalkTargetValue(BlockPos pos, LevelReader level) { return 0; }
    @Override public boolean removeWhenFarAway(double distance) {
        return !isTame() && trust == 0 && distance > ForestFloorSpawner.KEEP_DISTANCE_SQUARED;
    }

    @Override public boolean requiresCustomPersistence() {
        return super.requiresCustomPersistence() || isTame() || trust > 0;
    }

    public boolean sniffing() { return entityData.get(SNIFFING); }
    public float seat(float partial) { return Mth.lerp(partial, oldSit, sit); }
    public float nose(float partial) { return Mth.lerp(partial, oldSmell, smell); }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (held.is(Saltworks.FISH.get()) && (!isTame() || getHealth() < getMaxHealth())) {
            if (!level().isClientSide) {
                if (!player.getAbilities().instabuild) held.shrink(1);
                heal(5);
                playSound(SoundEvents.BRUSH_SAND, 0.7F, 1.45F);
                if (!isTame()) {
                    trust = Math.min(2, trust + 1);
                    if (trust == 2 && !ForgeEventFactory.onAnimalTame(this, player)) {
                        tame(player);
                        getNavigation().stop();
                        level().broadcastEntityEvent(this, (byte) 7);
                        notify(player, "tamed");
                    } else level().broadcastEntityEvent(this, (byte) 6);
                }
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        if (!isOwnedBy(player)) return super.mobInteract(player, hand);
        if (held.isEmpty()) {
            if (!level().isClientSide) {
                setOrderedToSit(!isOrderedToSit());
                cancel();
                notify(player, isOrderedToSit() ? "stay" : "follow");
            }
            return InteractionResult.sidedSuccess(level().isClientSide);
        }
        Block ore = held.is(Saltworks.RAW.get()) ? Saltworks.ORE.get() : held.is(Saltworks.NACRE.get()) ?
                Saltworks.NACRE_ROCK.get() : held.is(Items.BONE) ? Saltworks.MARROW.get() : null;
        if (ore == null) return super.mobInteract(player, hand);
        if (!level().isClientSide && scent == null) {
            if (rest > 0) {
                if (hint == 0) {
                    notify(player, "rest", (rest + 19) / 20);
                    hint = 40;
                }
            } else {
                setOrderedToSit(false);
                start = blockPosition();
                scent = ore;
                best = Integer.MAX_VALUE;
                scan = guide = 0;
                entityData.set(SNIFFING, true);
                getNavigation().stop();
                notify(player, "search");
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void cancel() {
        scent = null;
        start = stand = target = null;
        entityData.set(SNIFFING, false);
        getNavigation().stop();
    }

    private static void notify(Player player, String key, Object... args) {
        player.displayClientMessage(Component.translatable("message.caveexpansion.sailfox." + key, args), true);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            oldSit = sit;
            oldSmell = smell;
            sit = Mth.approach(sit, isInSittingPose() ? 1 : 0, 0.14F);
            smell = Mth.approach(smell, sniffing() ? 1 : 0, 0.13F);
            return;
        }
        if (rest > 0) --rest;
        if (hint > 0) --hint;
        if (scent == null) return;
        if (!isAlive() || isNoAi() || isOrderedToSit() || !(getOwner() instanceof Player owner)
                || !owner.isAlive() || distanceToSqr(owner) > 32 * 32) {
            cancel();
            return;
        }
        if (scan < SIDE * SIDE * DEPTH) {
            sample(owner);
            return;
        }
        if (target == null || !level().isLoaded(target) || !level().getBlockState(target).is(scent)) {
            cancel();
            return;
        }
        ++guide;
        boolean near = stand == null || stand.closerToCenterThan(position(), 2);
        entityData.set(SNIFFING, near);
        if (guide % 20 == 1 && !near) {
            getNavigation().moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 1.05);
        }
        if (near) {
            getNavigation().stop();
            getLookControl().setLookAt(target.getCenter());
        }
        if (guide == 1 || guide == 90 || guide == 170) {
            notify(owner, "found", scent.getName(), target.getX(), target.getY(), target.getZ());
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.3F);
        }
        if (guide >= 200) cancel();
    }

    // 每次闻样品才搜索。分摊到数十刻，避免强载区块，也不在日常跟随时扫描。
    private void sample(Player owner) {
        if (scan % 1600 == 0) playSound(SoundEvents.BRUSH_SAND, 0.6F, 1.2F);
        int end = Math.min(scan + 160, SIDE * SIDE * DEPTH);
        for (; scan < end; ++scan) {
            int dx = scan % SIDE - RANGE;
            int dz = scan / SIDE % SIDE - RANGE;
            int dy = scan / (SIDE * SIDE) - 9;
            int score = dx * dx + dz * dz + dy * dy;
            if (dx * dx + dz * dz > RANGE * RANGE || score >= best) continue;
            cursor.set(start.getX() + dx, start.getY() + dy, start.getZ() + dz);
            if (level().isLoaded(cursor) && level().getBlockState(cursor).is(scent)) {
                best = score;
                target = cursor.immutable();
            }
        }
        if (scan < SIDE * SIDE * DEPTH) return;
        rest = target == null ? 100 : 400;
        if (target == null || !level().isLoaded(target)) {
            notify(owner, "none");
            cancel();
            return;
        }
        for (int y = target.getY() + 1; y <= Math.max(start.getY() + 2, target.getY() + 1); y++) {
            cursor.set(target.getX(), y, target.getZ());
            if (level().isEmptyBlock(cursor) && level().isEmptyBlock(cursor.above())) {
                stand = cursor.immutable();
                break;
            }
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Trust", trust);
        tag.putInt("ScentRest", rest);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        trust = Mth.clamp(tag.getInt("Trust"), 0, 2);
        rest = Mth.clamp(tag.getInt("ScentRest"), 0, 400);
    }

    private final class SniffGoal extends Goal {
        SniffGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return scent != null; }
    }
}
