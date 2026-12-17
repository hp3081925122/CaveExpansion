package com.hp.caveexpansion;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

final class LifeEssenceItem extends Item {
    static final int FULL = 100;
    static final int INTERVAL = 40;
    static final String VITALITY_TAG = "CaveVitality";

    LifeEssenceItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    static float vitality(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0F : Mth.clamp(tag.getFloat(VITALITY_TAG), 0F, FULL);
    }

    static void setVitality(ItemStack stack, float value) {
        float clamped = Mth.clamp(value, 0F, FULL);
        stack.getOrCreateTag().putFloat(VITALITY_TAG, clamped >= FULL - 0.0001F ? (float) FULL : clamped);
    }

    // 矿石与背包共用结算。吸收盾和免疫不提供进度，减伤后的零头保留到下一次。
    static float drain(LivingEntity target, float progress) {
        if (progress >= FULL || !target.isAlive() || target.isSpectator() || target instanceof ArmorStand
                || target instanceof Player player && player.isCreative()) return progress;
        float before = target.getHealth();
        float amount = Math.min(1, (FULL - progress) / 2);
        if (!target.hurt(target.damageSources().magic(), amount)) return progress;
        float loss = Math.max(0, before - target.getHealth());
        if (loss == 0) return progress;
        float total = progress + loss * 2;
        return total >= FULL - 0.0001F ? FULL : total;
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity owner, int slot, boolean selected) {
        if (level.isClientSide || !(owner instanceof Player player) || player.tickCount % INTERVAL != 0) return;
        float progress = vitality(stack);
        float next = drain(player, progress);
        if (next > progress) setVitality(stack, next);
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        int progress = (int) vitality(stack);
        lines.add(Component.translatable("item.caveexpansion.life_essence.progress", progress, FULL)
                .withStyle(progress == FULL ? ChatFormatting.GREEN : ChatFormatting.AQUA));
    }
}
