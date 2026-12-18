package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

import static com.hp.caveexpansion.Caveexpansion.ENCHANTED_FRUIT;
import static com.hp.caveexpansion.Caveexpansion.FRUIT;
import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.MosskinTradeSite.*;

public final class WarriorTrades {
    private static final TagKey<Structure> ORDINARY = TagKey.create(Registries.STRUCTURE,
            new ResourceLocation(MOD_ID, "on_warrior_maps"));
    private static final TagKey<Structure> ELITE = TagKey.create(Registries.STRUCTURE,
            new ResourceLocation(MOD_ID, "on_warrior_elite_maps"));

    // 实物和已绘制的地图由商人的原版货单保存。只有尚未完成的定位需要临时记录。
    private final Set<String> tried = new HashSet<>();
    private long nextSearch = Long.MAX_VALUE;

    public static void supply(MerchantOffers sales, RegistryAccess registries, RandomSource random) {
        // 旧战士可能只有一张虫巢地图，原样保留它的坐标、价格和剩余次数。
        for (int i = 0; i < sales.size(); i++) {
            var offer = sales.get(i);
            if (offer.getResult().is(StarvineSilver.SWORD.get())) return;
            // 只更正旧货单中这笔锋利书，保留当天售罄状态和其他随机品。
            if (offer.getResult().is(Items.ENCHANTED_BOOK) && offer.getMaxUses() == 1
                    && offer.getBaseCostA().is(StarvineSilver.INGOT.get()) && offer.getBaseCostA().getCount() == 6
                    && offer.getCostB().is(Items.BOOK) && offer.getCostB().getCount() == 1
                    && ItemStack.matches(offer.getResult(), book(registries, StarvineSilver.INGOT.get(), 6,
                            Enchantments.SHARPNESS, 4).getResult())) {
                var replacement = book(registries, StarvineSilver.INGOT.get(), 6, Enchantments.SHARPNESS, 3);
                if (offer.isOutOfStock()) replacement.setToOutOfStock();
                sales.set(i, replacement);
            }
        }
        pick(sales, random, 2,
                sell(5, ForestMobs.ANTLER_MOSS.get(), 2, 3),
                sell(6, ForestMobs.AMBER_FUNGUS.get(), 2, 3),
                sell(7, ForestMobs.MOTH_DUST.get(), 2, 3),
                sell(8, ForestMobs.ANGLER_SPIDER_SILK.get(), 2, 3),
                sell(6, ForestMobs.GLOAM_FEATHER.get(), 2, 3),
                sell(6, ForestMobs.CLIMBER_PAD.get(), 1, 3),
                sell(6, ForestMobs.ECHO_MEMBRANE.get(), 1, 3));
        pick(sales, random, 1,
                priced(ENCHANTED_FRUIT.get(), 1, new ItemStack(ForestMobs.ROTWOOD_PLATE.get(), 3), 1),
                priced(ENCHANTED_FRUIT.get(), 2, new ItemStack(ForestMobs.BROKEN_MANDIBLE.get()), 1),
                priced(ENCHANTED_FRUIT.get(), 2, new ItemStack(ForestMobs.VENOM_WEAVER_FANG.get()), 1),
                priced(ENCHANTED_FRUIT.get(), 3, new ItemStack(ForestMobs.PARASITIC_CORE.get()), 1));
        sales.add(book(registries, StarvineSilver.INGOT.get(), 6, Enchantments.SHARPNESS, 3));
        var armor = switch (random.nextInt(4)) {
            case 0 -> StarvineSilver.HELMET.get();
            case 1 -> StarvineSilver.CHESTPLATE.get();
            case 2 -> StarvineSilver.LEGGINGS.get();
            default -> StarvineSilver.BOOTS.get();
        };
        int protection = 2 + random.nextInt(4);
        sales.add(exchange(StarvineSilver.INGOT.get(), 6, ENCHANTED_FRUIT.get(), protection - 1,
                enchanted(registries, armor, Enchantments.ALL_DAMAGE_PROTECTION, protection, Enchantments.UNBREAKING, 1 + random.nextInt(3))));
        int looting = 1 + random.nextInt(3);
        sales.add(exchange(StarvineSilver.INGOT.get(), 4, ENCHANTED_FRUIT.get(), looting,
                enchanted(registries, StarvineSilver.SWORD.get(), Enchantments.MOB_LOOTING, looting,
                        Enchantments.SHARPNESS, 2 + random.nextInt(4))));
    }

    public void start(long now) {
        tried.clear();
        nextSearch = now + 1;
    }

    public boolean due(long now) {
        return nextSearch <= now;
    }

    // 每次只查一种结构，找到的地图立即上架。单轮有次数上限，下一轮只补缺。
    public boolean draw(ServerLevel server, BlockPos origin, MerchantOffers sales, RandomSource random, int elitePrice) {
        nextSearch = Long.MAX_VALUE;
        if (!server.getServer().getWorldData().worldGenOptions().generateStructures()) return false;
        var registry = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
        Set<String> sold = new HashSet<>();
        for (var offer : sales) {
            ItemStack stack = offer.getResult();
            if (!stack.is(Items.FILLED_MAP)) continue;
            var tag = stack.getTag();
            if (tag != null) {
                var markers = tag.getList("Decorations", Tag.TAG_COMPOUND);
                for (int i = 0; i < markers.size(); i++) sold.add(markers.getCompound(i).getString("id"));
            }
        }
        var ordinary = new ArrayList<Holder<Structure>>();
        var elite = new ArrayList<Holder<Structure>>();
        int remaining = 3;
        boolean needsElite = true;
        for (var holder : registry.getTagOrEmpty(ELITE)) {
            var id = registry.getKey(holder.value());
            if (id == null) continue;
            if (sold.contains(id.toString())) needsElite = false;
            else if (!tried.contains(id.toString())) elite.add(holder);
        }
        for (var holder : registry.getTagOrEmpty(ORDINARY)) {
            var id = registry.getKey(holder.value());
            if (id == null) continue;
            // 天井只在主世界生成，避免在幽渊地界搜索不存在的出口。
            if (server.dimension() != Level.OVERWORLD && id.getPath().equals("starroot_skylight")) continue;
            if (sold.contains(id.toString())) remaining--;
            else if (!tried.contains(id.toString())) ordinary.add(holder);
        }
        boolean special = needsElite && !elite.isEmpty() && (tried.size() % 2 == 0 || remaining <= 0 || ordinary.isEmpty());
        if (!special && (remaining <= 0 || ordinary.isEmpty())) return false;
        var choices = special ? elite : ordinary;
        var target = choices.get(random.nextInt(choices.size()));
        var id = registry.getKey(target.value());
        if (id == null) return false;
        tried.add(id.toString());
        if (tried.size() < 10) nextSearch = server.getGameTime() + 10;
        var match = server.getChunkSource().getGenerator().findNearestMapStructure(
                server, HolderSet.direct(target), origin, 16, false);
        if (match == null) return false;
        BlockPos pos = match.getFirst();
        ItemStack map = MapItem.create(server, pos.getX(), pos.getZ(), (byte) 2, true, true);
        MapItem.renderBiomePreviewMap(server, map);
        MapItemSavedData.addTargetDecoration(map, pos, id.toString(), MapDecoration.Type.RED_X);
        var site = Component.translatable("structure." + id.getNamespace() + "." + id.getPath());
        var name = Component.translatable(special ? "item.caveexpansion.warrior_elite_map" : "item.caveexpansion.warrior_map", site);
        map.setHoverName(name);
        sales.add(special ? priced(StarvineSilver.INGOT.get(), elitePrice, map, 8) : priced(FRUIT.get(), 12, map, 8));
        return true;
    }
}
