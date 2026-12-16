package com.hp.caveexpansion.entity;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class RotwoodBulwarkItem extends ShieldItem {
    static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RESIN =
            COMPONENTS.registerComponentType("resin_charge",
                    b -> b.persistent(ExtraCodecs.intRange(0, 3)).networkSynchronized(ByteBufCodecs.VAR_INT));

    RotwoodBulwarkItem(Properties props) {
        super(props.durability(560));
    }

    public static int charge(ItemStack stack) {
        return stack.getOrDefault(RESIN.get(), 0);
    }

    static void onBlock(LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getBlocked() || event.getBlockedDamage() <= 0) return;
        ItemStack shield = player.getUseItem();
        if (!shield.is(ForestMobs.ROTWOOD_BULWARK.get()) || !player.isBlocking()) return;
        var source = event.getDamageSource();
        if (!(source.getDirectEntity() instanceof LivingEntity attacker) || attacker != source.getEntity()
                || attacker == player || source.is(DamageTypeTags.IS_PROJECTILE)
                || source.is(DamageTypeTags.IS_EXPLOSION) || source.is(DamageTypes.THORNS)) return;
        int charge = charge(shield);
        if (charge == 3) {
            if (RotwoodPulse.cast(player, 0, 6)) shield.set(RESIN.get(), 0);
        } else {
            shield.set(RESIN.get(), charge + 1);
            player.level().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK,
                    SoundSource.PLAYERS, 0.5F, 1.1F + charge * 0.32F);
        }
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
        return material.is(ForestMobs.ROTWOOD_PLATE.get()) || super.isValidRepairItem(stack, material);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, lines, flag);
        lines.add(Component.translatable("item.caveexpansion.rotwood_bulwark.resin", charge(stack)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("item.caveexpansion.rotwood_bulwark.block").withStyle(ChatFormatting.GRAY));
        lines.add(Component.translatable("item.caveexpansion.rotwood_bulwark.counter").withStyle(ChatFormatting.GRAY));
    }
}
