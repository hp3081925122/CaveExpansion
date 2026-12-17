package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

final class BulwarkCurio implements ICurioItem {
    static void register() {
        CuriosApi.registerCurio(ForestMobs.ROTWOOD_BULWARK.get(), new BulwarkCurio());
    }

    static ItemStack equippedStack(Player player) {
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return ItemStack.EMPTY;
        for (var found : inventory.findCurios(ForestMobs.ROTWOOD_BULWARK.get())) {
            var slot = found.slotContext();
            if (!slot.cosmetic() && inventory.isSlotActive(slot.identifier(), slot.index())) {
                return found.stack();
            }
        }
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }

    @Override
    public boolean canEquip(SlotContext slot, ItemStack stack) {
        if (slot.cosmetic()) return true;
        var inventory = CuriosApi.getCuriosInventory(slot.entity()).orElse(null);
        if (inventory == null) return true;
        // 扩展护符栏时只允许同时佩戴一枚朽木壁垒，允许同槽位替换。
        for (var equipped : inventory.findCurios(ForestMobs.ROTWOOD_BULWARK.get())) {
            var other = equipped.slotContext();
            if (!other.cosmetic()
                    && !(other.identifier().equals(slot.identifier()) && other.index() == slot.index())) {
                return false;
            }
        }
        return true;
    }
}
