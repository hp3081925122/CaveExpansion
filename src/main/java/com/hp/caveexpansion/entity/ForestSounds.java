package com.hp.caveexpansion.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class ForestSounds {
    static final DeferredRegister<SoundEvent> EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    static final DeferredHolder<SoundEvent, SoundEvent> OSSUARY_MUSIC =
            EVENTS.register("music.ossuary_sea", SoundEvent::createVariableRangeEvent);
    static final DeferredHolder<SoundEvent, SoundEvent> SEA_DISC =
            EVENTS.register("music_disc.after_the_ebb", SoundEvent::createVariableRangeEvent);
    static final DeferredHolder<SoundEvent, SoundEvent> WHALE_SONG = sound("hymn_whale.song");
    static final DeferredHolder<SoundEvent, SoundEvent> WHALE_CALL = sound("hymn_whale.call");

    static final DeferredHolder<SoundEvent, SoundEvent> OWL_HOOT = sound("gloam_owl.hoot");
    static final DeferredHolder<SoundEvent, SoundEvent> OWL_ALARM = sound("gloam_owl.alarm");
    static final DeferredHolder<SoundEvent, SoundEvent> OWL_CALL = sound("gloam_owl.call");
    static final DeferredHolder<SoundEvent, SoundEvent> DRAKE_AWAKEN = sound("starsilver_drake.awaken");
    static final DeferredHolder<SoundEvent, SoundEvent> DRAKE_BITE_WINDUP = sound("starsilver_drake.bite_windup");
    static final DeferredHolder<SoundEvent, SoundEvent> DRAKE_BITE = sound("starsilver_drake.bite");
    static final DeferredHolder<SoundEvent, SoundEvent> DRAKE_SPIRES = sound("starsilver_drake.spires");
    static final DeferredHolder<SoundEvent, SoundEvent> DRAKE_CHARGE = sound("starsilver_drake.charge");
    static final DeferredHolder<SoundEvent, SoundEvent> DRAKE_BREATH = sound("starsilver_drake.breath");
    static final DeferredHolder<SoundEvent, SoundEvent> DRAKE_STARFALL = sound("starsilver_drake.starfall");
    static final DeferredHolder<SoundEvent, SoundEvent> DRAKE_HURT = sound("starsilver_drake.hurt");
    static final DeferredHolder<SoundEvent, SoundEvent> DRAKE_DEATH = sound("starsilver_drake.death");
    static final DeferredHolder<SoundEvent, SoundEvent> BROODMOTHER_EMERGE = sound("forest_broodmother.emerge");
    static final DeferredHolder<SoundEvent, SoundEvent> BROODMOTHER_MOLT = sound("forest_broodmother.molt");
    static final DeferredHolder<SoundEvent, SoundEvent> BROODMOTHER_CALL = sound("forest_broodmother.call");
    static final DeferredHolder<SoundEvent, SoundEvent> BROODMOTHER_QUAKE = sound("forest_broodmother.quake");
    static final DeferredHolder<SoundEvent, SoundEvent> BROODMOTHER_SWEEP = sound("forest_broodmother.sweep");
    static final DeferredHolder<SoundEvent, SoundEvent> BEETLE_CLAMP = sound("rotwood_beetle.clamp");
    static final DeferredHolder<SoundEvent, SoundEvent> BEETLE_BRACE = sound("rotwood_beetle.brace");
    static final DeferredHolder<SoundEvent, SoundEvent> BEETLE_RUSH = sound("rotwood_beetle.rush");
    static final DeferredHolder<SoundEvent, SoundEvent> GUARD_PUNCH = sound("starsilver_guard.punch");
    static final DeferredHolder<SoundEvent, SoundEvent> MERCHANT_ACCEPT = sound("forest_merchant.accept");
    static final DeferredHolder<SoundEvent, SoundEvent> MERCHANT_DECLINE = sound("forest_merchant.decline");
    static final DeferredHolder<SoundEvent, SoundEvent> MERCHANT_CELEBRATE = sound("forest_merchant.celebrate");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return EVENTS.register("entity." + name, SoundEvent::createVariableRangeEvent);
    }

    private ForestSounds() {}
}
