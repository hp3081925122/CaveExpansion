package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.GloamMantleItem;
import net.minecraft.world.entity.player.Player;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.neoforged.neoforge.event.entity.living.LivingEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import static com.hp.caveexpansion.AetherAmber.*;

final class AmberArmor extends Item {
    private static final Map<ServerPlayer, Flight> FLIGHTS = new WeakHashMap<>();
    private final ArmorType part;

    private static final class Flight {
        boolean held, used;
        int slowTicks;
    }

    AmberArmor(ArmorMaterial material, ArmorType type, Properties properties) {
        super(properties.humanoidArmor(material, type));
        part = type;
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item.caveexpansion.aether_amber_" + part.getName() + ".effect").withStyle(ChatFormatting.GOLD));
        lines.accept(Component.translatable("item.caveexpansion.aether_amber.set").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    static void jump(LivingEvent.LivingJumpEvent event) {
        var living = event.getEntity();
        if (living.getItemBySlot(EquipmentSlot.LEGS).is(LEGS.get())) {
            var v = living.getDeltaMovement();
            living.setDeltaMovement(v.x, v.y * 1.13, v.z);
        }
    }

    static void fall(LivingIncomingDamageEvent event) {
        if (!event.getSource().is(DamageTypeTags.IS_FALL)) return;
        if (event.getEntity() instanceof Player player && GloamMantleItem.equipped(player)) {
            event.setAmount(event.getAmount() * 0.6F);
        }
        if (event.getEntity().getItemBySlot(EquipmentSlot.FEET).is(BOOTS.get())) {
            event.setAmount(event.getAmount() * 0.25F);
        }
    }

    static void input(ServerPlayer p, boolean pressed, boolean inAir) {
        boolean chest = p.getItemBySlot(EquipmentSlot.CHEST).is(CHEST.get());
        if (!chest && !GloamMantleItem.equipped(p)) return;
        var flight = FLIGHTS.computeIfAbsent(p, ignored -> new Flight());
        if (flight.held == pressed) return;
        flight.held = pressed;
        if (!chest || !pressed || !inAir || flight.used || !GloamMantleItem.airborne(p) || !p.getItemBySlot(EquipmentSlot.HEAD).is(HELMET.get())
                || !p.getItemBySlot(EquipmentSlot.LEGS).is(LEGS.get()) || !p.getItemBySlot(EquipmentSlot.FEET).is(BOOTS.get())) return;
        flight.used = true;
        p.jumpFromGround();
        p.resetFallDistance();
        p.hurtMarked = true;
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(p, new AmberMotion(p));
    }

    static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer p)) return;
        var flight = FLIGHTS.get(p);
        if (flight == null) return;
        boolean chest = p.getItemBySlot(EquipmentSlot.CHEST).is(CHEST.get());
        boolean mantle = flight.held && GloamMantleItem.equipped(p);
        if (!chest && !mantle) flight.held = false;
        if (p.onGround()) {
            flight.used = false;
            flight.slowTicks = 0;
            if (!flight.held) FLIGHTS.remove(p);
        } else if (mantle && GloamMantleItem.airborne(p) && p.getKnownMovement().y < 0 && p.getKnownMovement().y >= -0.22) {
            p.resetFallDistance();
        } else if (chest && flight.held && flight.slowTicks < 40 && GloamMantleItem.airborne(p) && p.getKnownMovement().y < 0) {
            if (flight.slowTicks++ % 4 == 0) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 5, 0, true, false, false));
        }
    }
}
