package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.Mosskin.Craft;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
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

    public MerchantOffers createOffers(Craft craft, RegistryAccess registries, RandomSource random) {
        // 每名商人独立持有交易次数，不能在同职业居民间共用交易对象。
        var offers = new MerchantOffers();
        if (craft == Craft.FISHER) {
            offers.add(sell(2, Items.COD, 1, 1));
            offers.add(sell(3, Items.SALMON, 1, 1));
            offers.forEach(MerchantOffer::setToOutOfStock);
            pick(offers, random, 2,
                    sell(2, Items.KELP, 8),
                    sell(3, Items.LILY_PAD, 4),
                    sell(4, Items.CAMPFIRE, 1),
                    sell(8, ForestMobs.LOACH_BUCKET.get(), 1, 1));
            offers.add(priced(FRUIT.get(), 8, enchanted(registries, Items.FISHING_ROD,
                    Enchantments.LURE, 2, Enchantments.UNBREAKING, 2), 1));
            offers.add(barter(ForestMobs.ANGLER_SPIDER_SILK.get(), 2, FRUIT.get(), 4, 3));
            offers.add(barter(Items.INK_SAC, 4, FRUIT.get(), 2, 3));
            return offers;
        }
        switch (this) {
            case VILLAGE, RANCH -> village(offers, craft, random, registries);
            case HAMLET -> hamlet(offers, craft, random, registries);
            case MINE -> mine(offers, random, registries);
            case MARKET, CARAVAN -> market(offers, craft, random, registries);
        }
        // 收购不占抽选名额，售价高于回收价，避免跨摊循环兑换。
        switch (craft) {
            case FORAGER -> {
                offers.add(barter(ForestMobs.ANTLER_MOSS.get(), 3, FRUIT.get(), 3, 3));
                offers.add(barter(ForestMobs.AMBER_FUNGUS.get(), 2, FRUIT.get(), 3, 3));
            }
            case WEAVER -> {
                offers.add(barter(ForestMobs.ANGLER_SPIDER_SILK.get(), 2, FRUIT.get(), 5, 3));
                offers.add(barter(ForestMobs.GLOAM_FEATHER.get(), 2, FRUIT.get(), 4, 3));
                offers.add(barter(ForestMobs.CLIMBER_PAD.get(), 2, FRUIT.get(), 5, 3));
            }
            case LAPIDARY -> {
                offers.add(barter(ForestMobs.ECHO_MEMBRANE.get(), 2, FRUIT.get(), 5, 3));
                offers.add(barter(ForestMobs.MOTH_DUST.get(), 3, FRUIT.get(), 6, 3));
                if (this == VILLAGE) offers.add(barter(Items.AMETHYST_SHARD, 4, FRUIT.get(), 3, 3));
            }
            case MINER -> {
                offers.add(barter(ForestMobs.ROTWOOD_PLATE.get(), 3, FRUIT.get(), 6, 3));
                offers.add(barter(StarvineSilver.RAW.get(), 2, FRUIT.get(), 8, 3));
            }
        }
        // 附魔书只在对应摊位出售，保留普通星灯果货单。
        switch (this) {
            case VILLAGE -> {
                if (craft == Craft.LAPIDARY) offers.add(book(registries, ENCHANTED_FRUIT.get(), 2, Enchantments.UNBREAKING, 3));
            }
            case HAMLET -> {
                if (craft == Craft.WEAVER) offers.add(book(registries, ENCHANTED_FRUIT.get(), 2, Enchantments.FEATHER_FALLING, 4));
            }
            case MINE -> offers.add(book(registries, ENCHANTED_FRUIT.get(), 3, Enchantments.FORTUNE, 3));
            case MARKET -> {
                if (craft == Craft.LAPIDARY) offers.add(book(registries, ENCHANTED_FRUIT.get(), 5, Enchantments.MENDING, 1));
            }
        }
        return offers;
    }

    static MerchantOffer book(RegistryAccess registries, ItemLike payment, int price, ResourceKey<Enchantment> key, int level) {
        var enchantment = registries.registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(key);
        return exchange(payment, price, Items.BOOK, 1,
                EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, level)));
    }

    static ItemStack enchanted(RegistryAccess registries, ItemLike item, ResourceKey<Enchantment> first,
                               int level, ResourceKey<Enchantment> second, int extra) {
        var result = new ItemStack(item);
        result.enchant(registries.registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(first), level);
        result.enchant(registries.registryOrThrow(Registries.ENCHANTMENT).getHolderOrThrow(second), extra);
        return result;
    }

    static MerchantOffer exchange(ItemLike payment, int price, ItemLike material, int amount, ItemStack result) {
        return new MerchantOffer(new ItemCost(payment, price), Optional.of(new ItemCost(material, amount)),
                result, 1, 0, 0);
    }

    static MerchantOffer priced(ItemLike payment, int price, ItemStack result, int uses) {
        return new MerchantOffer(new ItemCost(payment, price), result, uses, 0, 0);
    }

    // 逐项按剩余名额抽取，每笔至多入选一次，保留货单中的价格顺序。
    static void pick(MerchantOffers offers, RandomSource random, int count, MerchantOffer... pool) {
        for (int i = 0; i < pool.length && count > 0; i++) {
            if (random.nextInt(pool.length - i) < count) {
                offers.add(pool[i]);
                count--;
            }
        }
    }

    private void village(MerchantOffers offers, Craft craft, RandomSource random, RegistryAccess registries) {
        switch (craft) {
            case FORAGER -> {
                offers.add(sell(2, ForestMobs.AMBER_STEW.get(), 1));
                pick(offers, random, 2,
                        sell(2, Items.MUSHROOM_STEW, 1),
                        sell(3, Items.BREAD, 6),
                        sell(4, Items.BAKED_POTATO, 8),
                        sell(5, Items.PUMPKIN_PIE, 3),
                        sell(6, Items.BONE_MEAL, 12));
                offers.add(barter(Items.BROWN_MUSHROOM, 6, FRUIT.get(), 4, 6));
            }
            case WEAVER -> pick(offers, random, 4,
                    sell(4, Items.STRING, 8),
                    sell(4, Items.WHITE_WOOL, 8),
                    sell(5, Items.SHEARS, 1),
                    sell(6, Items.LEATHER, 3),
                    sell(6, Items.LOOM, 1),
                    sell(8, Items.WHITE_BED, 1),
                    sell(10, Items.LEAD, 2));
            case LAPIDARY -> pick(offers, random, 4,
                    sell(4, ALGAE.get(), 8),
                    sell(4, Items.CALCITE, 12),
                    sell(6, Items.AMETHYST_SHARD, 4),
                    sell(6, Items.QUARTZ, 6),
                    sell(8, Items.TINTED_GLASS, 4),
                    sell(8, Items.CLOCK, 1),
                    sell(10, Items.COMPASS, 1));
            case MINER -> mine(offers, random, registries);
        }
    }

    private void hamlet(MerchantOffers offers, Craft craft, RandomSource random, RegistryAccess registries) {
        switch (craft) {
            case FORAGER -> {
                pick(offers, random, 3,
                        sell(2, Items.COOKIE, 8),
                        sell(3, Items.GLASS_BOTTLE, 8),
                        sell(3, Items.APPLE, 4),
                        sell(4, Items.COOKED_CHICKEN, 4),
                        sell(5, Items.HONEY_BOTTLE, 2),
                        potion(12, Potions.LONG_SLOW_FALLING));
                offers.add(barter(Items.GLOW_BERRIES, 8, FRUIT.get(), 4, 6));
            }
            case WEAVER -> {
                pick(offers, random, 2,
                        sell(3, Items.WHITE_CARPET, 12),
                        sell(4, Items.LADDER, 16),
                        sell(5, Items.LIME_WOOL, 8),
                        sell(6, Items.SCAFFOLDING, 24),
                        sell(8, Items.BOW, 1));
                offers.add(craft(8, ForestMobs.CLIMBER_PAD.get(), 1, ForestMobs.CLIMBING_GLOVES.get()));
                offers.add(craft(16, ForestMobs.ANGLER_SPIDER_SILK.get(), 2, ForestMobs.SILK_GRAPPLE.get()));
            }
            case LAPIDARY -> {
                pick(offers, random, 3,
                        sell(4, Items.BLUE_STAINED_GLASS, 8),
                        sell(5, Items.LANTERN, 4),
                        sell(6, Items.GLOWSTONE, 4),
                        sell(8, Items.SPYGLASS, 1),
                        sell(10, Items.SEA_LANTERN, 2),
                        potion(12, Potions.LONG_NIGHT_VISION));
                offers.add(craft(12, ForestMobs.ECHO_MEMBRANE.get(), 1, ForestMobs.ECHO_DETECTOR.get()));
            }
            case MINER -> mine(offers, random, registries);
        }
    }

    private void mine(MerchantOffers offers, RandomSource random, RegistryAccess registries) {
        pick(offers, random, 4,
                sell(3, Items.TORCH, 16),
                sell(4, Items.COAL, 8),
                sell(6, Items.RAIL, 16),
                sell(6, Items.IRON_SHOVEL, 1),
                sell(8, Items.MINECART, 1),
                sell(10, Items.IRON_PICKAXE, 1),
                sell(12, Items.WATER_BUCKET, 1));
        ItemStack pickaxe = this == MINE
                ? enchanted(registries, StarvineSilver.PICKAXE.get(), Enchantments.EFFICIENCY, 3, Enchantments.UNBREAKING, 2)
                : new ItemStack(StarvineSilver.PICKAXE.get());
        offers.add(exchange(FRUIT.get(), 20, StarvineSilver.RAW.get(), 2, pickaxe));
        offers.add(barter(Items.RAW_COPPER, 8, Items.POWERED_RAIL, 4, 3));
    }

    private void market(MerchantOffers offers, Craft craft, RandomSource random, RegistryAccess registries) {
        int count = this == CARAVAN ? 3 : 4;
        switch (craft) {
            case FORAGER -> {
                var food = new ArrayList<>(List.of(
                        sell(4, Items.COOKED_BEEF, 4),
                        sell(5, Items.COOKED_PORKCHOP, 5),
                        sell(6, Items.RABBIT_STEW, 1),
                        sell(8, Items.GOLDEN_CARROT, 4),
                        sell(8, Items.GLISTERING_MELON_SLICE, 3),
                        sell(24, Items.GOLDEN_APPLE, 1, 1)));
                if (this == CARAVAN) {
                    // 治疗药水不可堆叠，分两次交付，每天共八颗果换两瓶。
                    offers.add(potion(4, Potions.STRONG_HEALING, 2));
                } else {
                    food.add(potion(12, Potions.STRONG_HEALING));
                }
                pick(offers, random, count, food.toArray(MerchantOffer[]::new));
            }
            case WEAVER -> {
                pick(offers, random, count,
                        sell(4, Items.ARROW, 16),
                        sell(8, Items.SHIELD, 1),
                        sell(10, Items.FIREWORK_ROCKET, 8),
                        this == CARAVAN ? sell(12, Items.CROSSBOW, 1)
                            : priced(FRUIT.get(), 16, enchanted(registries, Items.CROSSBOW,
                                    Enchantments.QUICK_CHARGE, 2, Enchantments.UNBREAKING, 2), 1),
                        sell(12, Items.LEATHER_HORSE_ARMOR, 1),
                        sell(16, Items.SADDLE, 1, 2),
                        sell(20, Items.NAME_TAG, 1, 2));
                if (this == CARAVAN) {
                    var key = switch (random.nextInt(3)) {
                        case 0 -> Enchantments.POWER;
                        case 1 -> Enchantments.PROTECTION;
                        default -> Enchantments.EFFICIENCY;
                    };
                    offers.add(book(registries, FRUIT.get(), 12, key, 3));
                }
            }
            case LAPIDARY -> {
                pick(offers, random, count - 1,
                        sell(4, Items.LAPIS_LAZULI, 8),
                        sell(6, Items.AMETHYST_BLOCK, 4),
                        sell(8, Items.BOOKSHELF, 2),
                        sell(8, Items.GLOW_ITEM_FRAME, 2),
                        sell(10, Items.EXPERIENCE_BOTTLE, 6, 2),
                        sell(12, Items.ENDER_PEARL, 2, 2));
                offers.add(craft(24, Items.ENDER_EYE, 1, Items.ENDER_CHEST));
            }
            case MINER -> {
                pick(offers, random, count - 1,
                        sell(8, Items.OBSIDIAN, 4),
                        sell(10, Items.IRON_AXE, 1),
                        sell(10, Items.HOPPER, 1),
                        sell(12, Items.BLAST_FURNACE, 1),
                        potion(16, Potions.LONG_FIRE_RESISTANCE),
                        sell(20, Items.ANVIL, 1));
                offers.add(craft(18, StarvineSilver.INGOT.get(), 2, StarvineSilver.FURNACE.get()));
            }
        }
    }

    private static MerchantOffer sell(int fruit, ItemLike result, int count) {
        return sell(fruit, result, count, 6);
    }

    static MerchantOffer sell(int fruit, ItemLike result, int count, int uses) {
        return barter(FRUIT.get(), fruit, result, count, uses);
    }

    private static MerchantOffer barter(ItemLike payment, int price, ItemLike result, int count, int uses) {
        return priced(payment, price, new ItemStack(result, count), uses);
    }

    private static MerchantOffer craft(int fruit, ItemLike material, int amount, ItemLike result) {
        return exchange(FRUIT.get(), fruit, material, amount, new ItemStack(result));
    }

    private static MerchantOffer potion(int fruit, Holder<Potion> potion) {
        return potion(fruit, potion, 3);
    }

    private static MerchantOffer potion(int fruit, Holder<Potion> potion, int uses) {
        return priced(FRUIT.get(), fruit, PotionContents.createItemStack(Items.POTION, potion), uses);
    }
}
