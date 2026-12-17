package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class RotwoodBulwarkItem extends Item {
    private static final int MAX_CHARGE = 3;
    private static final float PULSE_DAMAGE = 6.0F;
    static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MOD_ID);
    private static final DeferredHolder<DataComponentType<?>, DataComponentType<Integer>> RESIN =
            COMPONENTS.registerComponentType("resin_charge",
                    b -> b.persistent(ExtraCodecs.intRange(0, MAX_CHARGE)).networkSynchronized(ByteBufCodecs.VAR_INT));

    RotwoodBulwarkItem(Properties props) {
        super(props.stacksTo(1));
    }

    public static int charge(ItemStack stack) {
        return stack.getOrDefault(RESIN.get(), 0);
    }

    static void onBlock(LivingShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || !event.getBlocked() || event.getBlockedDamage() <= 0) return;
        var source = event.getDamageSource();
        if (source.getEntity() == player || source.is(DamageTypes.THORNS)) return;
        ItemStack bulwark = BulwarkCurio.equippedStack(player);
        if (bulwark.isEmpty()) return;
        int next = charge(bulwark) + 1;
        if (next >= MAX_CHARGE) {
            if (RotwoodPulse.cast(player, 0, PULSE_DAMAGE)) {
                bulwark.set(RESIN.get(), 0);
            }
        } else {
            bulwark.set(RESIN.get(), next);
            player.level().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK.value(),
                    SoundSource.PLAYERS, 0.5F, 1.1F + (next - 1) * 0.32F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.caveexpansion.rotwood_bulwark.resin", charge(stack)).withStyle(ChatFormatting.GOLD));
        lines.accept(Component.translatable("item.caveexpansion.rotwood_bulwark.effect").withStyle(ChatFormatting.GRAY));
    }
}
