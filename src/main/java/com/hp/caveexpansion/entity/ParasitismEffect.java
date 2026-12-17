package com.hp.caveexpansion.entity;

import java.util.UUID;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.MobEffectEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.Caveexpansion.SPORE;

final class ParasitismEffect extends MobEffect {
    static final int INTERVAL = 60;
    static final int DURATION = INTERVAL * 4;
    static final int HEAL_PERCENT = 5;
    private static final String LINKS = MOD_ID + ":parasitism";
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    private static final RegistryObject<ParasitismEffect> EFFECT =
            EFFECTS.register("parasitism", ParasitismEffect::new);

    private ParasitismEffect() {
        super(MobEffectCategory.HARMFUL, 0x43E5AD);
    }

    static void register(IEventBus bus) {
        EFFECTS.register(bus);
        MinecraftForge.EVENT_BUS.addListener(ParasitismEffect::onDamage);
        MinecraftForge.EVENT_BUS.addListener(ParasitismEffect::onRemove);
    }

    private static void onDamage(LivingDamageEvent event) {
        if (event.isCanceled() || !(event.getSource().getDirectEntity() instanceof AbstractArrow arrow) || event.getAmount() <= 0) return;
        // 箭在发射时写入持久标记，飞行期间切换物品不会影响判定。
        LivingEntity target = event.getEntity();
        if (!arrow.getPersistentData().getBoolean(ParasiticBowItem.ARROW_TAG)
                || !(target.level() instanceof ServerLevel level) || !target.isAlive()
                || !(arrow.getOwner() instanceof LivingEntity owner) || owner == target
                || owner.isAlliedTo(target) || target.isAlliedTo(owner)) return;

        CompoundTag data = target.getPersistentData();
        ListTag links = target.hasEffect(EFFECT.get()) ? data.getList(LINKS, Tag.TAG_COMPOUND) : new ListTag();
        if (!target.addEffect(new MobEffectInstance(EFFECT.get(), DURATION), owner) && !target.hasEffect(EFFECT.get())) return;
        UUID id = owner.getUUID();
        for (int i = 0; i < links.size(); i++) {
            CompoundTag link = links.getCompound(i);
            if (id.equals(link.getUUID("Owner"))) {
                link.putInt("Remaining", DURATION);
                return;
            }
        }
        CompoundTag link = new CompoundTag();
        link.putUUID("Owner", id);
        link.putInt("Remaining", DURATION);
        link.putInt("NextHeal", INTERVAL);
        links.add(link);
        data.put(LINKS, links);
        spores(level, target);
    }

    private static void onRemove(MobEffectEvent.Remove event) {
        if (event.getEffect() == EFFECT.get()) event.getEntity().getPersistentData().remove(LINKS);
    }

    @Override
    public boolean isDurationEffectTick(int duration, int amplifier) {
        return true;
    }

    @Override
    public void applyEffectTick(LivingEntity target, int amplifier) {
        if (target.level().isClientSide) {
            // 1.20.1 药水不支持自定义状态粒子工厂，客户端周期补发孢子粒子保持视觉一致。
            if (target.tickCount % 6 == 0) {
                double width = target.getBbWidth() * 0.45;
                var rand = target.getRandom();
                target.level().addParticle(SPORE.get(),
                        target.getX() + (rand.nextDouble() - 0.5) * width * 2,
                        target.getY(0.55) + (rand.nextDouble() - 0.5) * target.getBbHeight() * 0.4,
                        target.getZ() + (rand.nextDouble() - 0.5) * width * 2,
                        0, 0.02, 0);
            }
            return;
        }
        if (!(target.level() instanceof ServerLevel level)) return;
        // 只在携带效果的目标身上计时。不同射手独立计时，同一射手续时不重置回血节拍。
        CompoundTag data = target.getPersistentData();
        ListTag links = data.getList(LINKS, Tag.TAG_COMPOUND);
        boolean pulse = false;
        for (int i = links.size() - 1; i >= 0; i--) {
            CompoundTag link = links.getCompound(i);
            int next = link.getInt("NextHeal") - 1;
            if (next <= 0) {
                if (level.getEntity(link.getUUID("Owner")) instanceof LivingEntity owner && owner.isAlive()) {
                    owner.heal(owner.getMaxHealth() * HEAL_PERCENT / 100.0F);
                    pulse = true;
                }
                next = INTERVAL;
            }
            int left = link.getInt("Remaining") - 1;
            if (left <= 0) {
                links.remove(i);
            } else {
                link.putInt("Remaining", left);
                link.putInt("NextHeal", next);
            }
        }
        if (pulse) spores(level, target);
        if (links.isEmpty()) data.remove(LINKS);
    }

    private static void spores(ServerLevel level, LivingEntity target) {
        double width = target.getBbWidth() * 0.45;
        level.sendParticles(SPORE.get(), target.getX(), target.getY(0.65), target.getZ(),
                6, width, target.getBbHeight() * 0.2, width, 0);
    }
}
