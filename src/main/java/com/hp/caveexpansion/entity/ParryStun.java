package com.hp.caveexpansion.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class ParryStun extends MobEffect {
    private static final DeferredRegister<MobEffect> EFFECTS = DeferredRegister.create(Registries.MOB_EFFECT, MOD_ID);
    static final DeferredHolder<MobEffect, ParryStun> STUN = EFFECTS.register("parry_stun", ParryStun::new);

    private ParryStun() {
        super(MobEffectCategory.HARMFUL, 0xFCCC58);
        var id = ResourceLocation.fromNamespaceAndPath(MOD_ID, "parry_stun");
        addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
        addAttributeModifier(Attributes.JUMP_STRENGTH, id, -1, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }

    static void register(IEventBus bus) {
        EFFECTS.register(bus);
        NeoForge.EVENT_BUS.addListener((AttackEntityEvent event) -> {
            if (event.getEntity().hasEffect(STUN)) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LivingEntityUseItemEvent.Start event) -> {
            if (event.getEntity().hasEffect(STUN)) event.setCanceled(true);
        });
    }
}
