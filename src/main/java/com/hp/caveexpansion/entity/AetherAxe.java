package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.AetherAmber;
import com.hp.caveexpansion.AmberMotion;
import com.hp.caveexpansion.CaveNetwork;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class AetherAxe extends ThrowableItemProjectile {
    static final int SLOW_TICKS = 40;
    private static final int LIFETIME = 32;
    private final float damage;

    public AetherAxe(EntityType<? extends AetherAxe> type, Level level) {
        super(type, level);
        damage = 0;
    }

    AetherAxe(Player owner, ItemStack weapon) {
        super(ForestMobs.AETHER_AXE.get(), owner, owner.level());
        // 投掷物持有出手时的副本，切换武器不改变这次命中的攻击力和附魔。
        setItem(weapon);
        damage = (float) (owner.getAttributeValue(Attributes.ATTACK_DAMAGE) * 1.6);
        Vec3 aim = owner.getLookAngle();
        shoot(aim.x, aim.y, aim.z, 1.55F, 0);
    }

    @Override protected Item getDefaultItem() { return AetherAmber.MANDIBLE.get(); }
    public ItemStack getWeaponItem() { return getItem(); }
    @Override protected float getGravity() { return 0; }
    @Override public boolean canChangeDimensions() { return false; }

    @Override
    protected boolean canHitEntity(Entity entity) {
        return entity instanceof LivingEntity target && getOwner() instanceof Player owner
                && target != owner && target.isAlive() && super.canHitEntity(target)
                && owner.canAttack(target) && !owner.isAlliedTo(target) && !target.isAlliedTo(owner)
                && (!(target instanceof Player other) || owner.canHarmPlayer(other));
    }

    @Override
    protected void onHit(HitResult hit) {
        if (!(level() instanceof ServerLevel server)) return;
        super.onHit(hit);
        Vec3 point = hit.getLocation();
        boolean bite = false;
        if (hit instanceof EntityHitResult contact && contact.getEntity() instanceof LivingEntity target
                && getOwner() instanceof Player owner) {
            // 原版的实体命中位置可能是脚底，沿本刻轨迹重新取得斧刃与实体表面的交点。
            var box = target.getBoundingBox();
            point = box.clip(position(), position().add(getDeltaMovement())).orElse(box.getCenter());
            var source = damageSources().thrown(this, owner);
            float power = damage + EnchantmentHelper.getDamageBonus(getItem(), target.getMobType());
            if (target.hurt(source, power)) {
                bite = true;
                owner.setLastHurtMob(target);
                EnchantmentHelper.doPostHurtEffects(target, owner);
                EnchantmentHelper.doPostDamageEffects(owner, target);
                int fire = EnchantmentHelper.getTagEnchantmentLevel(Enchantments.FIRE_ASPECT, getItem());
                if (fire > 0 && target.isAlive()) target.setSecondsOnFire(fire * 4);
                int knockback = EnchantmentHelper.getTagEnchantmentLevel(Enchantments.KNOCKBACK, getItem());
                if (knockback > 0 && target.isAlive()) {
                    Vec3 dir = getDeltaMovement();
                    double len = dir.horizontalDistance();
                    if (len > 1.0E-4) target.knockback(knockback * 0.5, -dir.x / len, -dir.z / len);
                }
                if (target.isAlive()) {
                    target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_TICKS), owner);
                }
            }
        }
        server.playSound(null, point.x, point.y, point.z, bite ? ForestSounds.BEETLE_CLAMP.get() : SoundEvents.WOOD_HIT,
                SoundSource.PLAYERS, 0.9F, bite ? 1.22F : 0.85F);
        // 即使命中发生在生成的第一刻，附近玩家也能独立收到落点和表现类型。
        CaveNetwork.sendToNear(server, point.x, point.y, point.z, 64,
                new AmberMotion.AxeImpact(point.x, point.y, point.z, bite));
        discard();
    }

    @Override
    public void tick() {
        if (!level().isClientSide && (tickCount >= LIFETIME || !(getOwner() instanceof Player owner)
                || !owner.isAlive() || owner.isSpectator() || owner.level() != level())) {
            discard();
            return;
        }
        super.tick();
    }
}
