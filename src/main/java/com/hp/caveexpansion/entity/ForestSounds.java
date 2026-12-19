package com.hp.caveexpansion.entity;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class ForestSounds {
    static final DeferredRegister<SoundEvent> EVENTS = DeferredRegister.create(Registries.SOUND_EVENT, MOD_ID);
    static final RegistryObject<SoundEvent> OSSUARY_MUSIC =
            event("music.ossuary_sea");
    static final RegistryObject<SoundEvent> WHALE_SONG = sound("hymn_whale.song");
    static final RegistryObject<SoundEvent> WHALE_CALL = sound("hymn_whale.call");

    static final RegistryObject<SoundEvent> OWL_HOOT = sound("gloam_owl.hoot");
    static final RegistryObject<SoundEvent> OWL_ALARM = sound("gloam_owl.alarm");
    static final RegistryObject<SoundEvent> OWL_CALL = sound("gloam_owl.call");
    static final RegistryObject<SoundEvent> DRAKE_AWAKEN = sound("starsilver_drake.awaken");
    static final RegistryObject<SoundEvent> DRAKE_BITE_WINDUP = sound("starsilver_drake.bite_windup");
    static final RegistryObject<SoundEvent> DRAKE_BITE = sound("starsilver_drake.bite");
    static final RegistryObject<SoundEvent> DRAKE_SPIRES = sound("starsilver_drake.spires");
    static final RegistryObject<SoundEvent> DRAKE_CHARGE = sound("starsilver_drake.charge");
    static final RegistryObject<SoundEvent> DRAKE_BREATH = sound("starsilver_drake.breath");
    static final RegistryObject<SoundEvent> DRAKE_STARFALL = sound("starsilver_drake.starfall");
    static final RegistryObject<SoundEvent> DRAKE_HURT = sound("starsilver_drake.hurt");
    static final RegistryObject<SoundEvent> DRAKE_DEATH = sound("starsilver_drake.death");
    static final RegistryObject<SoundEvent> BROODMOTHER_EMERGE = sound("forest_broodmother.emerge");
    static final RegistryObject<SoundEvent> BROODMOTHER_MOLT = sound("forest_broodmother.molt");
    static final RegistryObject<SoundEvent> BROODMOTHER_CALL = sound("forest_broodmother.call");
    static final RegistryObject<SoundEvent> BROODMOTHER_QUAKE = sound("forest_broodmother.quake");
    static final RegistryObject<SoundEvent> BROODMOTHER_SWEEP = sound("forest_broodmother.sweep");
    static final RegistryObject<SoundEvent> BEETLE_CLAMP = sound("rotwood_beetle.clamp");
    static final RegistryObject<SoundEvent> BEETLE_BRACE = sound("rotwood_beetle.brace");
    static final RegistryObject<SoundEvent> BEETLE_RUSH = sound("rotwood_beetle.rush");
    static final RegistryObject<SoundEvent> GUARD_PUNCH = sound("starsilver_guard.punch");
    static final RegistryObject<SoundEvent> MERCHANT_ACCEPT = sound("forest_merchant.accept");
    static final RegistryObject<SoundEvent> MERCHANT_DECLINE = sound("forest_merchant.decline");
    static final RegistryObject<SoundEvent> MERCHANT_CELEBRATE = sound("forest_merchant.celebrate");

    private static RegistryObject<SoundEvent> sound(String name) {
        return event("entity." + name);
    }

    private static RegistryObject<SoundEvent> event(String key) {
        return EVENTS.register(key, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(MOD_ID, key)));
    }

    private ForestSounds() {}
}
