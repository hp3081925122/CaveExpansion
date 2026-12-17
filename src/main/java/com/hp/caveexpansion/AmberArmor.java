package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.GloamMantleItem;
import net.minecraft.world.entity.player.Player;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;

import static com.hp.caveexpansion.AetherAmber.*;

final class AmberArmor extends ArmorItem {
    private static final Map<ServerPlayer, Flight> FLIGHTS = new WeakHashMap<>();
    private final Type part;

    private static final class Flight {
        boolean held, used;
        int slowTicks;
        double lastY = Double.NaN;
    }

    AmberArmor(ArmorMaterial material, Type type, Properties properties) {
        super(material, type, properties);
        part = type;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("item.caveexpansion.aether_amber_" + part.getName() + ".effect").withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("item.caveexpansion.aether_amber.set").withStyle(ChatFormatting.LIGHT_PURPLE));
    }

    static void jump(LivingEvent.LivingJumpEvent event) {
        var living = event.getEntity();
        if (living.getItemBySlot(EquipmentSlot.LEGS).is(LEGS.get())) {
            var v = living.getDeltaMovement();
            living.setDeltaMovement(v.x, v.y * 1.13, v.z);
        }
    }

    static void fall(LivingHurtEvent event) {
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
        CaveNetwork.sendToTrackingAndSelf(p, new AmberMotion(p));
    }

    static void tick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p)) return;
        var flight = FLIGHTS.get(p);
        if (flight == null) return;
        double y = p.getY();
        double dy = y - flight.lastY;
        boolean descending = (!Double.isNaN(flight.lastY) && y < flight.lastY - 0.005) || p.getDeltaMovement().y < 0;
        flight.lastY = y;
        boolean chest = p.getItemBySlot(EquipmentSlot.CHEST).is(CHEST.get());
        boolean mantle = flight.held && GloamMantleItem.equipped(p);
        if (!chest && !mantle) flight.held = false;
        if (p.onGround()) {
            flight.used = false;
            flight.slowTicks = 0;
            if (!flight.held) FLIGHTS.remove(p);
        } else if (mantle && GloamMantleItem.airborne(p) && dy < 0 && dy >= -0.22) {
            p.resetFallDistance();
        } else if (chest && flight.held && flight.slowTicks < 40 && GloamMantleItem.airborne(p) && descending) {
            if (flight.slowTicks++ % 4 == 0) p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 5, 0, true, false, false));
        }
    }
}
