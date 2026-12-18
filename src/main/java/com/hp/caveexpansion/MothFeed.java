package com.hp.caveexpansion;

import net.minecraft.world.item.ItemStack;

// 计数单独保存，避免外部调整属性后意外重置喂养次数。
public enum MothFeed {
    FRUIT("MothFruit", 5),
    SILVER("MothSilver", 5),
    ESSENCE("MothEssence", 4),
    AMBER("MothAmber", 1);

    public final String key;
    public final int limit;

    MothFeed(String key, int limit) {
        this.key = key;
        this.limit = limit;
    }

    public static MothFeed of(ItemStack stack) {
        if (stack.is(Caveexpansion.ENCHANTED_FRUIT.get().asItem())) return FRUIT;
        if (stack.is(StarvineSilver.INGOT.get())) return SILVER;
        if (stack.is(AetherAmber.SHARD.get())) return AMBER;
        if (stack.getItem() instanceof LifeEssenceItem) return ESSENCE;
        return null;
    }
}
