package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;

abstract class ShoreAnimal extends Animal {
    ShoreAnimal(EntityType<? extends ShoreAnimal> type, Level level) {
        super(type, level);
    }

    protected abstract ItemLike food();

    @Override public boolean isFood(ItemStack stack) { return stack.is(food().asItem()); }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new BreedGoal(this, 1.06));
        goalSelector.addGoal(3, new TemptGoal(this, 1.15, Ingredient.of(food()), false));
        goalSelector.addGoal(4, new FollowParentGoal(this, 1.08));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.86));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 5));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
    }

    @Override public float getWalkTargetValue(BlockPos pos, LevelReader level) {
        return OssuarySea.isSeabed(level.getBlockState(pos.below())) ? 5 : 0;
    }

    @Override protected void usePlayerItem(Player player, InteractionHand hand, ItemStack food) {
        super.usePlayerItem(player, hand, food);
        if (!level().isClientSide) setPersistenceRequired();
    }

    @Override public boolean removeWhenFarAway(double distance) {
        return (getSpawnType() == MobSpawnType.NATURAL || getSpawnType() == MobSpawnType.CHUNK_GENERATION)
                && distance > ForestFloorSpawner.KEEP_DISTANCE_SQUARED;
    }
}
