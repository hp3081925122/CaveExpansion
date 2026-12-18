package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

final class HollowCondition implements ICondition {
    private static final MapCodec<HollowCondition> CODEC = MapCodec.unit(new HollowCondition());

    static void register(IEventBus bus) {
        var conditions = DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, Caveexpansion.MOD_ID);
        conditions.register("hollow_depths", () -> CODEC);
        conditions.register(bus);
    }

    @Override public boolean test(IContext context) { return HollowDepths.enabled(); }
    @Override public MapCodec<? extends ICondition> codec() { return CODEC; }
}
