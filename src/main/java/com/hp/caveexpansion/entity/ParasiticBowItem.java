package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

public final class ParasiticBowItem extends BowItem {
    ParasiticBowItem(Properties properties) {
        super(properties.durability(384).enchantable(1));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.caveexpansion.parasitic_bow.mark",
                ParasitismEffect.DURATION / 20).withStyle(ChatFormatting.AQUA));
        lines.accept(Component.translatable("item.caveexpansion.parasitic_bow.heal",
                ParasitismEffect.INTERVAL / 20, ParasitismEffect.HEAL_PERCENT).withStyle(ChatFormatting.GREEN));
    }
}
