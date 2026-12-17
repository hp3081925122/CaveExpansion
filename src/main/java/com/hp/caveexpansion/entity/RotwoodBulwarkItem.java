package com.hp.caveexpansion.entity;

import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.living.ShieldBlockEvent;

public final class RotwoodBulwarkItem extends Item {
    private static final int MAX_CHARGE = 3;
    private static final float PULSE_DAMAGE = 6.0F;
    private static final String RESIN_TAG = "CaveResin";

    RotwoodBulwarkItem(Properties props) {
        super(props.stacksTo(1));
    }

    public static int charge(ItemStack stack) {
        CompoundTag tag = stack.getTag();
        return tag == null ? 0 : Mth.clamp(tag.getInt(RESIN_TAG), 0, MAX_CHARGE);
    }

    private static void setCharge(ItemStack stack, int value) {
        stack.getOrCreateTag().putInt(RESIN_TAG, Mth.clamp(value, 0, MAX_CHARGE));
    }

    static void onBlock(ShieldBlockEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isCanceled() || event.getBlockedDamage() <= 0) return;
        var source = event.getDamageSource();
        if (source.getEntity() == player || source.is(DamageTypes.THORNS)) return;
        ItemStack bulwark = BulwarkCurio.equippedStack(player);
        if (bulwark.isEmpty()) return;
        int next = charge(bulwark) + 1;
        if (next >= MAX_CHARGE) {
            if (RotwoodPulse.cast(player, 0, PULSE_DAMAGE)) {
                setCharge(bulwark, 0);
            }
        } else {
            setCharge(bulwark, next);
            player.level().playSound(null, player.blockPosition(), SoundEvents.SHIELD_BLOCK,
                    SoundSource.PLAYERS, 0.5F, 1.1F + (next - 1) * 0.32F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, level, lines, flag);
        lines.add(Component.translatable("item.caveexpansion.rotwood_bulwark.resin", charge(stack)).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable("item.caveexpansion.rotwood_bulwark.effect").withStyle(ChatFormatting.GRAY));
    }
}
