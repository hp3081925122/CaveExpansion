package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class UnceasingAnkletItem extends Item implements ICurioItem {
    UnceasingAnkletItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC));
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }

    public static boolean equipped(Player player) {
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return false;
        var feet = inventory.getStacksHandler("feet").orElse(null);
        if (feet == null) return false;
        for (int i = 0; i < feet.getSlots(); i++) {
            if (inventory.isSlotActive("feet", i)
                    && feet.getStacks().getStackInSlot(i).is(ForestMobs.UNCEASING_ANKLET.get())) return true;
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.caveexpansion.unceasing_anklet.sprint").withStyle(ChatFormatting.GREEN));
        lines.accept(Component.translatable("item.caveexpansion.unceasing_anklet.hunger").withStyle(ChatFormatting.AQUA));
    }
}
