package com.hp.caveexpansion.entity;

import java.util.EnumSet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.TagKey;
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
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import static com.hp.caveexpansion.Caveexpansion.ENCHANTED_FRUIT;
import static com.hp.caveexpansion.Caveexpansion.FRUIT;
import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class WaystationKeeper extends ForestMerchant implements RangedAttackMob {
    private static final TagKey<Structure> VILLAGE_MAPS = TagKey.create(Registries.STRUCTURE,
            new ResourceLocation(MOD_ID, "on_mosslight_village_maps"));
    private static final String VILLAGE_MARKER = MOD_ID + ":mosslight_village";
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
        if (level() instanceof ServerLevel server) {
            long day = server.getDayTime() / 24000;
            if (day != lastStockDay) {
                getOffers().forEach(MerchantOffer::resetUses);
                offerVillageMap(server);
                lastStockDay = day;
            }
            setTradingPlayer(player);
            openTradingScreen(player, getDisplayName(), 1);
        }
        return InteractionResult.sidedSuccess(level().isClientSide);
    }

    @Override
    protected void updateTrades() {
        sell(4, new ItemStack(Items.COAL, 6), 8);
        sell(5, new ItemStack(Items.RAW_COPPER, 5), 8);
        sell(8, new ItemStack(Items.RAW_IRON, 3), 8);
        sell(5, new ItemStack(Items.LAPIS_LAZULI, 5), 8);
        sell(6, new ItemStack(Items.REDSTONE, 8), 8);
        sell(10, new ItemStack(Items.RAW_GOLD, 2), 8);
        sell(48, new ItemStack(ForestMobs.PARASITIC_BOW.get()), 1);
        var bow = new ItemStack(ForestMobs.PARASITIC_BOW.get());
        bow.enchant(Enchantments.POWER_ARROWS, 3);
        bow.enchant(Enchantments.UNBREAKING, 2);
        getOffers().add(new MerchantOffer(new ItemStack(ENCHANTED_FRUIT.get(), 4),
                new ItemStack(FRUIT.get(), 24), bow, 1, 0, 0));
    }

    private void sell(int fruit, ItemStack result, int uses) {
        getOffers().add(new MerchantOffer(new ItemStack(FRUIT.get(), fruit), result, uses, 0, 0));
    }

    // 保存站长时也会调用 updateTrades，只在玩家交互时定位，补货复用已有地图。
    private void offerVillageMap(ServerLevel server) {
        if (server.dimension() != Level.OVERWORLD) return;
        var offers = getOffers();
        for (var offer : offers) {
            CompoundTag tag = offer.getResult().getTag();
            if (tag != null && tag.contains("Decorations", Tag.TAG_LIST)) {
                ListTag markers = tag.getList("Decorations", Tag.TAG_COMPOUND);
                for (int i = 0; i < markers.size(); i++) {
                    if (VILLAGE_MARKER.equals(markers.getCompound(i).getString("id"))) return;
                }
            }
        }
        // 苔灯村每 16 个区块划分一个候选区域，限制搜索圈数，允许标记已探索的村庄。
        BlockPos village = server.findNearestMapStructure(VILLAGE_MAPS, post != null ? post : blockPosition(), 16, false);
        if (village == null) return;
        ItemStack map = MapItem.create(server, village.getX(), village.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(server, map);
        MapItemSavedData.addTargetDecoration(map, village, VILLAGE_MARKER, MapDecoration.Type.MANSION);
        map.setHoverName(Component.translatable("item.caveexpansion.mosslight_village_map"));
        ListTag lore = new ListTag();
        lore.add(StringTag.valueOf(Component.Serializer.toJson(
                Component.translatable("item.caveexpansion.mosslight_village_map.hint"))));
        map.getOrCreateTagElement("display").put("Lore", lore);
        sell(12, map, 8);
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
        AbstractArrow arrow = ProjectileUtil.getMobArrow(this, getProjectile(bow), power);
        if (bow.is(ForestMobs.PARASITIC_BOW.get())) {
            arrow.getPersistentData().putBoolean(ParasiticBowItem.ARROW_TAG, true);
        }
        arrow.setBaseDamage(getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.65 * power);
        double dx = target.getX() - getX();
        double dz = target.getZ() - getZ();
        double dy = target.getY(0.4) - arrow.getY();
        arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6F, 3);
        swing(InteractionHand.MAIN_HAND);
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

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 1.62F;
    }
}
