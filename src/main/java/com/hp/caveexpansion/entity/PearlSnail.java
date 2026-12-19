package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import com.hp.caveexpansion.Saltworks;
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
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

public final class PearlSnail extends ShoreAnimal {
    private static final EntityDataAccessor<Byte> STAGE = SynchedEntityData.defineId(PearlSnail.class, EntityDataSerializers.BYTE);
    private static final int CULTURE = 1800;
    private int progress, hint;

    public PearlSnail(EntityType<? extends PearlSnail> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 14).add(Attributes.ARMOR, 7)
                .add(Attributes.MOVEMENT_SPEED, 0.12);
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(STAGE, (byte) 0);
    }

    @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob mate) {
        return TideLife.SNAIL.get().create(level);
    }

    @Override protected ItemLike food() { return Saltworks.LACE.get().asItem(); }
    public int stage() { return entityData.get(STAGE); }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (isBaby() || !held.is(Saltworks.NACRE.get()) && !(held.isEmpty() && stage() > 0)) {
            return super.mobInteract(player, hand);
        }
        if (!level().isClientSide && level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            if (progress >= CULTURE && held.isEmpty()) {
                progress = 0;
                spawnAtLocation(new ItemStack(OssuarySea.PEARL.get()), 0.7F);
                playSound(SoundEvents.BUBBLE_COLUMN_BUBBLE_POP, 1, 1.25F);
            } else if (progress == 0 && held.is(Saltworks.NACRE.get())) {
                if (!player.getAbilities().instabuild) held.shrink(1);
                progress = 1;
                setPersistenceRequired();
                playSound(SoundEvents.AMETHYST_CLUSTER_HIT, 0.8F, 1.25F);
            } else if (hint == 0) {
                player.displayClientMessage(Component.translatable(progress >= CULTURE ?
                        "message.caveexpansion.pearl_snail.collect" : "message.caveexpansion.pearl_snail.growing",
                        progress * 100 / CULTURE), true);
                hint = 30;
            }
            syncPearl();
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void syncPearl() {
        entityData.set(STAGE, (byte) (progress == 0 ? 0 : progress < CULTURE / 2 ? 1 : progress < CULTURE ? 2 : 3));
    }

    @Override public void tick() {
        super.tick();
        if (level().isClientSide || !isAlive()) return;
        if (hint > 0) --hint;
        if (progress <= 0 || progress >= CULTURE || tickCount % 20 != 0) return;
        boolean flood = OssuarySea.highTide(level()) && level().getBiome(blockPosition()).is(OSSUARY_SEA);
        progress = Math.min(CULTURE, progress + (flood ? 60 : 20));
        if (progress == CULTURE) playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 1.5F);
        syncPearl();
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("Cultivation", progress);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        progress = Mth.clamp(tag.getInt("Cultivation"), 0, CULTURE);
        syncPearl();
    }
}
