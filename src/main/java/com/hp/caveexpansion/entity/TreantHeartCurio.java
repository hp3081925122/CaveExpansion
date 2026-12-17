package com.hp.caveexpansion.entity;

import com.google.common.collect.LinkedHashMultimap;
import com.google.common.collect.Multimap;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

final class TreantHeartCurio implements ICurioItem {
    private static final double HEALTH_BONUS = 0.20;
    private static final double SPEED_PENALTY = -0.20;

    static void register() {
        CuriosApi.registerCurio(ForestMobs.TREANT_HEART.get(), new TreantHeartCurio());
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }

    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        if (slot.cosmetic()) return true;
        var inventory = CuriosApi.getCuriosInventory(slot.entity()).resolve().orElse(null);
        if (inventory == null) return true;
        // 扩展护符栏时只允许同时佩戴一枚树人之心，允许同槽位替换。
        for (var equipped : inventory.findCurios(ForestMobs.TREANT_HEART.get())) {
            var other = equipped.slotContext();
            if (!other.cosmetic()
                    && !(other.identifier().equals(slot.identifier()) && other.index() == slot.index())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public Multimap<Attribute, AttributeModifier> getAttributeModifiers(
            SlotContext slot, UUID uuid, ItemStack stack) {
        Multimap<Attribute, AttributeModifier> modifiers = LinkedHashMultimap.create();
        if (slot.cosmetic()) return modifiers;
        // 生命值为基础乘区，移速削减为独立乘区。
        UUID healthId = UUID.nameUUIDFromBytes((uuid + "/max_health").getBytes(StandardCharsets.UTF_8));
        UUID speedId = UUID.nameUUIDFromBytes((uuid + "/movement_speed").getBytes(StandardCharsets.UTF_8));
        modifiers.put(Attributes.MAX_HEALTH, new AttributeModifier(
                healthId, "caveexpansion.treant_heart.max_health", HEALTH_BONUS, AttributeModifier.Operation.MULTIPLY_BASE));
        modifiers.put(Attributes.MOVEMENT_SPEED, new AttributeModifier(
                speedId, "caveexpansion.treant_heart.movement_speed", SPEED_PENALTY, AttributeModifier.Operation.MULTIPLY_TOTAL));
        return modifiers;
    }

    @Override
    public void onUnequip(SlotContext slot, ItemStack newStack, ItemStack stack) {
        if (slot.cosmetic() || newStack.is(ForestMobs.TREANT_HEART.get())) return;
        LivingEntity entity = slot.entity();
        if (!entity.level().isClientSide && entity.getHealth() > entity.getMaxHealth()) {
            entity.setHealth(entity.getMaxHealth());
        }
    }
}
