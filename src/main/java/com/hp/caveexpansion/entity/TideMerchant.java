package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import com.hp.caveexpansion.SeaChart;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;

public final class TideMerchant extends ForestMerchant {
    public enum Job {
        SALTER("salter"), SMITH("smith"), COOK("cook"), FISHER("fisher"), PEARLER("pearler"),
        CARTOGRAPHER("cartographer"), PEDDLER("peddler"), KEEPER("keeper"), DIVER("diver"), SURVIVOR("survivor");

        private static final Job[] ALL = values();
        private static final List<Job> HARBOR = List.of(SALTER, SMITH, COOK, FISHER, PEARLER, CARTOGRAPHER, PEDDLER);
        final String id;

        Job(String id) { this.id = id; }
    }

    private static final EntityDataAccessor<Integer> WORK = SynchedEntityData.defineId(TideMerchant.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> BOUND = SynchedEntityData.defineId(TideMerchant.class, EntityDataSerializers.BOOLEAN);
    private static final byte WAVE = 65;
    private BlockPos home, cellDoor;
    private long stockDay = -1;
    private int waving;
    private boolean rescued;

    TideMerchant(EntityType<? extends TideMerchant> type, Level level, Job job) {
        super(type, level);
        entityData.set(WORK, (job == null ? Job.HARBOR.get(random.nextInt(Job.HARBOR.size())) : job).ordinal());
    }

    static AttributeSupplier.Builder attributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 32)
                .add(Attributes.MOVEMENT_SPEED, 0.28).add(Attributes.FOLLOW_RANGE, 20);
    }

    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(WORK, 0);
        data.define(BOUND, false);
    }

    public Job job() { return Job.ALL[entityData.get(WORK)]; }
    public boolean bound() { return entityData.get(BOUND); }
    public int waving() { return waving; }

    public void station(String role, BlockPos pos, BlockPos door) {
        home = pos.immutable();
        cellDoor = door;
        entityData.set(BOUND, door != null);
        if (Job.HARBOR.contains(job())) {
            for (Job candidate : Job.HARBOR) {
                if (candidate.id.equals(role)) entityData.set(WORK, candidate.ordinal());
            }
        }
        restrictTo(home, bound() ? 1 : 5);
        offers = null;
    }

    @Override protected Component getTypeName() {
        if (bound()) return Component.translatable("entity.caveexpansion.castaway.captive");
        if (Job.HARBOR.contains(job())) return Component.translatable("entity.caveexpansion.saltfarer." + job().id);
        return super.getTypeName();
    }

    @Override protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(1, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(2, new AvoidEntityGoal<>(this, Mob.class, 6, 1, 1.25, e -> !bound() && e instanceof Enemy));
        goalSelector.addGoal(3, new MoveTowardsRestrictionGoal(this, 1));
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(5, new RandomLookAroundGoal(this));
    }

    @Override protected void customServerAiStep() {
        super.customServerAiStep();
        if (home != null && tickCount % 40 == 0 && !isTrading() && getNavigation().isDone()
                && !home.closerToCenterThan(position(), 1.35)) {
            getNavigation().moveTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5, 0.85);
        }
    }

    @Override public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isBaby() || isTrading() || player.isSpectator()) return InteractionResult.PASS;
        if (level() instanceof ServerLevel server) {
            if (cellDoor != null) {
                rescue(player, server);
            } else if (player.isShiftKeyDown()) {
                var clue = job() == Job.KEEPER
                        ? Component.translatable("message.caveexpansion.port." + (OssuarySea.highTide(server) ? "ebb" : "flood"),
                                OssuarySea.secondsToTurn(server))
                        : Component.translatable("message.caveexpansion.port." + job().id);
                player.displayClientMessage(clue, true);
                server.broadcastEntityEvent(this, WAVE);
            } else {
                long day = Math.floorDiv(server.getDayTime(), 24000L);
                if (stockDay != day) {
                    if (stockDay != -1 && job() == Job.CARTOGRAPHER) offers = null;
                    getOffers().forEach(MerchantOffer::resetUses);
                    stockDay = day;
                }
                setTradingPlayer(player);
                openTradingScreen(player, getDisplayName(), 1);
                if (!(player.containerMenu instanceof MerchantMenu)) setTradingPlayer(null);
            }
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    private void rescue(Player player, ServerLevel server) {
        var state = server.getBlockState(cellDoor);
        if (state.getBlock() instanceof DoorBlock door && !door.isOpen(state)) {
            player.displayClientMessage(Component.translatable("message.caveexpansion.port.cell"), true);
            return;
        }
        // 先移除牢门记录，救援奖励和新货单只发一次。
        cellDoor = null;
        entityData.set(BOUND, false);
        rescued = true;
        offers = null;
        home = blockPosition();
        restrictTo(home, 5);
        server.broadcastEntityEvent(this, WAVE);
        playCelebrateSound();
        ItemStack gift = SeaChart.roll("tide_vault");
        if (!player.addItem(gift)) {
            var drop = player.drop(gift, false);
            if (drop != null) {
                drop.setNoPickUpDelay();
                drop.setTarget(player.getUUID());
            }
        }
        player.displayClientMessage(Component.translatable("message.caveexpansion.port.freed"), false);
    }

    @Override protected void updateTrades() {
        HarborTrades.stock(this, rescued);
    }

    @Override public boolean showProgressBar() { return false; }
    @Override public boolean canRestock() { return true; }

    @Override protected void rewardTradeXp(MerchantOffer offer) {
        level().broadcastEntityEvent(this, WAVE);
    }

    @Override public void handleEntityEvent(byte event) {
        if (event == WAVE) waving = 20;
        else super.handleEntityEvent(event);
    }

    @Override public void tick() {
        super.tick();
        if (waving > 0) waving--;
    }

    @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) { return null; }

    @Override public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("SeafarerTrade", job().id);
        tag.putLong("PortStockDay", stockDay);
        if (home != null) tag.putLong("PortStall", home.asLong());
        if (cellDoor != null) tag.putLong("CellDoor", cellDoor.asLong());
        if (rescued) tag.putBoolean("Rescued", true);
    }

    @Override public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (Job.HARBOR.contains(job())) {
            String role = tag.getString("SeafarerTrade");
            for (Job candidate : Job.HARBOR) if (candidate.id.equals(role)) entityData.set(WORK, candidate.ordinal());
        }
        if (tag.contains("PortStockDay")) stockDay = tag.getLong("PortStockDay");
        rescued = tag.getBoolean("Rescued");
        cellDoor = !rescued && tag.contains("CellDoor") ? BlockPos.of(tag.getLong("CellDoor")) : null;
        entityData.set(BOUND, cellDoor != null);
        if (tag.contains("PortStall")) {
            home = BlockPos.of(tag.getLong("PortStall"));
            restrictTo(home, bound() ? 1 : 5);
        }
    }
}
