package com.hp.caveexpansion.entity;

import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;

// 交易菜单确认和交易栏更新走不同的声音回调，统一使用林地商人的应答。
abstract class ForestMerchant extends AbstractVillager {
    protected ForestMerchant(EntityType<? extends ForestMerchant> type, Level level) {
        super(type, level);
    }

    // 旧存档的背包和交易中可能仍有带说明的地图，只隐藏本模组写入的三种说明。
    static void hideLegacyMapHints(ItemTooltipEvent event) {
        if (!event.getItemStack().is(Items.FILLED_MAP)) return;
        event.getToolTip().removeIf(line -> line.getContents() instanceof TranslatableContents text
                && switch (text.getKey()) {
                    case "item.caveexpansion.warrior_map.hint", "item.caveexpansion.broodmother_map.hint",
                            "item.caveexpansion.mosslight_village_map.hint" -> true;
                    default -> false;
                });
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
