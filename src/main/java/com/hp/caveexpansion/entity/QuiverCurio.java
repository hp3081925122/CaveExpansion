package com.hp.caveexpansion.entity;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

final class QuiverCurio implements ICurioItem {
    static void register() {
        CuriosApi.registerCurio(ForestMobs.QUIVER.get(), new QuiverCurio());
    }

    static boolean equipped(Player player) {
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return false;
        var back = inventory.getStacksHandler("back").orElse(null);
        if (back == null) return false;
        for (int i = 0; i < back.getSlots(); i++) {
            if (inventory.isSlotActive("back", i) && back.getStacks().getStackInSlot(i).is(ForestMobs.QUIVER.get())) {
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }
}
