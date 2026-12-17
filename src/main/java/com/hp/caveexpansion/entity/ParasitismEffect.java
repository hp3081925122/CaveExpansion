package com.hp.caveexpansion.entity;

import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.Caveexpansion.SPORE;

final class ParasitismEffect extends MobEffect {
    static final int INTERVAL = 60;
    static final int DURATION = INTERVAL * 4;
    static final int HEAL_PERCENT = 5;
    private static final String LINKS = MOD_ID + ":parasitism";
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    private static final DeferredHolder<MobEffect, ParasitismEffect> EFFECT =
            EFFECTS.register("parasitism", ParasitismEffect::new);

    private ParasitismEffect() {
        super(MobEffectCategory.HARMFUL, 0x43E5AD);
    }

    static void register(IEventBus bus) {
        EFFECTS.register(bus);
        NeoForge.EVENT_BUS.addListener(ParasitismEffect::onDamage);
        NeoForge.EVENT_BUS.addListener(ParasitismEffect::onRemove);
    }

    private static void onDamage(LivingDamageEvent.Post event) {
        if (!(event.getSource().getDirectEntity() instanceof AbstractArrow arrow) || event.getInflictedDamage() <= 0) return;
        // 箭保存发射时的弓，飞行期间切换物品不会影响判定。
        ItemStack weapon = arrow.getWeaponItem();
        LivingEntity target = event.getEntity();
        if (weapon == null || !weapon.is(ForestMobs.PARASITIC_BOW.get())
                || !(target.level() instanceof ServerLevel level) || !target.isAlive()
                || !(arrow.getOwner() instanceof LivingEntity owner) || owner == target
                || owner.isAlliedTo(target) || target.isAlliedTo(owner)) return;

        CompoundTag data = target.getPersistentData();
        ListTag links = target.hasEffect(EFFECT) ? data.getListOrEmpty(LINKS) : new ListTag();
        if (!target.addEffect(new MobEffectInstance(EFFECT, DURATION), owner) && !target.hasEffect(EFFECT)) return;
        UUID id = owner.getUUID();
        for (int i = 0; i < links.size(); i++) {
            CompoundTag link = links.getCompoundOrEmpty(i);
            if (link.read("Owner", UUIDUtil.CODEC).map(id::equals).orElse(false)) {
                link.putInt("Remaining", DURATION);
                return;
            }
        }
        CompoundTag link = new CompoundTag();
        link.store("Owner", UUIDUtil.CODEC, id);
        link.putInt("Remaining", DURATION);
        link.putInt("NextHeal", INTERVAL);
        links.add(link);
        data.put(LINKS, links);
        spores(level, target);
    }

    private static void onRemove(MobEffectEvent.Remove event) {
        if (event.getEffect().value() == EFFECT.get()) event.getEntity().getPersistentData().remove(LINKS);
    }

    @Override
    public ParticleOptions createParticleOptions(MobEffectInstance instance) {
        return SPORE.get();
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public boolean applyEffectTick(ServerLevel level, LivingEntity target, int amplifier) {
        // 只在携带效果的目标身上计时。不同射手独立计时，同一射手续时不重置回血节拍。
        CompoundTag data = target.getPersistentData();
        ListTag links = data.getListOrEmpty(LINKS);
        boolean pulse = false;
        for (int i = links.size() - 1; i >= 0; i--) {
            CompoundTag link = links.getCompoundOrEmpty(i);
            int next = link.getIntOr("NextHeal", 0) - 1;
            if (next <= 0) {
                var ownerId = link.read("Owner", UUIDUtil.CODEC);
                if (ownerId.isPresent() && level.getEntity(ownerId.get()) instanceof LivingEntity owner && owner.isAlive()) {
                    owner.heal(owner.getMaxHealth() * HEAL_PERCENT / 100.0F);
                    pulse = true;
                }
                next = INTERVAL;
            }
            int left = link.getIntOr("Remaining", 0) - 1;
            if (left <= 0) {
                links.remove(i);
            } else {
                link.putInt("Remaining", left);
                link.putInt("NextHeal", next);
            }
        }
        if (pulse) spores(level, target);
        if (links.isEmpty()) data.remove(LINKS);
        return true;
    }

    private static void spores(ServerLevel level, LivingEntity target) {
        double width = target.getBbWidth() * 0.45;
        level.sendParticles(SPORE.get(), target.getX(), target.getY(0.65), target.getZ(),
                6, width, target.getBbHeight() * 0.2, width, 0);
    }
}
