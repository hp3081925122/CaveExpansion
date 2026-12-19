package com.hp.caveexpansion.entity;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.resources.ResourceLocation;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

// 在通用设置的主线程任务中统一注册，避免并行写入原版条件表。
final class ForestTriggers {
    static final PlayerTrigger MOSSKIN_TRADE = new PlayerTrigger(new ResourceLocation(MOD_ID, "mosskin_trade"));
    static final PlayerTrigger WARRIOR_YIELD = new PlayerTrigger(new ResourceLocation(MOD_ID, "warrior_yield"));
    static final PlayerTrigger MOTH_TRAINED = new PlayerTrigger(new ResourceLocation(MOD_ID, "moth_trained"));
    static final PlayerTrigger MOTH_PRESERVED = new PlayerTrigger(new ResourceLocation(MOD_ID, "moth_preserved"));
    static final PlayerTrigger ARCHER_RESCUED = new PlayerTrigger(new ResourceLocation(MOD_ID, "archer_rescued"));

    private ForestTriggers() {}

    static void register() {
        CriteriaTriggers.register(MOSSKIN_TRADE);
        CriteriaTriggers.register(WARRIOR_YIELD);
        CriteriaTriggers.register(MOTH_TRAINED);
        CriteriaTriggers.register(MOTH_PRESERVED);
        CriteriaTriggers.register(ARCHER_RESCUED);
    }
}
