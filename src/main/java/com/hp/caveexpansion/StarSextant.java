package com.hp.caveexpansion;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;

final class StarSextant extends Item {
    private static final List<String> PORTS = List.of("whalebone_cathedral", "privateer_drydock", "sunken_belfry",
            "crown_reef", "tide_observatory", "tide_vault", "tide_lift", "saltwind_harbor");
    private static final String KEY = "SeaRoute";
    private static final int COST = 3;

    StarSextant(Properties properties) {
        super(properties.stacksTo(1).fireResistant().rarity(Rarity.RARE));
    }

    private static int index(ItemStack stack) {
        var data = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY);
        return Math.max(0, PORTS.indexOf(data.copyTag().getString(KEY)));
    }

    private static Component name(int number) {
        return Component.translatable("structure.caveexpansion." + PORTS.get(number));
    }

    @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (player.isSpectator() || player.getCooldowns().isOnCooldown(this)) return InteractionResultHolder.fail(stack);
        if (level.isClientSide) return InteractionResultHolder.success(stack);
        int route = index(stack);
        if (player.isShiftKeyDown()) {
            int next = (route + 1) % PORTS.size();
            CustomData.update(DataComponents.CUSTOM_DATA, stack, data -> data.putString(KEY, PORTS.get(next)));
            player.displayClientMessage(Component.translatable(getDescriptionId() + ".aim", name(next)), true);
            level.playSound(null, player.blockPosition(), SoundEvents.BOOK_PAGE_TURN, player.getSoundSource(), 0.65F, 1.24F);
            player.getCooldowns().addCooldown(this, 6);
        } else {
            if (level.dimension() != Level.OVERWORLD || !HollowDepths.seaEnabled()) {
                player.displayClientMessage(Component.translatable("message.caveexpansion.chart.away"), true);
                return InteractionResultHolder.fail(stack);
            }
            if (!player.isCreative() && !pay(player)) {
                player.displayClientMessage(Component.translatable(getDescriptionId() + ".cost", COST), true);
                return InteractionResultHolder.fail(stack);
            }
            var chart = SeaChart.roll(PORTS.get(route));
            if (!player.addItem(chart)) {
                var drop = player.drop(chart, false);
                if (drop != null) {
                    drop.setNoPickUpDelay();
                    drop.setTarget(player.getUUID());
                }
            }
            level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, player.getSoundSource(), 1, 1.15F);
            player.getCooldowns().addCooldown(this, 20);
            player.awardStat(Stats.ITEM_USED.get(this));
        }
        return InteractionResultHolder.consume(stack);
    }

    // 先核对总数，允许从多个物品格凑齐一次制图的费用。
    private static boolean pay(Player player) {
        var bag = player.getInventory();
        Item coin = Saltworks.TOKEN.get();
        if (bag.countItem(coin) < COST) return false;
        int left = COST;
        for (int i = 0; i < bag.getContainerSize() && left > 0; i++) {
            if (bag.getItem(i).is(coin)) left -= bag.removeItem(i, left).getCount();
        }
        return left == 0;
    }

    @Override public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable(getDescriptionId() + ".aim", name(index(stack))).withStyle(ChatFormatting.GOLD));
        lines.add(Component.translatable(getDescriptionId() + ".use", COST).withStyle(ChatFormatting.AQUA));
    }
}
