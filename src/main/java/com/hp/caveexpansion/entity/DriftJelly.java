package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.Saltworks;
import com.hp.caveexpansion.SeaHarvest;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;

public final class DriftJelly extends Pelagic {
    private static final EntityDataAccessor<Boolean> FULL = SynchedEntityData.defineId(DriftJelly.class, EntityDataSerializers.BOOLEAN);
    private static final int REFILL = 1800;
    private int recovery, recoil, hint;

    public DriftJelly(EntityType<? extends DriftJelly> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 8);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(FULL, true);
    }

    @Override Item lure() { return Saltworks.LACE.get().asItem(); }
    @Override double cruise() { return 0.051; }
    @Override float pulse() { return Mth.cos((tickCount + getId()) * Mth.PI / 22) * 0.09F; }
    public boolean charged() { return entityData.get(FULL); }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!stack.is(Items.GLASS_BOTTLE)) return super.mobInteract(player, hand);
        if (!level().isClientSide) {
            if (recovery == 0) {
                recovery = REFILL;
                entityData.set(FULL, false);
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(SeaHarvest.DEW.get())));
                playSound(SoundEvents.BOTTLE_FILL, 0.85F, 1.45F);
            } else if (hint == 0) {
                hint = 40;
                player.displayClientMessage(Component.translatable("message.caveexpansion.drift_jelly.empty", (recovery + 19) / 20), true);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        if (hint > 0) --hint;
        if (recovery > 0 && --recovery == 0) entityData.set(FULL, true);
        if (recoil > 0) --recoil;
        if (isNoAi() || recoil > 0 || tickCount % 3 != 0) return;
        // 只接住从伞盖上方落下的玩家。潜行、飞行或从侧面经过均不会被弹开。
        for (var player : level().getEntitiesOfClass(ServerPlayer.class, getBoundingBox().inflate(0.18, 0.9, 0.18))) {
            if (player.isSpectator() || player.isShiftKeyDown() || player.isPassenger() || player.isFallFlying()
                    || player.getAbilities().flying || player.getY() < getY() + 0.66 || player.getDeltaMovement().y >= -0.05) continue;
            player.resetFallDistance();
            var speed = player.getDeltaMovement();
            player.setDeltaMovement(speed.x, charged() ? 0.98 : 0.62, speed.z);
            player.hurtMarked = true;
            player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 90, 0, true, false, false));
            playSound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1, 0.82F);
            recoil = 15;
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Refill", recovery);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        recovery = Mth.clamp(tag.getInt("Refill"), 0, REFILL);
        entityData.set(FULL, recovery == 0);
    }
}
