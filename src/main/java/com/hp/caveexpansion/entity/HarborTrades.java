package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.HollowDepths;
import com.hp.caveexpansion.OssuarySea;
import com.hp.caveexpansion.Saltworks;
import com.hp.caveexpansion.SeaChart;
import com.hp.caveexpansion.SeaHarvest;
import com.hp.caveexpansion.TideEquipment;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.Level;

import static com.hp.caveexpansion.Saltworks.TOKEN;

final class HarborTrades {
    private final TideMerchant seller;
    private final MerchantOffers offers;
    private final boolean canChart;

    private HarborTrades(TideMerchant seller) {
        this.seller = seller;
        offers = seller.getOffers();
        canChart = seller.level().dimension() == Level.OVERWORLD && HollowDepths.seaEnabled();
    }

    static void stock(TideMerchant seller, boolean rescued) {
        new HarborTrades(seller).fill(rescued);
    }

    private void buy(ItemLike goods, int count, int coins, int uses) {
        offers.add(new MerchantOffer(new ItemCost(goods, count), new ItemStack(TOKEN.get(), coins), uses, 0, 0));
    }

    private void sell(int coins, ItemLike goods, int count, int uses) {
        offers.add(new MerchantOffer(new ItemCost(TOKEN.get(), coins), new ItemStack(goods, count), uses, 0, 0));
    }

    private void commission(int coins, ItemLike material, int count, ItemStack product, int uses) {
        offers.add(new MerchantOffer(new ItemCost(TOKEN.get(), coins), Optional.of(new ItemCost(material, count)),
                product, uses, 0, 0));
    }

    private ItemStack gear(ItemLike item, ResourceKey<Enchantment> skill, int rank) {
        var registry = seller.registryAccess().registryOrThrow(Registries.ENCHANTMENT);
        var result = new ItemStack(item);
        result.enchant(registry.getHolderOrThrow(skill), rank);
        result.enchant(registry.getHolderOrThrow(Enchantments.UNBREAKING), 2);
        return result;
    }

    private void route(String site, int coins) {
        if (canChart) offers.add(new MerchantOffer(new ItemCost(TOKEN.get(), coins), SeaChart.roll(site), 4, 0, 0));
    }

    private void draw(boolean dangerous, int count, int coins) {
        if (!canChart) return;
        var choices = SeaChart.routes(seller.level(), dangerous);
        for (int i = 0; i < count && !choices.isEmpty(); i++) {
            route(choices.remove(seller.getRandom().nextInt(choices.size())), coins);
        }
    }

    private void fill(boolean rescued) {
        switch (seller.job()) {
            case SALTER -> {
                buy(Saltworks.SALT.get(), 12, 1, 10);
                buy(Saltworks.FLOWER.get(), 5, 2, 6);
                buy(SeaHarvest.SCUTE.get(), 2, 3, 5);
                buy(SeaHarvest.HEART.get(), 1, 3, 6);
                sell(1, Saltworks.KELP.get(), 5, 8);
                sell(2, Saltworks.SAIL.get(), 5, 6);
                sell(4, Saltworks.LAMP.get(), 3, 6);
                route("evaporation_pans", 3);
            }
            case SMITH -> {
                buy(Saltworks.RAW.get(), 5, 2, 8);
                buy(Items.RAW_COPPER, 14, 1, 6);
                buy(SeaHarvest.LINK.get(), 3, 3, 5);
                sell(3, Saltworks.STEEL.get(), 3, 8);
                sell(6, Items.DIAMOND, 1, 3);
                commission(9, Saltworks.STEEL.get(), 2, gear(TideEquipment.CUTLASS.get(), Enchantments.SHARPNESS, 3), 1);
                commission(10, Saltworks.STEEL.get(), 3, gear(TideEquipment.PICKAXE.get(), Enchantments.EFFICIENCY, 3), 1);
                commission(13, Saltworks.STEEL.get(), 4,
                        gear(TideEquipment.STEEL.get(seller.getRandom().nextInt(4)).get(), Enchantments.PROTECTION, 3), 1);
                route("sunken_belfry", 8);
            }
            case COOK -> {
                buy(SeaHarvest.FILLET.get(), 3, 2, 6);
                buy(SeaHarvest.BREAM.get(), 2, 3, 6);
                buy(Saltworks.FISH.get(), 4, 2, 8);
                buy(Items.HONEY_BOTTLE, 2, 1, 4);
                sell(1, Saltworks.RATION.get(), 4, 12);
                sell(2, SeaHarvest.GRILLED.get(), 3, 8);
                sell(3, SeaHarvest.SKEWER.get(), 3, 6);
                sell(4, Saltworks.BONBON.get(), 2, 4);
                sell(6, Items.GOLDEN_APPLE, 1, 2);
            }
            case FISHER -> {
                buy(Items.COD, 7, 2, 8);
                buy(SeaHarvest.HERRING.get(), 4, 3, 6);
                buy(SeaHarvest.SAILFISH.get(), 1, 7, 3);
                buy(Items.SALMON, 6, 2, 8);
                buy(SeaHarvest.BARB.get(), 3, 2, 4);
                buy(SeaHarvest.TOOTH.get(), 2, 5, 5);
                sell(1, Items.COD, 2, 4);
                sell(2, Saltworks.FISH.get(), 3, 8);
                sell(3, Items.LEAD, 2, 3);
                sell(5, Items.NAUTILUS_SHELL, 1, 3);
                commission(6, Saltworks.CLOTH.get(), 2, gear(Items.FISHING_ROD, Enchantments.LUCK_OF_THE_SEA, 2), 1);
                commission(10, SeaHarvest.BARB.get(), 1, gear(SeaHarvest.ROD.get(), Enchantments.LUCK_OF_THE_SEA, 2), 1);
                route("jelly_nursery", 4);
            }
            case PEARLER -> {
                buy(Saltworks.NACRE.get(), 5, 2, 6);
                buy(OssuarySea.PEARL.get(), 2, 3, 8);
                buy(SeaHarvest.DEW.get(), 2, 3, 4);
                sell(2, Saltworks.LACE.get(), 4, 4);
                sell(3, Saltworks.NACRE.get(), 3, 5);
                sell(4, OssuarySea.PEARL.get(), 2, 5);
                sell(5, Items.NAME_TAG, 1, 2);
                route("crown_reef", 8);
            }
            case CARTOGRAPHER -> {
                buy(Items.PAPER, 18, 1, 8);
                buy(Items.INK_SAC, 5, 1, 6);
                buy(Saltworks.CLOTH.get(), 6, 2, 5);
                sell(2, Items.COMPASS, 1, 6);
                sell(3, Items.SPYGLASS, 1, 4);
                draw(false, 3, 4);
                draw(true, 1, 8);
            }
            case PEDDLER -> {
                buy(Saltworks.REED.get(), 16, 1, 8);
                buy(Items.EMERALD, 2, 1, 8);
                buy(Saltworks.RAW.get(), 7, 3, 5);
                buy(SeaHarvest.SPINE.get(), 6, 3, 5);
                sell(2, Saltworks.CLOTH.get(), 3, 5);
                sell(4, Items.EMERALD, 4, 6);
                sell(6, SeaHarvest.DEW.get(), 2, 4);
                sell(10, OssuarySea.HORN.get(), 1, 2);
                route("saltwind_harbor", 3);
                route("high_flotilla", 5);
            }
            case KEEPER -> {
                buy(Saltworks.LACE.get(), 9, 2, 6);
                buy(Items.GLOW_INK_SAC, 3, 2, 6);
                buy(SeaHarvest.LURE.get(), 1, 4, 6);
                sell(1, Items.TORCH, 24, 10);
                sell(2, Saltworks.LAMP.get(), 1, 8);
                sell(4, SeaHarvest.DEW.get(), 2, 4);
                commission(4, OssuarySea.PEARL.get(), 2, new ItemStack(OssuarySea.HORN.get()), 2);
                route("saltwind_harbor", 3);
                route("tide_lift", 5);
                route("tide_observatory", 8);
            }
            case DIVER -> {
                buy(Items.BONE_BLOCK, 6, 1, 6);
                buy(Saltworks.ECHO.get(), 1, 4, 4);
                buy(Items.PRISMARINE_SHARD, 8, 2, 8);
                buy(SeaHarvest.JAW.get(), 2, 4, 5);
                sell(1, Items.BRUSH, 1, 5);
                sell(5, SeaHarvest.SCUTE.get(), 2, 6);
                sell(9, Saltworks.ECHO.get(), 1, 2);
                commission(10, Saltworks.NACRE.get(), 3,
                        gear(TideEquipment.STEEL.getFirst().get(), Enchantments.RESPIRATION, 3), 2);
                route("whale_fall", 4);
                route("whalebone_cathedral", 8);
            }
            case SURVIVOR -> {
                buy(Saltworks.RATION.get(), 6, 1, 5);
                buy(Saltworks.KELP.get(), 8, 1, 5);
                buy(SeaHarvest.SKEWER.get(), 2, 1, 6);
                buy(SeaHarvest.PENNANT.get(), 1, 4, 5);
                sell(1, Items.ARROW, 12, 8);
                sell(4, Items.EXPERIENCE_BOTTLE, 4, 6);
                route("privateer_drydock", rescued ? 3 : 8);
                if (rescued) {
                    sell(5, Items.GOLDEN_APPLE, 1, 3);
                    commission(6, SeaHarvest.SCUTE.get(), 2,
                            gear(TideEquipment.STEEL.get(3).get(), Enchantments.FEATHER_FALLING, 4), 1);
                } else {
                    route("brig_wreck", 2);
                }
            }
        }
    }
}
