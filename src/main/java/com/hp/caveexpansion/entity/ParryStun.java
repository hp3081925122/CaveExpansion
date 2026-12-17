package com.hp.caveexpansion.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class ParryStun extends MobEffect {
    private static final String MOVE_ID = "9d5b1f2c-3a4e-4b78-8c1d-2e5f6a7b8c9d";
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    static final RegistryObject<ParryStun> STUN = EFFECTS.register("parry_stun", ParryStun::new);

    private ParryStun() {
        super(MobEffectCategory.HARMFUL, 0xFCCC58);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, MOVE_ID, -1.0, AttributeModifier.Operation.MULTIPLY_TOTAL);
    }

    static void register(IEventBus bus) {
        EFFECTS.register(bus);
        MinecraftForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
            if (event.getEntity().hasEffect(STUN.get())) event.setCanceled(true);
        });
        MinecraftForge.EVENT_BUS.addListener((LivingEntityUseItemEvent.Start event) -> {
            if (event.getEntity().hasEffect(STUN.get())) event.setCanceled(true);
        });
        // 1.20.1 玩家无 JUMP_STRENGTH 属性，在起跳事件中截断向上初速度以实现同等定身。
        MinecraftForge.EVENT_BUS.addListener((LivingEvent.LivingJumpEvent event) -> {
            if (event.getEntity().hasEffect(STUN.get())) {
                var motion = event.getEntity().getDeltaMovement();
                event.getEntity().setDeltaMovement(motion.x, Math.min(motion.y, 0.0), motion.z);
            }
        });
    }
}
