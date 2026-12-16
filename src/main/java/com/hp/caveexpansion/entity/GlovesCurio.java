package com.hp.caveexpansion.entity;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

final class GlovesCurio implements ICurioItem {
    static void register() {
        CuriosApi.registerCurio(ForestMobs.CLIMBING_GLOVES.get(), new GlovesCurio());
        CuriosApi.registerCurio(ForestMobs.BROODMOTHER_SILK_GLOVES.get(), new GlovesCurio());
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }

    @Override
    public void curioTick(SlotContext slot, ItemStack stack) {
        if (slot.cosmetic() || !"hands".equals(slot.identifier()) || !(slot.entity() instanceof Player player)) return;
        if (!(stack.getItem() instanceof ClimbingGlovesItem gloves)) return;
        // 扩展手部槽时只启用外绕距离最远的一副，同级按槽位顺序选择。
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null || !inventory.isSlotActive("hands", slot.index())) return;
        var hands = inventory.getStacksHandler("hands").orElse(null);
        if (hands == null) return;
        for (int i = 0; i < hands.getSlots(); i++) {
            if (i == slot.index() || !inventory.isSlotActive("hands", i)) continue;
            if (hands.getStacks().getStackInSlot(i).getItem() instanceof ClimbingGlovesItem other
                    && (other.maxOverhang > gloves.maxOverhang || (other == gloves && i < slot.index()))) return;
        }
        if (gloves.climb(player) && player instanceof ServerPlayer server) {
            stack.hurtAndBreak(1, server.serverLevel(), server, item -> CuriosApi.broadcastCurioBreakEvent(slot));
        }
    }
}
