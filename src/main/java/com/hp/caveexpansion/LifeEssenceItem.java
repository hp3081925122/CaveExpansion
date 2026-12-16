package com.hp.caveexpansion;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class LifeEssenceItem extends Item {
    static final int FULL = 100;
    static final int INTERVAL = 40;
    static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    static final DeferredHolder<DataComponentType<?>, DataComponentType<Float>> VITALITY =
            COMPONENTS.registerComponentType("vitality", builder -> builder
                    .persistent(Codec.floatRange(0, FULL)).networkSynchronized(ByteBufCodecs.FLOAT));

    LifeEssenceItem(Properties properties) {
        super(properties.stacksTo(1));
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
        float progress = stack.getOrDefault(VITALITY.get(), 0F);
        float next = drain(player, progress);
        if (next > progress) stack.set(VITALITY.get(), next);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        int progress = stack.getOrDefault(VITALITY.get(), 0F).intValue();
        lines.add(Component.translatable("item.caveexpansion.life_essence.progress", progress, FULL)
                .withStyle(progress == FULL ? ChatFormatting.GREEN : ChatFormatting.AQUA));
    }
}
