package com.hp.caveexpansion.entity;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

public final class ParasiticBowItem extends BowItem {
    static final String ARROW_TAG = "CaveParasiticArrow";

    ParasiticBowItem(Properties properties) {
        super(properties.durability(384));
    }

    @Override
    public AbstractArrow customArrow(AbstractArrow arrow) {
        arrow.getPersistentData().putBoolean(ARROW_TAG, true);
        return arrow;
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("item.caveexpansion.parasitic_bow.mark",
                ParasitismEffect.DURATION / 20).withStyle(ChatFormatting.AQUA));
        lines.add(Component.translatable("item.caveexpansion.parasitic_bow.heal",
                ParasitismEffect.INTERVAL / 20, ParasitismEffect.HEAL_PERCENT).withStyle(ChatFormatting.GREEN));
    }
}
