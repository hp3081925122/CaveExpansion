package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import com.hp.caveexpansion.SeaHarvest;
import java.util.EnumSet;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;

public final class DuneEel extends ShoreAnimal {
    private static final EntityDataAccessor<Boolean> BURIED = SynchedEntityData.defineId(DuneEel.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Boolean> BARB = SynchedEntityData.defineId(DuneEel.class, EntityDataSerializers.BOOLEAN);
    private static final int MOULT = 2400;
    private int regrowth, alert, hint;
    private float sink, lastSink;

    public DuneEel(EntityType<? extends DuneEel> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 10).add(Attributes.MOVEMENT_SPEED, 0.29);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(BURIED, false);
        data.define(BARB, true);
    }

    @Override protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new Goal() {
            { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP)); }
            @Override public boolean canUse() { return entityData.get(BURIED); }
            @Override public void start() { getNavigation().stop(); }
        });
    }

    @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return TideLife.EEL.get().create(level);
    }

    @Override public boolean isFood(ItemStack stack) { return stack.is(Items.COD); }
    public boolean hasSpines() { return !isBaby() && entityData.get(BARB); }
    public float sink(float partial) { return Mth.lerp(partial, lastSink, sink); }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (!held.is(Items.FISHING_ROD) || isBaby()) return super.mobInteract(player, hand);
        if (!level().isClientSide) {
            if (entityData.get(BURIED) || regrowth > 0) {
                if (hint == 0) {
                    player.displayClientMessage(Component.translatable(regrowth > 0 ?
                            "message.caveexpansion.dune_eel.moult" : "message.caveexpansion.dune_eel.sneak"), true);
                    hint = 40;
                }
            } else if (level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                regrowth = MOULT;
                entityData.set(BARB, false);
                held.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                spawnAtLocation(new ItemStack(SeaHarvest.BARB.get(), 1 + random.nextInt(2)), 0.26F);
                playSound(SoundEvents.BRUSH_SAND_COMPLETED, 0.7F, 1.15F);
                alert = 35;
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide) {
            lastSink = sink;
            sink = Mth.approach(sink, entityData.get(BURIED) ? 1 : 0, 0.18F);
            return;
        }
        if (!isAlive()) return;
        if (regrowth > 0 && --regrowth == 0) entityData.set(BARB, true);
        if (hint > 0) --hint;
        if (alert > 0) --alert;
        if (isNoAi() || (tickCount + getId()) % 8 != 0) return;
        boolean hide = onGround() && OssuarySea.isSeabed(level().getBlockState(blockPosition().below()))
                && (alert > 0 || level().getNearestPlayer(getX(), getY(), getZ(), 5,
                e -> e instanceof Player p && !p.isSpectator() && !p.isShiftKeyDown() && !p.isHolding(Items.COD)
                        && hasLineOfSight(p)) != null);
        if (hide != entityData.get(BURIED)) {
            entityData.set(BURIED, hide);
            playSound(SoundEvents.SAND_PLACE, 0.7F, hide ? 0.82F : 1.18F);
        }
    }

    @Override public boolean hurt(DamageSource source, float amount) {
        if (entityData.get(BURIED) && source.is(DamageTypeTags.IS_PROJECTILE)
                && !source.is(DamageTypeTags.BYPASSES_ARMOR)) amount *= 0.25F;
        if (!super.hurt(source, amount)) return false;
        alert = 65;
        return true;
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SpineGrowth", regrowth);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        regrowth = Mth.clamp(tag.getInt("SpineGrowth"), 0, MOULT);
        entityData.set(BARB, regrowth == 0);
    }
}
