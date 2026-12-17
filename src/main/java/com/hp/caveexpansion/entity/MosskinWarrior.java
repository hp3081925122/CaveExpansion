package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.StarvineSilver;
import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class MosskinWarrior extends ForestMerchant {
    public static final int IDLE = 0, SLASH = 1, THROW = 2, BLOCK = 3, PARRY = 4, BOW = 5, THRUST = 6;
    public static final int STRIKE_AT = 7, RELEASE_AT = 11;
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(MosskinWarrior.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(MosskinWarrior.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Boolean> DEFEATED = SynchedEntityData.defineId(MosskinWarrior.class, EntityDataSerializers.BOOLEAN);
    private static final TagKey<Structure> NESTS = TagKey.create(Registries.STRUCTURE,
            Identifier.fromNamespaceAndPath(MOD_ID, "on_broodmother_maps"));
    private boolean configured, nextThrust;
    private int nextAttack, nextBlock, nextThrow, unseen;
    private long stockDay = -1, retryAt;

    public MosskinWarrior(EntityType<? extends MosskinWarrior> type, Level level) {
        super(type, level);
        setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 54).add(Attributes.ATTACK_DAMAGE, 6)
                .add(Attributes.ARMOR, 7).add(Attributes.MOVEMENT_SPEED, 0.29)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.25).add(Attributes.FOLLOW_RANGE, 24);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder data) {
        super.defineSynchedData(data);
        data.define(ACTION, IDLE);
        data.define(START, 0L);
        data.define(DEFEATED, false);
    }

    @Override
    public void onAddedToLevel() {
        super.onAddedToLevel();
        if (level().isClientSide() || configured) return;
        float fraction = getHealth() / getMaxHealth();
        getAttribute(Attributes.MAX_HEALTH).setBaseValue(WarriorConfig.HEALTH.get());
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(WarriorConfig.ATTACK.get());
        setHealth(fraction * getMaxHealth());
        configured = true;
    }

    public void setPost(BlockPos post) { setHomeTo(post.immutable(), 10); }
    public boolean defeated() { return entityData.get(DEFEATED); }
    public int action() { return entityData.get(ACTION); }
    public float elapsed(float partial) { return level().getGameTime() - entityData.get(START) + partial; }

    private void begin(int action) {
        entityData.set(START, level().getGameTime());
        entityData.set(ACTION, action);
        getNavigation().stop();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new DuelGoal());
        goalSelector.addGoal(2, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(2, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 9));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
    }

    private boolean opponent(LivingEntity target) {
        return !defeated() && target instanceof Player player && player.isAlive() && !player.isSpectator()
                && !player.isCreative() && player.level() == level() && canAttack(player)
                && distanceToSqr(player) < 24 * 24
                && (!hasHome() || getHomePosition().closerToCenterThan(player.position(), 22));
    }

    private void challenge(Player player) {
        if (getTarget() != null || !opponent(player)) return;
        if (!hasHome()) setPost(blockPosition());
        setTarget(player);
        nextAttack = tickCount + 12;
        nextBlock = tickCount + 24;
        player.sendOverlayMessage(Component.translatable("message.caveexpansion.warrior.challenge"));
    }

    private boolean inFront(Vec3 origin) {
        return inFront(origin, 0.42);
    }

    private boolean inFront(Vec3 origin, double cone) {
        Vec3 delta = origin.subtract(position());
        return delta.dot(calculateViewVector(0, yBodyRot)) > delta.horizontalDistance() * cone;
    }

    @Override
    public boolean hurtServer(ServerLevel level, DamageSource source, float amount) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) return super.hurtServer(level, source, amount);
        if (defeated()) return false;
        if (amount > 0 && source.getEntity() instanceof Player player) {
            challenge(player);
            Vec3 origin = source.getSourcePosition();
            if (action() == BLOCK && !source.is(DamageTypeTags.BYPASSES_SHIELD) && origin != null && inFront(origin)) {
                playSound(SoundEvents.SHIELD_BLOCK.value(), 0.9F, 1.08F);
                if (elapsed(0) < 8 && source.getDirectEntity() == player && opponent(player)) {
                    begin(PARRY);
                    nextThrust = true;
                    nextAttack = Math.min(nextAttack, tickCount + 11);
                    player.stopUsingItem();
                    player.addEffect(new MobEffectInstance(ParryStun.STUN, WarriorConfig.STUN.get()), this);
                    playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1.0F, 1.55F);
                    playSound(SoundEvents.ANVIL_PLACE, 0.25F, 1.75F);
                }
                return false;
            }
        }
        return super.hurtServer(level, source, amount);
    }

    @Override
    public void die(DamageSource source) {
        if (source.is(DamageTypes.GENERIC_KILL) || source.is(DamageTypes.FELL_OUT_OF_WORLD)) {
            super.die(source);
            return;
        }
        // 只在原版完成护甲、吸收和不死图腾判定后认输，原实体留在场内，不触发掉落。
        setHealth(getMaxHealth());
        clearFire();
        setTarget(null);
        setLastHurtByMob(null);
        setAggressive(false);
        if (defeated()) return;
        entityData.set(DEFEATED, true);
        begin(BOW);
        playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, 0.9F);
        if (source.getEntity() instanceof Player player) {
            player.sendOverlayMessage(Component.translatable("message.caveexpansion.warrior.yield"));
        }
    }

    @Override
    protected void customServerAiStep(ServerLevel level) {
        super.customServerAiStep(level);
        if (action() == BOW && elapsed(0) >= 30) begin(IDLE);
        if (getTarget() != null && !opponent(getTarget())) setTarget(null);
        if (getTarget() == null && !isTrading() && hasHome() && action() == IDLE && tickCount % 30 == 0) {
            var post = getHomePosition();
            if (!post.closerToCenterThan(position(), 1.8)) getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.9);
        }
    }

    private final class DuelGoal extends Goal {
        DuelGoal() { setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK)); }
        @Override public boolean canUse() { return opponent(getTarget()); }
        @Override public boolean requiresUpdateEveryTick() { return true; }
        @Override public void start() { setAggressive(true); unseen = 0; }
        @Override public void stop() {
            setAggressive(false);
            setTarget(null);
            if (!defeated()) begin(IDLE);
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (!opponent(target)) return;
            boolean visible = hasLineOfSight(target);
            if (visible) unseen = 0;
            else if (++unseen > 100) { setTarget(null); return; }
            int state = action();
            int time = (int)elapsed(0);
            double distance = distanceToSqr(target);
            getLookControl().setLookAt(target, 40, 35);
            if (state == IDLE
                    || (state == SLASH || state == THRUST) && time < STRIKE_AT - 2
                    || state == THROW && time < RELEASE_AT - 2) {
                float yaw = (float) Mth.atan2(getX() - target.getX(), target.getZ() - getZ()) * Mth.RAD_TO_DEG;
                setYRot(yaw);
                setYBodyRot(yaw);
            }
            if (state == SLASH || state == THRUST) {
                boolean thrust = state == THRUST;
                if (time == STRIKE_AT - 2 && onGround()) {
                    Vec3 step = calculateViewVector(0, yBodyRot).scale(thrust ? 0.21 : 0.14);
                    push(step.x, 0, step.z);
                }
                if (time == STRIKE_AT) {
                    if (thrust) {
                        playSound(SoundEvents.TRIDENT_THROW.value(), 0.85F, 1.32F);
                        playSound(SoundEvents.PLAYER_ATTACK_CRIT, 0.72F, 1.16F);
                    } else {
                        playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.0F, 0.94F);
                        playSound(SoundEvents.TRIDENT_THROW.value(), 0.45F, 1.46F);
                    }
                    double reach = thrust ? 3.55 : 3.35;
                    if (level() instanceof ServerLevel server && visible && distance <= reach * reach
                            && inFront(target.position(), thrust ? 0.60 : 0.42)) {
                        target.hurtServer(server, damageSources().mobAttack(MosskinWarrior.this),
                                (float)(getAttributeValue(Attributes.ATTACK_DAMAGE) * WarriorConfig.SLASH.get()));
                    }
                }
                if (time >= 17) begin(IDLE);
            } else if (state == THROW) {
                if (time == RELEASE_AT && visible) {
                    var spear = new WarriorSpear(MosskinWarrior.this,
                            (float)(getAttributeValue(Attributes.ATTACK_DAMAGE) * WarriorConfig.THROW.get()));
                    double dx = target.getX() - getX(), dz = target.getZ() - getZ();
                    spear.shoot(dx, target.getY(0.48) - spear.getY() + (dx * dx + dz * dz) * 0.006, dz, 1.72F, 0.45F);
                    level().addFreshEntity(spear);
                    playSound(SoundEvents.TRIDENT_THROW.value(), 0.95F, 1.22F);
                } else if (time == 18) {
                    playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.55F, 1.32F);
                }
                if (time >= 24) begin(IDLE);
            } else if (state == BLOCK || state == PARRY) {
                if (time >= (state == BLOCK ? 22 : 11)) begin(IDLE);
            } else if (visible && distance <= 16 && tickCount >= nextBlock) {
                begin(BLOCK);
                nextBlock = tickCount + 78;
                playSound(SoundEvents.COPPER_GRATE_STEP, 0.85F, 1.4F);
            } else if (visible && distance <= 10.2 && tickCount >= nextAttack) {
                boolean useThrust = distance > 5.8 || nextThrust;
                nextThrust = !useThrust;
                begin(useThrust ? THRUST : SLASH);
                playSound(useThrust ? SoundEvents.ARMOR_EQUIP_CHAIN.value() : SoundEvents.ARMOR_EQUIP_IRON.value(), 0.55F, 1.36F);
                nextAttack = tickCount + 28;
            } else if (visible && distance >= 25 && tickCount >= nextThrow && tickCount >= nextAttack) {
                begin(THROW);
                playSound(SoundEvents.ARMOR_EQUIP_LEATHER.value(), 0.6F, 1.18F);
                nextThrow = tickCount + 70;
                nextAttack = tickCount + 34;
            } else if (!visible || distance > 5) {
                if (tickCount % 6 == 0 && isWithinHome()) getNavigation().moveTo(target, 1.06);
            } else getNavigation().stop();
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || player.isSpectator() || isTrading()) return InteractionResult.PASS;
        if (level() instanceof ServerLevel server) {
            if (!defeated()) {
                if (!opponent(player)) {
                    player.sendOverlayMessage(Component.translatable("message.caveexpansion.warrior.requirements"));
                } else if (getTarget() == null) {
                    challenge(player);
                }
            } else {
                var sales = getOffers();
                if (sales.isEmpty() && server.dimension() == Level.OVERWORLD && server.getGameTime() >= retryAt) {
                    retryAt = server.getGameTime() + 1200;
                    var nest = server.findNearestMapStructure(NESTS, blockPosition(), 16, false);
                    if (nest != null) {
                        ItemStack map = MapItem.create(server, nest.getX(), nest.getZ(), (byte)2, true, true);
                        MapItem.renderBiomePreviewMap(server, map);
                        MapItemSavedData.addTargetDecoration(map, nest, MOD_ID + ":giant_insect_nest", MapDecorationTypes.RED_X);
                        map.set(DataComponents.ITEM_NAME, Component.translatable("item.caveexpansion.broodmother_map"));
                        map.set(DataComponents.LORE, ItemLore.EMPTY.withLineAdded(Component.translatable("item.caveexpansion.broodmother_map.hint")));
                        sales.add(new MerchantOffer(new ItemCost(StarvineSilver.INGOT.get(), WarriorConfig.PRICE.get()), map, 8, 0, 0));
                    }
                }
                if (sales.isEmpty()) {
                    player.sendOverlayMessage(Component.translatable("message.caveexpansion.warrior.no_map"));
                } else {
                    long day = server.getOverworldClockTime() / 24000;
                    if (day != stockDay) { sales.forEach(MerchantOffer::resetUses); stockDay = day; }
                    setTradingPlayer(player);
                    openTradingScreen(player, getDisplayName(), 1);
                    if (!(player.containerMenu instanceof MerchantMenu)) stopTrading();
                }
            }
        }
        return InteractionResult.SUCCESS;
    }

    @Override protected void updateTrades(ServerLevel level) {}
    @Override protected void rewardTradeXp(MerchantOffer offer) {}
    @Override public boolean canRestock() { return true; }
    @Override public boolean showProgressBar() { return false; }
    @Override public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) { return null; }
    @Override protected SoundEvent getDeathSound() { return null; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.RABBIT_HURT; }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putBoolean("Defeated", defeated());
        output.putBoolean("WarriorConfigured", configured);
        if (hasHome()) output.putLong("WarriorPost", getHomePosition().asLong());
        output.putLong("MapStockDay", stockDay);
        output.putLong("MapRetry", retryAt);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        entityData.set(DEFEATED, input.getBooleanOr("Defeated", false));
        configured = input.getBooleanOr("WarriorConfigured", false);
        input.getLong("WarriorPost").ifPresent(pos -> setPost(BlockPos.of(pos)));
        stockDay = input.getLongOr("MapStockDay", -1L);
        retryAt = input.getLongOr("MapRetry", 0L);
    }
}
