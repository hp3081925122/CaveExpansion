package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RangedBowAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.level.Level;

public final class MosskinArcher extends Monster implements RangedAttackMob {
    private ForestBroodmother mother;

    public MosskinArcher(EntityType<? extends MosskinArcher> type, Level level) {
        super(type, level);
        setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
        setDropChance(EquipmentSlot.MAINHAND, 0);
        xpReward = 0;
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, 20)
                .add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.FOLLOW_RANGE, 24)
                .add(Attributes.ATTACK_DAMAGE, 4).add(Attributes.ATTACK_KNOCKBACK, 0);
    }

    void bind(ForestBroodmother owner) {
        mother = owner;
    }

    @Override
    protected void registerGoals() {
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(1, new RangedBowAttackGoal<>(this, 1.05, 26, 15));
        goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8));
        // 刷怪蛋生成的弓手可独立作战，巢母牵引的弓手只能跟随她的指令。
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true, player -> mother == null));
    }

    @Override
    public void tick() {
        if (!level().isClientSide && mother != null) {
            if (!mother.isAlive() || mother.level() != level() || distanceToSqr(mother) > 32 * 32) {
                discard();
                return;
            }
            var focus = mother.getTarget();
            if (!(focus instanceof Player player) || !mother.opponent(player)) focus = null;
            if (focus != getTarget()) {
                stopUsingItem();
                getNavigation().stop();
                setTarget(focus);
            }
        }
        super.tick();
    }

    @Override
    public boolean canFireProjectileWeapon(ProjectileWeaponItem weapon) {
        return weapon == Items.BOW;
    }

    @Override
    public void performRangedAttack(LivingEntity target, float power) {
        if (!(target instanceof Player player) || !player.isAlive() || player.isSpectator() || player.isCreative()
                || !hasLineOfSight(player) || (mother != null && !mother.opponent(player))) return;
        shoot(this, player, power);
    }

    static void shoot(Mob archer, LivingEntity target, float power) {
        var bow = archer.getMainHandItem();
        if (!bow.is(Items.BOW)) return;
        var arrow = ProjectileUtil.getMobArrow(archer, archer.getProjectile(bow), power);
        arrow.setBaseDamage(archer.getAttributeValue(Attributes.ATTACK_DAMAGE) * 0.65 * power);
        double dx = target.getX() - archer.getX();
        double dz = target.getZ() - archer.getZ();
        double dy = target.getY(0.4) - arrow.getY();
        arrow.shoot(dx, dy + Math.sqrt(dx * dx + dz * dz) * 0.2, dz, 1.6F, 4);
        archer.swing(InteractionHand.MAIN_HAND);
        archer.playSound(SoundEvents.ARROW_SHOOT, 0.85F, 1.12F);
        archer.level().addFreshEntity(arrow);
    }

    @Override
    public boolean hurt(DamageSource source, float damage) {
        return !(source.getEntity() instanceof MosskinArcher) && super.hurt(source, damage);
    }

    // 战斗召唤物随巢母一起清场，避免卸载后读成无主的独立弓手。
    @Override
    public boolean saveAsPassenger(CompoundTag tag) {
        return mother == null && super.saveAsPassenger(tag);
    }

    @Override public boolean canChangeDimensions() { return mother == null && super.canChangeDimensions(); }
    @Override protected boolean shouldDropLoot() { return false; }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.FOX_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.RABBIT_DEATH; }

    @Override
    protected float getStandingEyeHeight(Pose pose, EntityDimensions size) {
        return 1.26F;
    }
}
