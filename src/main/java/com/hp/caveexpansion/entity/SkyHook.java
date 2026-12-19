package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import com.hp.caveexpansion.SeaHarvest;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.tags.ItemTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemFishedEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

public final class SkyHook extends FishingHook {
    private static final ResourceKey<LootTable> CATCH = ResourceKey.create(Registries.LOOT_TABLE,
            ResourceLocation.fromNamespaceAndPath(MOD_ID, "gameplay/sky_fishing"));
    private static final EntityDataAccessor<Boolean> OFFHAND = SynchedEntityData.defineId(SkyHook.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Long> CAST = SynchedEntityData.defineId(SkyHook.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Long> BITE = SynchedEntityData.defineId(SkyHook.class, EntityDataSerializers.LONG);
    public static final int WINDOW = 28;
    private ItemStack original;
    private int lure, luck;

    SkyHook(EntityType<? extends SkyHook> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    SkyHook(ServerLevel level, Player angler, InteractionHand hand, ItemStack rod, Vec3 point) {
        this(TideLife.HOOK.get(), level);
        original = rod;
        setPos(point);
        entityData.set(OFFHAND, hand == InteractionHand.OFF_HAND);
        entityData.set(CAST, level.getGameTime());
        luck = EnchantmentHelper.getFishingLuckBonus(level, rod, angler);
        lure = Mth.clamp((int)(EnchantmentHelper.getFishingTimeReduction(level, rod, angler) * 6), 0, 110);
        nextBite();
        setOwner(angler);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(OFFHAND, false);
        data.define(CAST, 0L);
        data.define(BITE, 0L);
    }

    public InteractionHand hand() { return entityData.get(OFFHAND) ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND; }
    public float age(float partial) { return level().getGameTime() - entityData.get(CAST) + partial; }
    public float bite(float partial) { return level().getGameTime() - entityData.get(BITE) + partial; }

    private void nextBite() {
        int delay = Math.max(48, 118 + random.nextInt(98) - lure);
        entityData.set(BITE, level().getGameTime() + delay);
    }

    private boolean ready(Player player) {
        return isAlive() && player.isAlive() && !player.isSpectator() && player.level() == level()
                && player.fishing == this && player.getItemInHand(hand()) == original
                && !original.isEmpty() && original.is(SeaHarvest.ROD.get()) && player.distanceToSqr(this) <= 18 * 18;
    }

    private boolean clear(Player player) {
        return level().getBiome(player.blockPosition()).is(OSSUARY_SEA) && level().isEmptyBlock(blockPosition())
                && level().clip(new ClipContext(player.getEyePosition(), position(),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }

    @Override public void tick() {
        // 浮漂悬在空中，保留实体通用处理，不进入水面浮力、挂钩和落地流程。
        baseTick();
        if (!(level() instanceof ServerLevel level)) return;
        if (!(getPlayerOwner() instanceof ServerPlayer player) || !ready(player)) {
            discard();
            return;
        }
        boolean ebb = !OssuarySea.highTide(level);
        if (ebb || tickCount % 10 == 0 && !clear(player)) {
            player.displayClientMessage(Component.translatable(ebb
                    ? "message.caveexpansion.sky_hook.ebb" : "message.caveexpansion.sky_hook.room"), true);
            discard();
            return;
        }
        int t = (int)bite(0);
        if (t == -22) {
            playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 0.75F, 1.58F);
        } else if (t == 0) {
            playSound(SoundEvents.FISHING_BOBBER_SPLASH, 1, 1.33F);
            level.sendParticles(ParticleTypes.GLOW, getX(), getY(), getZ(), 13, 0.24, 0.3, 0.24, 0.07);
            player.displayClientMessage(Component.translatable("message.caveexpansion.sky_hook.pull"), true);
        } else if (t >= WINDOW) {
            player.displayClientMessage(Component.translatable("message.caveexpansion.sky_hook.missed"), true);
            nextBite();
        }
    }

    @Override public boolean isOpenWaterFishing() { return false; }

    @Override public int retrieve(ItemStack rod) {
        if (!(level() instanceof ServerLevel server)) return 0;
        try {
            if (!(getPlayerOwner() instanceof ServerPlayer player) || !ready(player)
                    || rod != original || !OssuarySea.highTide(server) || !clear(player)) return 0;
            if (bite(0) < 0 || bite(0) >= WINDOW) {
                player.displayClientMessage(Component.translatable("message.caveexpansion.sky_hook.early"), true);
                return 0;
            }
            var params = new LootParams.Builder(server)
                    .withParameter(LootContextParams.ORIGIN, position())
                    .withParameter(LootContextParams.THIS_ENTITY, this)
                    .withParameter(LootContextParams.ATTACKING_ENTITY, player)
                    .withParameter(LootContextParams.TOOL, rod)
                    .withLuck(luck + player.getLuck()).create(LootContextParamSets.FISHING);
            var catches = server.getServer().reloadableRegistries().getLootTable(CATCH).getRandomItems(params);
            var event = new ItemFishedEvent(catches, 1, this);
            NeoForge.EVENT_BUS.post(event);
            if (event.isCanceled()) return event.getRodDamage();
            CriteriaTriggers.FISHING_ROD_HOOKED.trigger(player, rod, this, event.getDrops());
            for (var found : event.getDrops()) {
                if (found.isEmpty()) continue;
                var item = new ItemEntity(server, getX(), getY(), getZ(), found);
                var back = player.getEyePosition().subtract(position());
                item.setDeltaMovement(back.scale(0.105).add(0, 0.13, 0));
                item.setTarget(player.getUUID());
                server.addFreshEntity(item);
                if (found.is(ItemTags.FISHES)) player.awardStat(Stats.FISH_CAUGHT, 1);
            }
            if (!event.getDrops().isEmpty()) {
                server.addFreshEntity(new ExperienceOrb(server, player.getX(), player.getY() + 0.5, player.getZ(), random.nextInt(4) + 1));
                player.displayClientMessage(event.getDrops().getFirst().getHoverName(), true);
            }
            return event.getRodDamage();
        } finally {
            discard();
        }
    }
}
