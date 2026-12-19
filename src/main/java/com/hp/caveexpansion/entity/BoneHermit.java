package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;

import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

public final class BoneHermit extends PathfinderMob {
    private static final EntityDataAccessor<Byte> ACTION = SynchedEntityData.defineId(BoneHermit.class, EntityDataSerializers.BYTE);
    private static final byte ROAM = 0, HIDE = 1, DIG = 2;
    private static final int REST = 1200;
    private int digging, cooldown, scared;
    private float fold, lastFold;

    public BoneHermit(EntityType<? extends BoneHermit> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 12).add(Attributes.ARMOR, 4)
                .add(Attributes.MOVEMENT_SPEED, 0.2).add(Attributes.FOLLOW_RANGE, 14);
    }

    static boolean canSpawn(EntityType<BoneHermit> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getBiome(pos).is(OSSUARY_SEA) && OssuarySea.isSeabed(level.getBlockState(pos.below()));
    }

    @Override public boolean removeWhenFarAway(double distance) {
        return distance > ForestFloorSpawner.KEEP_DISTANCE_SQUARED;
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(ACTION, ROAM);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new HoldStill());
        goalSelector.addGoal(2, new TemptGoal(this, 1.05, Ingredient.of(Items.BONE), false));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.84));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6));
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.BONE) || !isAlive()) return super.mobInteract(player, hand);
        if (!level().isClientSide && digging == 0) {
            if (cooldown > 0) {
                player.displayClientMessage(Component.translatable("message.caveexpansion.bone_hermit.rest"), true);
            } else if (!onGround() || !level().getBiome(blockPosition()).is(OSSUARY_SEA)
                    || !OssuarySea.isSeabed(level().getBlockState(blockPosition().below()))) {
                player.displayClientMessage(Component.translatable("message.caveexpansion.bone_hermit.ground"), true);
            } else if (level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                if (!player.getAbilities().instabuild) stack.shrink(1);
                digging = 44;
                scared = 0;
                entityData.set(ACTION, DIG);
                getNavigation().stop();
                playSound(SoundEvents.CALCITE_HIT, 0.7F, 1.25F);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            lastFold = fold;
            fold = Mth.approach(fold, entityData.get(ACTION) == HIDE ? 1 : 0, 0.15F);
            return;
        }
        if (!isAlive()) return;
        if (cooldown > 0) cooldown--;
        if (scared > 0) scared--;
        if (digging > 0) {
            if (--digging % 8 == 0) playSound(SoundEvents.SAND_HIT, 0.55F, 1.3F);
            if (digging == 0) {
                // 只翻出战利品，不破坏玩家铺设的海床。
                if (level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                    int roll = random.nextInt(100);
                    var find = roll < 10 ? Items.NAUTILUS_SHELL : roll < 25 ? Items.COPPER_INGOT
                            : roll < 50 ? Items.PRISMARINE_CRYSTALS : roll < 75 ? Items.GOLD_NUGGET : Items.PRISMARINE_SHARD;
                    spawnAtLocation(new ItemStack(find, roll < 25 ? 1 : 2 + random.nextInt(3)), 0.4F);
                }
                playSound(SoundEvents.SAND_BREAK, 0.75F, 1.2F);
                cooldown = REST;
                entityData.set(ACTION, ROAM);
            }
        } else if ((tickCount + getId()) % 8 == 0 && !isNoAi()) {
            var close = level().getNearestPlayer(getX(), getY(), getZ(), 4.5, e -> !e.isSpectator());
            boolean hide = onGround() && !isInWaterOrBubble() && (scared > 0
                    || (close != null && !close.isShiftKeyDown() && !close.isHolding(Items.BONE) && hasLineOfSight(close)));
            entityData.set(ACTION, hide ? HIDE : ROAM);
        }
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (entityData.get(ACTION) == HIDE && !source.is(DamageTypeTags.BYPASSES_ARMOR)) amount *= 0.35F;
        if (!super.hurt(source, amount)) return false;
        if (!level().isClientSide && digging == 0) scared = 60;
        return true;
    }

    public boolean isDigging() { return entityData.get(ACTION) == DIG; }
    public float fold(float partial) { return Mth.lerp(partial, lastFold, fold); }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SiftTicks", digging);
        tag.putInt("SiftCooldown", cooldown);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        digging = Mth.clamp(tag.getInt("SiftTicks"), 0, 44);
        cooldown = Mth.clamp(tag.getInt("SiftCooldown"), 0, REST);
        entityData.set(ACTION, digging > 0 ? DIG : ROAM);
    }

    private final class HoldStill extends Goal {
        HoldStill() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
        @Override public boolean canUse() { return entityData.get(ACTION) != ROAM; }
        @Override public void start() { getNavigation().stop(); }
    }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 0.41F;
    }
}
