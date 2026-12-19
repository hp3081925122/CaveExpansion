package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import com.hp.caveexpansion.SeaHarvest;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.phys.AABB;

import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

public final class HymnWhale extends Pelagic {
    private static final EntityDataAccessor<Boolean> SONG = SynchedEntityData.defineId(HymnWhale.class, EntityDataSerializers.BOOLEAN);
    private static final int INTERVAL = 6000;
    private int song, rest, hint, call = 60;
    private float melody, lastMelody;

    public HymnWhale(EntityType<? extends HymnWhale> type, Level level) {
        super(type, level);
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 80).add(Attributes.ARMOR, 6)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.86);
    }

    static boolean canDrift(EntityType<HymnWhale> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return reason != MobSpawnType.NATURAL || level instanceof ServerLevel server && OssuarySea.highTide(server)
                && openSea(type, level, reason, pos, random) && server.isAreaLoaded(pos, 5)
                && server.isEmptyBlock(pos.above(3)) && server.getEntitiesOfClass(HymnWhale.class, new AABB(pos).inflate(80)).isEmpty();
    }

    @Override protected void defineSynchedData() {
        super.defineSynchedData();
        entityData.define(SONG, false);
    }

    @Override public int getMaxSpawnClusterSize() { return 1; }
    @Override Item lure() { return OssuarySea.PEARL.get(); }
    @Override double cruise() { return 0.135; }
    @Override float pulse() { return Mth.sin(tickCount * Mth.PI / 50) * 0.052F; }
    @Override boolean resting() { return song > 0; }
    public boolean singing() { return entityData.get(SONG); }
    public float chant(float partial) { return Mth.lerp(partial, lastMelody, melody); }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var held = player.getItemInHand(hand);
        if (!held.is(lure())) return super.mobInteract(player, hand);
        if (!level().isClientSide && song == 0 && level().getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
            if (rest == 0) {
                if (!player.getAbilities().instabuild) held.shrink(1);
                song = 130;
                rest = INTERVAL;
                call = 680;
                entityData.set(SONG, true);
                playSound(ForestSounds.WHALE_SONG.get(), 2.1F, 1);
            } else if (hint == 0) {
                hint = 40;
                player.displayClientMessage(Component.translatable("message.caveexpansion.hymn_whale.rest", (rest + 19) / 20), true);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) {
            lastMelody = melody;
            melody = Mth.approach(melody, singing() ? 1 : 0, 0.05F);
            return;
        }
        if (!isAlive()) return;
        if (rest > 0) --rest;
        if (hint > 0) --hint;
        if (song > 0) {
            if (--song == 95) {
                var radius = getBoundingBox().inflate(27);
                for (var player : server.getEntitiesOfClass(ServerPlayer.class, radius, p -> !p.isSpectator())) {
                    player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 1800, 1));
                    player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 1800, 0));
                }
                for (var enemy : server.getEntitiesOfClass(Mob.class, radius, mob -> mob instanceof Enemy)) {
                    enemy.addEffect(new MobEffectInstance(MobEffects.GLOWING, 400, 0, false, false));
                }
            }
            if (song == 0) {
                if (server.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
                    spawnAtLocation(new ItemStack(SeaHarvest.TEAR.get()), 0.45F);
                }
                entityData.set(SONG, false);
            }
            return;
        }
        if (tickCount % 20 == 0 && getSpawnType() == MobSpawnType.NATURAL && !hasCustomName() && !isPersistenceRequired()
                && (!OssuarySea.highTide(server) || !server.getBiome(blockPosition()).is(OSSUARY_SEA))) {
            discard();
            return;
        }
        if (!isNoAi() && --call <= 0) {
            playSound(ForestSounds.WHALE_CALL.get(), 2.4F, 0.92F + random.nextFloat() * 0.12F);
            call = 550 + random.nextInt(500);
        }
    }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("SongLength", song);
        tag.putInt("Rest", rest);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        song = Mth.clamp(tag.getInt("SongLength"), 0, 130);
        rest = Mth.clamp(tag.getInt("Rest"), 0, INTERVAL);
        entityData.set(SONG, song > 0);
    }
}
