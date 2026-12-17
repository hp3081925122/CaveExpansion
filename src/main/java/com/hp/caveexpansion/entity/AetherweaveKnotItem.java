package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.TridentItem;
import net.minecraft.world.item.component.TooltipDisplay;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

public final class AetherweaveKnotItem extends Item implements ICurioItem {
    private static final TagKey<Item> CHARGE_WEAPONS =
            ItemTags.create(Identifier.fromNamespaceAndPath(MOD_ID, "aetherweave_weapons"));

    AetherweaveKnotItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.EPIC));
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) {
        return true;
    }

    public static boolean allowsFullSpeed(Player player, ItemStack weapon) {
        // 仅为蓄力动作放行，避免让同一物品的格挡、进食等动作也免减速。
        boolean charging = switch (weapon.getUseAnimation()) {
            case BOW, CROSSBOW, TRIDENT, SPEAR -> true;
            case NONE -> weapon.getItem() instanceof ProjectileWeaponItem
                    || weapon.getItem() instanceof TridentItem || weapon.is(CHARGE_WEAPONS);
            default -> false;
        };
        if (!charging) return false;
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return false;
        var charms = inventory.getStacksHandler("charm").orElse(null);
        if (charms == null) return false;
        for (int i = 0; i < charms.getSlots(); i++) {
            if (inventory.isSlotActive("charm", i)
                    && charms.getStacks().getStackInSlot(i).is(ForestMobs.AETHERWEAVE_KNOT.get())) return true;
        }
        return false;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.caveexpansion.aetherweave_knot.effect").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("item.caveexpansion.aetherweave_knot.lore")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }
}
