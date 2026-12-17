package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.MosskinTradeSite;
import java.util.Comparator;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

public final class Mosskin extends PathfinderMob implements Merchant {
    public enum Craft {
        FORAGER("forager"), WEAVER("weaver"), LAPIDARY("lapidary"), MINER("miner"), HERDER("herder"), FISHER("fisher");

        public final String id;

        Craft(String id) {
            this.id = id;
        }

        public static Craft byId(String id) {
            for (Craft craft : CRAFTS) if (craft.id.equals(id)) return craft;
            return FORAGER;
        }
    }

    private static final Craft[] CRAFTS = Craft.values();
    private static final EntityDataAccessor<Integer> CRAFT = SynchedEntityData.defineId(Mosskin.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<ItemStack> WORK_ITEM = SynchedEntityData.defineId(Mosskin.class, EntityDataSerializers.ITEM_STACK);
    private static final byte WORK_EVENT = 73;
    private RanchStock ranch;
    private BlockPos fruitRack;
    private BlockPos fishingSpot;
    private int working;
    private static final byte GREETING_EVENT = 72;
    private static final int CARE_RANGE = 8;
    static final int CARE_COOLDOWN = 100;
    private Player customer;
    private MosskinTradeSite tradeSite;
    private MerchantOffers offers;
    private long stockDay = -1;
    private long nextGuardCheck;
    private int greeting;

    public Mosskin(EntityType<? extends Mosskin> type, Level level) {
        super(type, level);
        // 牧养人必须绑定自己的货桶，普通刷怪蛋不生成没有牧场的商人。
        if (!level.isClientSide()) entityData.set(CRAFT, random.nextInt(Craft.HERDER.ordinal()));
        tradeSite = MosskinTradeSite.defaultFor(craft());
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 22)
                .add(Attributes.MOVEMENT_SPEED, 0.245).add(Attributes.FOLLOW_RANGE, 18);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(CRAFT, 0);
        data.define(WORK_ITEM, ItemStack.EMPTY);
    }

    public Craft craft() {
        return CRAFTS[entityData.get(CRAFT)];
    }

    public void settle(BlockPos home, Craft craft, MosskinTradeSite site) {
        setHomeTo(home.immutable(), 11);
        entityData.set(CRAFT, craft.ordinal());
        tradeSite = site;
        ranch = null;
        offers = null;
    }

    public void bindRanch(BlockPos store, BlockPos rack) {
        ranch = new RanchStock(this, store, tradeSite.ranchQuota());
        fruitRack = rack.immutable();
        setHomeTo(store.immutable(), 15);
        offers = null;
    }

    RanchStock ranch() { return ranch; }
    public void bindPier(BlockPos pos) {
        fishingSpot = pos.immutable();
        setHomeTo(getHomePosition(), 7);
    }

    public void chooseGoods(RandomSource random) {
        // 商队在生成时选货，其余居民首次需要货单时选货。补货和读档沿用已有交易。
        if (offers == null && craft() != Craft.HERDER) {
            offers = tradeSite.createOffers(craft(), registryAccess(), random);
        }
    }

    BlockPos fruitRack() { return fruitRack; }
    boolean trading() { return customer != null; }
    public int workTicks() { return working; }
    public ItemStack workItem() {
        var tool = entityData.get(WORK_ITEM);
        return tool.isEmpty() ? getMainHandItem() : tool;
    }

    void workWith(ItemStack tool) {
        entityData.set(WORK_ITEM, tool);
        if (!tool.isEmpty()) level().broadcastEntityEvent(this, WORK_EVENT);
    }

    @Override
    protected Component getTypeName() {
        return Component.translatable("entity.caveexpansion.mosskin." + craft().id);
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new PanicGoal(this, 1.32));
        goalSelector.addGoal(2, new BarterGoal());
        goalSelector.addGoal(3, new AvoidEntityGoal<>(this, Mob.class, 7, 1.05, 1.28, e -> e instanceof Enemy));
        goalSelector.addGoal(4, new MoveTowardsRestrictionGoal(this, 1.0));
        goalSelector.addGoal(5, new RanchGoal(this));
        goalSelector.addGoal(5, new FishingGoal());
        goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.78));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(7, new LookAtPlayerGoal(this, Mosskin.class, 5));
        goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    protected void customServerAiStep(ServerLevel server) {
        super.customServerAiStep(server);
        if (customer != null) return;
        long now = server.getGameTime();
        if (now < nextGuardCheck) return;
        // 居民错开检查，只支援附近看得见的守卫，不改变交易、避敌和返家寻路。
        nextGuardCheck = now + 20 + random.nextInt(10);
        var guard = server.getEntitiesOfClass(StarsilverGuard.class, getBoundingBox().inflate(CARE_RANGE),
                        g -> g.needsMosskinCare() && distanceToSqr(g) <= CARE_RANGE * CARE_RANGE
                                && getSensing().hasLineOfSight(g))
                .stream().min(Comparator.comparingDouble(g -> g.getHealth() / g.getMaxHealth())).orElse(null);
        if (guard == null) return;
        nextGuardCheck = now + CARE_COOLDOWN;
        if (!guard.receiveMosskinCare()) return;
        getLookControl().setLookAt(guard, 30, 30);
        server.broadcastEntityEvent(this, GREETING_EVENT);
        server.sendParticles(ParticleTypes.HAPPY_VILLAGER, guard.getX(), guard.getY(0.7), guard.getZ(),
                6, 0.35, 0.4, 0.35, 0.02);
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (!super.hurtServer(level, source, amount)) return false;
        setTradingPlayer(null);
        if (source.getEntity() instanceof LivingEntity attacker) {
            // 仅在受伤时向附近的守卫求助，不让每个居民逐刻搜索整个村庄。
            for (var guard : level.getEntitiesOfClass(StarsilverGuard.class, getBoundingBox().inflate(32, 8, 32))) {
                if (guard.isAlive() && guard.canAttack(attacker)) guard.setLastHurtByMob(attacker);
            }
        }
        return true;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || customer != null || player.isSpectator()) return InteractionResult.PASS;
        if (!level().isClientSide()) {
            long day = level().getOverworldClockTime() / 24000;
            if (craft() == Craft.HERDER) {
                if (ranch == null || (offers = ranch.open()).isEmpty()) {
                    player.sendOverlayMessage(Component.translatable("message.caveexpansion.herder.missing_store"));
                    return InteractionResult.CONSUME;
                }
            } else if (day != stockDay) {
                for (var offer : getOffers()) {
                    if (craft() != Craft.FISHER || !isCatch(offer)) offer.resetUses();
                }
                stockDay = day;
            }
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
            if (!(player.containerMenu instanceof MerchantMenu)) setTradingPlayer(null);
        }
        return InteractionResult.SUCCESS;
    }

    @Override
    public MerchantOffers getOffers() {
        if (craft() == Craft.HERDER && offers == null) return new MerchantOffers();
        if (offers == null) chooseGoods(random);
        return offers;
    }

    @Override
    public void notifyTrade(MerchantOffer offer) {
        if (ranch != null) ranch.sold(offer);
        offer.increaseUses();
        level().broadcastEntityEvent(this, GREETING_EVENT);
    }

    @Override
    public void handleEntityEvent(byte event) {
        if (event == GREETING_EVENT) greeting = 16;
        else if (event == WORK_EVENT) working = 20;
        else super.handleEntityEvent(event);
    }

    @Override
    public void tick() {
        super.tick();
        if (greeting > 0) greeting--;
        if (working > 0) working--;
        if (customer != null && (!customer.isAlive() || customer.level() != level()
                || !(customer.containerMenu instanceof MerchantMenu) || distanceToSqr(customer) > 25)) {
            setTradingPlayer(null);
        }
    }

    public int greetingTicks() {
        return greeting;
    }

    @Override
    public void setTradingPlayer(Player player) {
        customer = player;
        if (player == null && ranch != null) {
            offers = null;
            ranch.close();
        }
    }

    @Override
    public Player getTradingPlayer() {
        return isAlive() && customer != null && (ranch == null || ranch.valid()) ? customer : null;
    }
    @Override public void overrideOffers(MerchantOffers offers) { this.offers = offers; }
    @Override public void notifyTradeUpdated(ItemStack stack) {}
    @Override public int getVillagerXp() { return 0; }
    @Override public void overrideXp(int xp) {}
    @Override public boolean showProgressBar() { return false; }
    @Override public boolean canRestock() { return craft() != Craft.HERDER; }
    @Override public boolean isClientSide() { return level().isClientSide(); }
    @Override public boolean stillValid(Player player) {
        return getTradingPlayer() == player && isAlive() && player.isWithinEntityInteractionRange(this, 4.0);
    }
    @Override public SoundEvent getNotifyTradeSound() { return SoundEvents.AMETHYST_BLOCK_CHIME; }
    @Override protected SoundEvent getAmbientSound() { return SoundEvents.FOX_SNIFF; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RABBIT_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RABBIT_DEATH; }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putString("Craft", craft().id);
        if (fishingSpot != null) output.putLong("FishingSpot", fishingSpot.asLong());
        output.putString("TradeSite", tradeSite.id);
        if (hasHome()) output.putLong("Home", getHomePosition().asLong());
        if (nextGuardCheck > level().getGameTime()) output.putLong("NextGuardCheck", nextGuardCheck);
        if (ranch != null) {
            output.putLong("RanchStore", ranch.pos.asLong());
            output.putLong("RanchRack", fruitRack.asLong());
        } else if (offers != null && craft() != Craft.HERDER) {
            output.putLong("StockDay", stockDay);
            output.store("Offers", MerchantOffers.CODEC, offers);
        }
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        input.getString("Craft").ifPresent(id -> entityData.set(CRAFT, Craft.byId(id).ordinal()));
        tradeSite = MosskinTradeSite.byId(input.getStringOr("TradeSite", ""), craft());
        input.getLong("Home").ifPresent(pos -> setHomeTo(BlockPos.of(pos), 11));
        input.getLong("FishingSpot").ifPresent(pos -> bindPier(BlockPos.of(pos)));
        nextGuardCheck = input.getLongOr("NextGuardCheck", 0L);
        if (craft() == Craft.HERDER) {
            var store = input.getLong("RanchStore");
            var rack = input.getLong("RanchRack");
            if (store.isPresent() && rack.isPresent()) {
                bindRanch(BlockPos.of(store.get()), BlockPos.of(rack.get()));
            }
        } else {
            var saved = input.read("Offers", MerchantOffers.CODEC);
            if (saved.isPresent()) {
                stockDay = input.getLongOr("StockDay", -1L);
                offers = saved.get();
            }
        }
    }

    private static boolean isCatch(MerchantOffer offer) {
        return offer.getResult().is(Items.COD) || offer.getResult().is(Items.SALMON);
    }

    private final class FishingGoal extends Goal {
        private int next, deadline, casting;
        private MerchantOffer catchOffer;

        FishingGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }

        private boolean fishable() {
            if (fishingSpot == null || !level().isLoaded(fishingSpot)) return false;
            var water = level().getBlockState(fishingSpot);
            return water.is(Blocks.WATER) && water.getFluidState().isSource()
                    && level().isEmptyBlock(fishingSpot.above());
        }

        @Override public boolean canUse() {
            if (fishingSpot == null || trading() || tickCount < next) return false;
            next = tickCount + 160;
            if (level().getOverworldClockTime() % 24000 >= 12000 || !fishable()) return false;
            for (var offer : getOffers()) {
                if (isCatch(offer) && offer.getUses() >= offer.getMaxUses()) {
                    catchOffer = offer;
                    return true;
                }
            }
            return false;
        }

        @Override public void start() {
            casting = 0;
            deadline = tickCount + 360;
        }

        @Override public boolean canContinueToUse() {
            return catchOffer != null && !trading() && tickCount < deadline && fishable();
        }

        @Override public boolean requiresUpdateEveryTick() { return true; }

        @Override public void tick() {
            if (!canContinueToUse()) return;
            var stand = getHomePosition();
            getLookControl().setLookAt(fishingSpot.getCenter());
            if (!stand.closerToCenterThan(position(), 1.6)) {
                if (casting > 0) workWith(ItemStack.EMPTY);
                casting = 0;
                if ((deadline - tickCount) % 20 == 0)
                    getNavigation().moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5, 0, 0.9);
                return;
            }
            getNavigation().stop();
            if (++casting == 1) workWith(new ItemStack(Items.FISHING_ROD));
            if (casting == 100) {
                catchOffer.resetUses();
                workWith(catchOffer.getResult().copy());
                next = tickCount + 1200;
            }
            if (casting >= 124) catchOffer = null;
        }

        @Override public void stop() {
            getNavigation().stop();
            catchOffer = null;
            workWith(ItemStack.EMPTY);
        }
    }

    private final class BarterGoal extends Goal {
        BarterGoal() {
            setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
        }

        @Override public boolean canUse() { return customer != null; }
        @Override public void start() { getNavigation().stop(); }

        @Override
        public void tick() {
            Player player = customer;
            if (player != null && player.isAlive()) getLookControl().setLookAt(player, 30, 30);
        }
    }
}
