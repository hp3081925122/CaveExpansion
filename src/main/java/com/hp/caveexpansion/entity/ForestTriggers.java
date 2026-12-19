package com.hp.caveexpansion.entity;

import java.util.function.Supplier;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.critereon.PlayerTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

// 只有原版条件无法区分成功与失败的行为，才在结算时单独触发。
final class ForestTriggers {
    static final DeferredRegister<CriterionTrigger<?>> TYPES = DeferredRegister.create(Registries.TRIGGER_TYPE, MOD_ID);

    static final Supplier<PlayerTrigger> MOSSKIN_TRADE = TYPES.register("mosskin_trade", PlayerTrigger::new);
    static final Supplier<PlayerTrigger> WARRIOR_YIELD = TYPES.register("warrior_yield", PlayerTrigger::new);
    static final Supplier<PlayerTrigger> MOTH_TRAINED = TYPES.register("moth_trained", PlayerTrigger::new);
    static final Supplier<PlayerTrigger> MOTH_PRESERVED = TYPES.register("moth_preserved", PlayerTrigger::new);
    static final Supplier<PlayerTrigger> ARCHER_RESCUED = TYPES.register("archer_rescued", PlayerTrigger::new);

    private ForestTriggers() {}
}
