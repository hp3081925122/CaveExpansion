package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.Mosskin.Craft;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;

import static com.hp.caveexpansion.Caveexpansion.ALGAE;
import static com.hp.caveexpansion.Caveexpansion.ENCHANTED_FRUIT;
import static com.hp.caveexpansion.Caveexpansion.FRUIT;

public enum MosskinTradeSite {
    VILLAGE("mosslight_village"), HAMLET("canopy_hamlet"), MINE("mosslight_mine"), MARKET("canopy_market"),
    RANCH("mosskin_ranch"), CARAVAN("traveling_caravan");

    public final String id;

    MosskinTradeSite(String id) {
        this.id = id;
    }

    public static MosskinTradeSite defaultFor(Craft craft) {
        return craft == Craft.MINER ? MINE : VILLAGE;
    }

    public static MosskinTradeSite byId(String id, Craft craft) {
        for (var site : values()) if (site.id.equals(id)) return site;
        return defaultFor(craft);
    }

    public int ranchQuota() {
        return this == MARKET ? 3 : this == HAMLET || this == RANCH ? 2 : 1;
    }

    public MerchantOffers createOffers(Craft craft, RegistryAccess registries) {
        // 每名商人独立持有交易次数，不能在同职业居民间共用交易对象。
        var offers = new MerchantOffers();
        if (craft == Craft.FISHER) {
            offers.add(sell(2, Items.COD, 1, 1));
            offers.add(sell(3, Items.SALMON, 1, 1));
            offers.forEach(MerchantOffer::setToOutOfStock);
            offers.add(sell(5, Items.FISHING_ROD, 1, 2));
            offers.add(sell(8, ForestMobs.LOACH_BUCKET.get(), 1, 1));
            offers.add(barter(Items.INK_SAC, 4, FRUIT.get(), 2, 3));
            return offers;
        }
        offers.addAll(switch (this) {
            case RANCH -> village(craft);
            case CARAVAN -> market(craft);
            case VILLAGE -> village(craft);
            case HAMLET -> hamlet(craft);
            case MINE -> mine();
            case MARKET -> market(craft);
        });
        // 附魔书只在对应摊位出售，保留普通星灯果货单。
        switch (this) {
            case VILLAGE -> {
                if (craft == Craft.LAPIDARY) offers.add(book(registries, 2, Enchantments.UNBREAKING, 3));
            }
            case HAMLET -> {
                if (craft == Craft.WEAVER) offers.add(book(registries, 2, Enchantments.FEATHER_FALLING, 4));
            }
            case MINE -> offers.add(book(registries, 4, Enchantments.FORTUNE, 3));
            case MARKET -> {
                if (craft == Craft.LAPIDARY) offers.add(book(registries, 6, Enchantments.MENDING, 1));
            }
        }
        return offers;
    }

    private static MerchantOffer book(RegistryAccess registries, int fruit, ResourceKey<Enchantment> key, int level) {
        var enchantment = registries.registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
        var result = EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, level));
        return new MerchantOffer(new ItemCost(ENCHANTED_FRUIT.get(), fruit), Optional.of(new ItemCost(Items.BOOK, 1)),
                result, 1, 0, 0);
    }

    private static List<MerchantOffer> village(Craft craft) {
        return switch (craft) {
            case HERDER, FISHER -> List.of();
            case FORAGER -> List.of(
                    sell(2, ForestMobs.AMBER_STEW.get(), 1),
                    sell(4, Items.BAKED_POTATO, 8),
                    sell(6, Items.BONE_MEAL, 12),
                    barter(Items.BROWN_MUSHROOM, 6, FRUIT.get(), 4, 6));
            case WEAVER -> List.of(
                    sell(4, Items.STRING, 8),
                    sell(6, Items.LEATHER, 3),
                    sell(8, Items.WHITE_BED, 1),
                    sell(10, Items.LEAD, 2));
            case LAPIDARY -> List.of(
                    sell(4, ALGAE.get(), 8),
                    sell(6, Items.AMETHYST_SHARD, 4),
                    sell(8, Items.CLOCK, 1),
                    sell(10, Items.COMPASS, 1));
            case MINER -> mine();
        };
    }

    private static List<MerchantOffer> hamlet(Craft craft) {
        return switch (craft) {
            case HERDER, FISHER -> List.of();
            case FORAGER -> List.of(
                    sell(3, Items.GLASS_BOTTLE, 8),
                    sell(5, Items.HONEY_BOTTLE, 2),
                    potion(12, Potions.LONG_SLOW_FALLING),
                    barter(Items.GLOW_BERRIES, 8, FRUIT.get(), 4, 6));
            case WEAVER -> List.of(
                    sell(4, Items.LADDER, 16),
                    sell(6, Items.SCAFFOLDING, 24),
                    craft(12, ForestMobs.CLIMBER_PAD.get(), 1, ForestMobs.CLIMBING_GLOVES.get()),
                    craft(24, ForestMobs.ANGLER_SPIDER_SILK.get(), 2, ForestMobs.SILK_GRAPPLE.get()));
            case LAPIDARY -> List.of(
                    sell(5, Items.LANTERN, 4),
                    sell(8, Items.SPYGLASS, 1),
                    potion(12, Potions.LONG_NIGHT_VISION),
                    craft(20, ForestMobs.ECHO_MEMBRANE.get(), 1, ForestMobs.ECHO_DETECTOR.get()));
            case MINER -> mine();
        };
    }

    private static List<MerchantOffer> mine() {
        return List.of(
                sell(3, Items.TORCH, 16),
                sell(6, Items.RAIL, 16),
                sell(10, Items.IRON_PICKAXE, 1),
                sell(12, Items.WATER_BUCKET, 1),
                craft(20, StarvineSilver.RAW.get(), 2, StarvineSilver.PICKAXE.get()),
                barter(Items.RAW_COPPER, 8, Items.POWERED_RAIL, 4, 3));
    }

    private static List<MerchantOffer> market(Craft craft) {
        return switch (craft) {
            case HERDER, FISHER -> List.of();
            case FORAGER -> List.of(
                    sell(4, Items.COOKED_BEEF, 4),
                    sell(8, Items.GOLDEN_CARROT, 4),
                    potion(12, Potions.STRONG_HEALING),
                    sell(24, Items.GOLDEN_APPLE, 1, 1));
            case WEAVER -> List.of(
                    sell(4, Items.ARROW, 16),
                    sell(10, Items.FIREWORK_ROCKET, 8),
                    sell(16, Items.SADDLE, 1, 2),
                    sell(20, Items.NAME_TAG, 1, 2));
            case LAPIDARY -> List.of(
                    sell(8, Items.BOOKSHELF, 2),
                    sell(12, Items.EXPERIENCE_BOTTLE, 4, 2),
                    sell(16, Items.ENDER_PEARL, 1, 2),
                    craft(24, Items.ENDER_EYE, 1, Items.ENDER_CHEST));
            case MINER -> List.of(
                    sell(8, Items.OBSIDIAN, 4),
                    sell(12, Items.BLAST_FURNACE, 1),
                    potion(16, Potions.LONG_FIRE_RESISTANCE),
                    craft(24, StarvineSilver.INGOT.get(), 2, StarvineSilver.FURNACE.get()));
        };
    }

    private static MerchantOffer sell(int fruit, ItemLike result, int count) {
        return sell(fruit, result, count, 6);
    }

    private static MerchantOffer sell(int fruit, ItemLike result, int count, int uses) {
        return barter(FRUIT.get(), fruit, result, count, uses);
    }

    private static MerchantOffer barter(ItemLike payment, int price, ItemLike result, int count, int uses) {
        return new MerchantOffer(new ItemCost(payment, price), new ItemStack(result, count), uses, 0, 0);
    }

    private static MerchantOffer craft(int fruit, ItemLike material, int amount, ItemLike result) {
        return new MerchantOffer(new ItemCost(FRUIT.get(), fruit), Optional.of(new ItemCost(material, amount)),
                new ItemStack(result), 1, 0, 0);
    }

    private static MerchantOffer potion(int fruit, Holder<Potion> potion) {
        return new MerchantOffer(new ItemCost(FRUIT.get(), fruit),
                PotionContents.createItemStack(Items.POTION, potion), 3, 0, 0);
    }
}
