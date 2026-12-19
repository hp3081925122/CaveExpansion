package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.Saltworks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

public final class HarborGuard extends PathfinderMob {
    private BlockPos post;

    HarborGuard(EntityType<? extends HarborGuard> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 72).add(Attributes.ARMOR, 12)
                .add(Attributes.MOVEMENT_SPEED, 0.29).add(Attributes.FOLLOW_RANGE, 22)
                .add(Attributes.ATTACK_DAMAGE, 8).add(Attributes.KNOCKBACK_RESISTANCE, 0.45);
    }

    public void station(BlockPos position) {
        post = position.immutable();
        restrictTo(post, 19);
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.12, true));
        goalSelector.addGoal(2, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(3, new WaterAvoidingRandomStrollGoal(this, 0.78));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 8));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Mob.class, true,
                mob -> mob instanceof Enemy && !(mob instanceof Creeper)));
    }

    @Override public boolean canAttack(LivingEntity target) {
        return target instanceof Enemy && !isAlliedTo(target)
                && isWithinRestriction(target.blockPosition()) && super.canAttack(target);
    }

    @Override public void aiStep() {
        updateSwingTime();
        super.aiStep();
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!stack.is(Saltworks.FISH.get()) || getHealth() >= getMaxHealth()) return super.mobInteract(player, hand);
        if (!level().isClientSide) {
            if (!player.getAbilities().instabuild) stack.shrink(1);
            heal(12);
            playSound(SoundEvents.GENERIC_EAT, 1, 0.8F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (post != null) tag.putLong("GuardPost", post.asLong());
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("GuardPost")) station(BlockPos.of(tag.getLong("GuardPost")));
    }
}
