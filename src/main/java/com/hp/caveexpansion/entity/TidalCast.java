package com.hp.caveexpansion.entity;

import java.util.HashSet;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeHooks;
import org.joml.Vector3f;

// 一次施放只发出一个短命实体。命中判定沿相邻两刻间的路径扫过，客户端在同一路径上插值。
public final class TidalCast extends Entity {
    public enum Technique {
        HOOK(10, 8, 9, 0.95F, 80),
        BELL(6, 11, 6, 1.1F, 160),
        WHALE(16, 15, 5, 1.7F, 140);

        public final int range, travel, linger, cooldown;
        public final float factor;

        Technique(int range, int travel, int linger, float factor, int cooldown) {
            this.range = range;
            this.travel = travel;
            this.linger = linger;
            this.factor = factor;
            this.cooldown = cooldown;
        }
    }

    private static final Technique[] KINDS = Technique.values();
    private static final EntityDataAccessor<Integer> MODE = SynchedEntityData.defineId(TidalCast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> USER = SynchedEntityData.defineId(TidalCast.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Long> START = SynchedEntityData.defineId(TidalCast.class, EntityDataSerializers.LONG);
    private static final EntityDataAccessor<Float> LIMIT = SynchedEntityData.defineId(TidalCast.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Vector3f> AIM = SynchedEntityData.defineId(TidalCast.class, EntityDataSerializers.VECTOR3);
    private final Set<Integer> struck = new HashSet<>();
    private ServerPlayer owner;
    private ItemStack weapon;
    private float attack;

    TidalCast(EntityType<? extends TidalCast> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
    }

    @Override protected void defineSynchedData() {
        entityData.define(MODE, 0);
        entityData.define(USER, -1);
        entityData.define(START, 0L);
        entityData.define(LIMIT, 0F);
        entityData.define(AIM, new Vector3f(0, 0, 1));
    }

    public static boolean launch(ServerPlayer player, Technique kind, ItemStack stack) {
        var level = player.level();
        var cast = new TidalCast(TideLife.CAST.get(), level);
        cast.owner = player;
        cast.weapon = stack.copy();
        cast.attack = (float)player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        cast.setPos(kind == Technique.BELL ? player.position().add(0, 0.12, 0) : player.getEyePosition());
        cast.entityData.set(MODE, kind.ordinal());
        cast.entityData.set(USER, player.getId());
        cast.entityData.set(START, level.getGameTime());
        cast.entityData.set(AIM, player.getLookAngle().toVector3f());
        cast.entityData.set(LIMIT, (float)kind.range);
        if (!level.addFreshEntity(cast)) return false;
        cast.playSound(switch (kind) {
            case HOOK -> SoundEvents.CHAIN_PLACE;
            case BELL -> SoundEvents.BELL_BLOCK;
            case WHALE -> ForestSounds.WHALE_SONG.get();
        }, 0.95F, kind == Technique.BELL ? 0.69F : 1.19F);
        return true;
    }

    public Technique technique() { return KINDS[entityData.get(MODE)]; }
    public Entity user() { return level().getEntity(entityData.get(USER)); }
    public Vec3 direction() { return new Vec3(entityData.get(AIM)); }
    public float age(float partial) { return Math.max(0, level().getGameTime() - entityData.get(START)) + partial; }
    public float endTime() { return entityData.get(LIMIT) * technique().travel / technique().range; }
    public float distance(float time) {
        float span = endTime();
        float reach = entityData.get(LIMIT);
        if (time <= span) return time * technique().range / technique().travel;
        return technique() == Technique.HOOK ? reach * Mth.clamp(1 - (time - span) / technique().linger, 0, 1) : reach;
    }

    @Override public AABB getBoundingBoxForCulling() {
        return technique() == Technique.BELL ? getBoundingBox().inflate(7)
                : getBoundingBox().expandTowards(direction().scale(technique().range)).inflate(2.5);
    }

    @Override public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        int time = (int) age(0);
        if (owner == null || !owner.isAlive() || owner.isSpectator() || owner.level() != level()
                || time > endTime() + technique().linger) {
            discard();
            return;
        }
        if (time < 1 || time - 1 >= endTime()) return;
        if (technique() == Technique.BELL) ring(server, time);
        else sweep(server, time);
    }

    private boolean eligible(Mob mob) {
        return mob.isAlive() && !struck.contains(mob.getId()) && (mob instanceof Enemy || mob.getTarget() == owner)
                && owner.canAttack(mob) && !owner.isAlliedTo(mob);
    }

    private void ring(ServerLevel level, int time) {
        float outer = distance(time), inner = distance(time - 1);
        for (Mob mob : level.getEntitiesOfClass(Mob.class, getBoundingBox().inflate(outer + 0.5, 2.25, outer + 0.5), this::eligible)) {
            double gap = mob.position().subtract(position()).horizontalDistance();
            if (gap + mob.getBbWidth() * 0.5 < inner || gap - mob.getBbWidth() * 0.5 > outer) continue;
            if (strike(level, mob)) mob.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 100), owner);
        }
    }

    private void sweep(ServerLevel level, int time) {
        boolean hook = technique() == Technique.HOOK;
        Vec3 vector = direction();
        Vec3 from = position().add(vector.scale(distance(time - 1)));
        Vec3 end = position().add(vector.scale(distance(time)));
        Vec3 tip = level.clip(new ClipContext(from, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getLocation();
        float limit = (float)tip.distanceTo(position());
        if (limit + 0.001 < distance(time)) entityData.set(LIMIT, limit);
        double margin = hook ? 0.32 : 0.91;
        Mob nearest = null;
        for (Mob mob : level.getEntitiesOfClass(Mob.class, new AABB(from, tip).inflate(margin), this::eligible)) {
            var box = mob.getBoundingBox().inflate(margin);
            Vec3 hit = box.contains(from) ? from : box.clip(from, tip).orElse(null);
            if (hit == null) continue;
            if (!hook) strike(level, mob);
            else if (hit.distanceTo(position()) <= limit + 0.001 && owner.hasLineOfSight(mob)) {
                nearest = mob;
                limit = (float)hit.distanceTo(position());
            }
        }
        if (nearest != null) {
            entityData.set(LIMIT, limit);
            playSound(SoundEvents.FISHING_BOBBER_RETRIEVE, 0.8F, 0.76F);
            if (strike(level, nearest)) {
                nearest.knockback(0.36, vector.x, vector.z);
                nearest.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 1), owner);
            }
        }
    }

    private boolean strike(ServerLevel level, Mob mob) {
        if (!owner.hasLineOfSight(mob) || !struck.add(mob.getId())
                || !ForgeHooks.onPlayerAttackTarget(owner, mob) || mob.skipAttackInteraction(owner)) return false;
        var source = damageSources().playerAttack(owner);
        float amount = (attack + EnchantmentHelper.getDamageBonus(weapon, mob.getMobType())) * technique().factor;
        if (!mob.hurt(source, amount)) return false;
        owner.setLastHurtMob(mob);
        EnchantmentHelper.doPostHurtEffects(mob, owner);
        // 施放后允许切换物品，结算时仍按发招瞬间的武器附魔计算。
        EnchantmentHelper.getEnchantments(weapon).forEach((enchantment, rank) -> {
            if (enchantment == Enchantments.FIRE_ASPECT) mob.setSecondsOnFire(4 * rank);
            enchantment.doPostAttack(owner, mob, rank);
        });
        return mob.isAlive();
    }

    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
}
