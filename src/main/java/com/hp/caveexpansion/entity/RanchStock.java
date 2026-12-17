package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.StarvineSilver;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.ItemCost;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraft.world.item.trading.MerchantOffers;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.entity.BarrelBlockEntity;

import static com.hp.caveexpansion.Caveexpansion.*;

final class RanchStock {
    private record Product(String key, ItemLike price, int cost, ItemStack result, boolean staple) {
        Product(String key, int cost, ItemLike result, boolean staple) {
            this(key, FRUIT.get(), cost, new ItemStack(result), staple);
        }
    }

    // 在物品完成注册后才构造目录。每个牧养人的成交流水记在对应货桶上。
    private static final List<Product> GOODS = List.of(
            new Product("Moss", 3, ForestMobs.ANTLER_MOSS.get(), true),
            new Product("Mushroom", 4, ForestMobs.AMBER_FUNGUS.get(), true),
            new Product("Dust", 6, ForestMobs.MOTH_DUST.get(), true),
            new Product("Loach", 8, ForestMobs.LOACH_BUCKET.get(), true),
            new Product("Fruit", Items.APPLE, 6, new ItemStack(FRUIT.get()), true),
            new Product("Leaves", 1, LEAVES.get(), false),
            new Product("Moonbell", 3, MOONBELL.get(), false),
            new Product("Gills", 3, GILLS.get(), false),
            new Product("Amethyst", 4, Items.AMETHYST_SHARD, false),
            new Product("Silver", 12, StarvineSilver.RAW.get(), false),
            new Product("RareFruit", 32, ENCHANTED_FRUIT.get(), false),
            new Product("BrownMushroom", 2, Items.BROWN_MUSHROOM, false),
            new Product("GlowBerries", 2, Items.GLOW_BERRIES, false));

    private final Mosskin keeper;
    final BlockPos pos;
    final int quota;
    private final List<Product> displayed = new ArrayList<>();
    private long day;
    private BarrelBlockEntity sessionBarrel;
    private MerchantOffers session;

    RanchStock(Mosskin keeper, BlockPos pos, int quota) {
        this.keeper = keeper;
        this.pos = pos.immutable();
        this.quota = quota;
    }

    BarrelBlockEntity barrel() {
        var level = keeper.level();
        if (!level.isLoaded(pos) || !(level.getBlockEntity(pos) instanceof BarrelBlockEntity barrel)) return null;
        return barrel.getPersistentData().getBooleanOr("CaveRanchStore", false) ? barrel : null;
    }

    static int count(BarrelBlockEntity barrel, ItemStack product) {
        int n = 0;
        for (int i = 0; i < barrel.getContainerSize(); i++) {
            ItemStack stored = barrel.getItem(i);
            if (ItemStack.isSameItemSameComponents(stored, product)) n += stored.getCount();
        }
        return n;
    }

    static boolean takeOne(BarrelBlockEntity barrel, ItemStack product) {
        for (int i = 0; i < barrel.getContainerSize(); i++) {
            if (ItemStack.isSameItemSameComponents(barrel.getItem(i), product)) {
                return !barrel.removeItem(i, 1).isEmpty();
            }
        }
        return false;
    }

    static boolean room(BarrelBlockEntity barrel) {
        for (int i = 0; i < barrel.getContainerSize(); i++) {
            if (barrel.getItem(i).isEmpty()) return true;
        }
        return false;
    }

    // 先合并同类货物。卸货途中被漏斗或玩家占满时，剩余的货保留在牧养人手里。
    static void store(BarrelBlockEntity barrel, ItemStack cargo) {
        int empty = -1;
        for (int i = 0; i < barrel.getContainerSize() && !cargo.isEmpty(); i++) {
            ItemStack stack = barrel.getItem(i);
            if (stack.isEmpty()) {
                if (empty < 0) empty = i;
            } else if (ItemStack.isSameItemSameComponents(stack, cargo)) {
                int moved = Math.min(barrel.getMaxStackSize(stack) - stack.getCount(), cargo.getCount());
                if (moved > 0) {
                    barrel.setItem(i, stack.copyWithCount(stack.getCount() + moved));
                    cargo.shrink(moved);
                }
            }
        }
        if (empty >= 0 && !cargo.isEmpty()) {
            barrel.setItem(empty, cargo.copy());
            cargo.shrink(cargo.getCount());
        }
    }

    private int available(BarrelBlockEntity barrel, Product product) {
        int sold = barrel.getPersistentData().getIntOr("CaveRanchSold" + product.key, 0);
        return sold >= quota ? 0 : Math.min(quota - sold, count(barrel, product.result));
    }

    MerchantOffers open() {
        sessionBarrel = barrel();
        displayed.clear();
        session = new MerchantOffers();
        if (sessionBarrel == null) return session;
        day = keeper.level().getOverworldClockTime() / 24000;
        CompoundTag ledger = sessionBarrel.getPersistentData();
        if (ledger.getLongOr("CaveRanchDay", -1L) != day) {
            ledger.putLong("CaveRanchDay", day);
            for (var product : GOODS) ledger.remove("CaveRanchSold" + product.key);
            sessionBarrel.setChanged();
        }
        for (var product : GOODS) {
            int remaining = available(sessionBarrel, product);
            if (!product.staple && remaining == 0) continue;
            var offer = new MerchantOffer(new ItemCost(product.price, product.cost), product.result.copy(),
                    Math.max(1, remaining), 0, 0);
            if (remaining == 0) offer.setToOutOfStock();
            session.add(offer);
            displayed.add(product);
        }
        return session;
    }

    // 原版在处理点击和快速移动前通过 getTradingPlayer 检查菜单。不能等取走结果后才发现货物已被漏斗取走。
    boolean valid() {
        if (sessionBarrel == null || sessionBarrel != barrel() || keeper.level().getOverworldClockTime() / 24000 != day) return false;
        for (int i = 0; i < displayed.size(); i++) {
            var offer = session.get(i);
            if (available(sessionBarrel, displayed.get(i)) != offer.getMaxUses() - offer.getUses()) return false;
        }
        return true;
    }

    void sold(MerchantOffer offer) {
        if (session == null) return;
        int index = session.indexOf(offer);
        if (index < 0 || sessionBarrel == null) return;
        Product product = displayed.get(index);
        if (!takeOne(sessionBarrel, product.result)) return;
        CompoundTag ledger = sessionBarrel.getPersistentData();
        String key = "CaveRanchSold" + product.key;
        ledger.putInt(key, ledger.getIntOr(key, 0) + 1);
        if (product.price == Items.APPLE) {
            ledger.putInt("CaveRanchFeed", ledger.getIntOr("CaveRanchFeed", 0) + product.cost);
        }
        sessionBarrel.setChanged();
    }

    void close() {
        sessionBarrel = null;
        session = null;
        displayed.clear();
    }
}
