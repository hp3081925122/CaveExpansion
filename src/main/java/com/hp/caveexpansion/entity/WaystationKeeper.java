package com.hp.caveexpansion.entity;

import java.util.EnumSet;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;

public final class WaystationKeeper extends AbstractVillager implements RangedAttackMob {
    private BlockPos post;
    private long lastStockDay = -1;

    public WaystationKeeper(EntityType<? extends WaystationKeeper> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ForestMobs.PARASITIC_BOW.get()));
        setDropChance(EquipmentSlot.MAINHAND, 0);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes().add(Attributes.MAX_HEALTH, 40)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 18)
                .add(Attributes.ATTACK_DAMAGE, 5);
    }

    public void setPost(BlockPos pos) {
        post = pos.immutable();
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new GuardGoal());
        goalSelector.addGoal(2, new TradeWithPlayerGoal(this));
        goalSelector.addGoal(2, new LookAtTradingPlayerGoal(this));
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 7));
        goalSelector.addGoal(4, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Mob.class, true,
                mob -> mob instanceof Enemy && !isTrading()));
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        // 站长被推离柜台后才寻路回岗，避免在吊桥边随机游荡。
        if (post != null && tickCount % 40 == 0 && !isTrading() && getTarget() == null
                && getNavigation().isDone() && !post.closerToCenterThan(position(), 1.5)) {
            getNavigation().moveTo(post.getX() + 0.5, post.getY(), post.getZ() + 0.5, 0.85);
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (!isAlive() || isBaby() || isTrading() || getTarget() != null || isAggressive()) {
            return InteractionResult.PASS;
        }
        if (!level().isClientSide) {
            long day = level().getDayTime() / 24000;
            if (day != lastStockDay) {
                getOffers().forEach(MerchantOffer::resetUses);
                lastStockDay = day;
            }
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void updateTrades() {
        // 原版界面恰好有七行，所有商品首次交互即可查看。
        exchange(Items.BREAD, 4, Items.COAL, 6);
        exchange(Items.CARROT, 8, Items.RAW_COPPER, 5);
        exchange(Items.BAKED_POTATO, 8, Items.RAW_IRON, 3);
        exchange(Items.APPLE, 6, Items.LAPIS_LAZULI, 5);
        exchange(Items.COOKED_CHICKEN, 6, Items.REDSTONE, 8);
        exchange(Items.COOKED_BEEF, 8, Items.RAW_GOLD, 2);
        getOffers().add(new MerchantOffer(new ItemCost(Items.PUMPKIN_PIE, 16),
                Optional.of(new ItemCost(Items.GOLDEN_CARROT, 8)),
                new ItemStack(ForestMobs.PARASITIC_BOW.get()), 1, 0, 0));
    }

    private void exchange(Item food, int cost, Item mineral, int count) {
        getOffers().add(new MerchantOffer(new ItemCost(food, cost), new ItemStack(mineral, count), 8, 0, 0));
    }

    @Override
    public boolean showProgressBar() {
        return false;
    }

    @Override
    public boolean canRestock() {
        return true;
    }

    @Override
    protected void rewardTradeXp(MerchantOffer offer) {
        if (offer.shouldRewardExp()) {
            level().addFreshEntity(new ExperienceOrb(level(), getX(), getY() + 0.5, getZ(), 2));
        }
    }

    @Override
    public AgeableMob getBreedOffspring(ServerLevel level, AgeableMob other) {
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (post != null) tag.putLong("KeeperPost", post.asLong());
        tag.putLong("LastStockDay", lastStockDay);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.contains("KeeperPost")) post = BlockPos.of(tag.getLong("KeeperPost"));
        if (tag.contains("LastStockDay")) lastStockDay = tag.getLong("LastStockDay");
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        ItemStack bow = getMainHandItem();
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, getProjectile(bow), power, bow);
        arrow.setBaseDamage(getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.65 * power);
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double dy = target.getY(0.4) - arrow.getY();
        arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6F, 3);
        playSound(SoundEvents.ARROW_SHOOT, 0.85F, 1.0F);
        level().addFreshEntity(arrow);
    }

    // 守在工坊射击，不跟着目标跳下露台；失去视线就收弓。
    private final class GuardGoal extends Goal {
        private int cooldown;

        GuardGoal() {
            setFlags(EnumSet.of(Flag.LOOK, Flag.MOVE));
        }

        @Override
        public boolean canUse() {
            return getTarget() != null && getTarget().isAlive() && getMainHandItem().is(ForestMobs.PARASITIC_BOW.get());
        }

        @Override
        public boolean requiresUpdateEveryTick() {
            return true;
        }

        @Override
        public void start() {
            stopTrading();
            getNavigation().stop();
            setAggressive(true);
        }

        @Override
        public void stop() {
            stopUsingItem();
            setAggressive(false);
            cooldown = 0;
        }

        @Override
        public void tick() {
            LivingEntity target = getTarget();
            if (target == null) return;
            getLookControl().setLookAt(target, 30, 30);
            if (cooldown > 0) cooldown--;
            if (!getSensing().hasLineOfSight(target)) {
                stopUsingItem();
            } else if (isUsingItem() && getTicksUsingItem() >= 20) {
                float power = BowItem.getPowerForTime(getTicksUsingItem());
                stopUsingItem();
                performRangedAttack(target, power);
                cooldown = 20;
            } else if (!isUsingItem() && cooldown == 0) {
                startUsingItem(InteractionHand.MAIN_HAND);
            }
        }
    }
}
