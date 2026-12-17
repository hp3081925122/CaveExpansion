package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

public final class MosskinQuiverItem extends Item {
    private static final String BOOSTED = "caveexpansion:quiver_arrow";

    MosskinQuiverItem(Properties properties) {
        super(properties.stacksTo(1));
    }

    static void giveTo(ServerPlayer player) {
        var gift = new ItemStack(ForestMobs.QUIVER.get());
        if (!player.addItem(gift)) {
            var drop = player.drop(gift, false);
            if (drop != null) {
                drop.setNoPickUpDelay();
                drop.setTarget(player.getUUID());
            }
        }
        player.sendSystemMessage(Component.translatable("message.caveexpansion.freed_mosskin_archer.thanks"));
    }

    public static boolean equipped(Player player) {
        return QuiverCurio.equipped(player);
    }

    public static void mark(AbstractArrow arrow) {
        arrow.getPersistentData().putBoolean(BOOSTED, true);
    }

    static void onDamage(LivingIncomingDamageEvent event) {
        // 发射时记录佩戴状态，命中时对包含暴击和附魔的箭伤结算一次。
        if (event.getSource().getDirectEntity() instanceof AbstractArrow arrow
                && arrow.getPersistentData().getBooleanOr(BOOSTED, false)) {
            event.setAmount(event.getAmount() * 1.2F);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        lines.accept(Component.translatable("item.caveexpansion.mosskin_quiver.damage").withStyle(ChatFormatting.AQUA));
        lines.accept(Component.translatable("item.caveexpansion.mosskin_quiver.save").withStyle(ChatFormatting.AQUA));
    }
}
