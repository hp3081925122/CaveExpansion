package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class AetherAnchorItem extends Item implements ICurioItem {
    AetherAnchorItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }

    static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        var player = event.getEntity();
        if (player.onGround()) return;

        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return;
        var charms = inventory.getStacksHandler("charm").orElse(null);
        if (charms == null) return;
        for (int i = 0; i < charms.getSlots(); i++) {
            if (!inventory.isSlotActive("charm", i)) continue;
            if (charms.getStacks().getStackInSlot(i).is(ForestMobs.AETHER_ANCHOR.get())) {
                // 原版在事件前已将离地速度除以五，只抵消一次，保留水下和挖掘疲劳等修正。
                event.setNewSpeed(event.getNewSpeed() * 5.0F);
                return;
            }
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.caveexpansion.aether_anchor.effect").withStyle(ChatFormatting.GRAY));
    }
}
