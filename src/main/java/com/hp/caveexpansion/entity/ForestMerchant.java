package com.hp.caveexpansion.entity;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.level.Level;

// 交易菜单确认和交易栏更新走不同的声音回调，统一使用林地商人的应答。
abstract class ForestMerchant extends AbstractVillager {
    protected ForestMerchant(EntityType<? extends ForestMerchant> type, Level level) {
        super(type, level);
    }

    @Override
    public SoundEvent getNotifyTradeSound() {
        return ForestSounds.MERCHANT_ACCEPT.get();
    }

    @Override
    protected SoundEvent getTradeUpdatedSound(boolean valid) {
        return valid ? getNotifyTradeSound() : ForestSounds.MERCHANT_DECLINE.get();
    }

    @Override
    public void playCelebrateSound() {
        playSound(ForestSounds.MERCHANT_CELEBRATE.get(), getSoundVolume(), getVoicePitch());
    }
}
