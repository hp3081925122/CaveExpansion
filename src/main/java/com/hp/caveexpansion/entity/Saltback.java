package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import com.hp.caveexpansion.Saltworks;
import com.hp.caveexpansion.SeaHarvest;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.IForgeShearable;

public final class Saltback extends ShoreAnimal implements IForgeShearable {
    private static final EntityDataAccessor<Boolean> CRUST = SynchedEntityData.defineId(Saltback.class, EntityDataSerializers.BOOLEAN);
    private static final int REGROW = 4800;
    private int remaining, fed;

    public Saltback(EntityType<? extends Saltback> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 24).add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.42).add(Attributes.MOVEMENT_SPEED, 0.14);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(CRUST, true);
    }

    @Override protected ItemLike food() { return Saltworks.FLOWER.get().asItem(); }

    @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return TideLife.SALTBACK.get().create(level);
    }

    public boolean encrusted() { return !isBaby() && entityData.get(CRUST); }

    @Override public boolean isShearable(ItemStack item, Level level, BlockPos pos) {
        return isAlive() && encrusted() && level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT);
    }

    @Override public List<ItemStack> onSheared(Player player, ItemStack item, Level level, BlockPos pos, int fortune) {
        if (level.isClientSide || !isShearable(item, level, pos)) return List.of();
        entityData.set(CRUST, false);
        remaining = REGROW;
        playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 0.8F, 0.8F);
        return List.of(new ItemStack(SeaHarvest.SCUTE.get()), new ItemStack(Saltworks.SALT.get(), 1 + random.nextInt(2)));
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!stack.is(Saltworks.KELP.get()) || encrusted() || isBaby()) return super.mobInteract(player, hand);
        if (!level().isClientSide && fed <= 0) {
            if (!player.getAbilities().instabuild) stack.shrink(1);
            setPersistenceRequired();
            remaining = Math.max(1, remaining - 1200);
            fed = 300;
            heal(3);
            playSound(SoundEvents.CALCITE_PLACE, 0.7F, 1.4F);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (encrusted() && source.is(DamageTypeTags.IS_PROJECTILE) && !source.is(DamageTypeTags.BYPASSES_ARMOR)) amount *= 0.5F;
        return super.hurt(source, amount);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        if (fed > 0) --fed;
        if (remaining <= 0 || tickCount % 20 != 0) return;
        remaining -= OssuarySea.isSeabed(level().getBlockState(blockPosition().below())) ? 40 : 20;
        if (remaining <= 0) {
            entityData.set(CRUST, true);
            playSound(SoundEvents.AMETHYST_CLUSTER_PLACE, 0.9F, 0.9F);
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("ShellRegrowth", remaining);
        tag.putInt("Fed", fed);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        remaining = Mth.clamp(tag.getInt("ShellRegrowth"), 0, REGROW);
        fed = Mth.clamp(tag.getInt("Fed"), 0, 300);
        entityData.set(CRUST, remaining == 0);
    }
}
