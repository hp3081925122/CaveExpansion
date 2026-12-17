package com.hp.caveexpansion.entity;

import java.util.function.Supplier;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

public record VenomJabPayload() {
    public static final VenomJabPayload INSTANCE = new VenomJabPayload();

    public void encode(FriendlyByteBuf buf) {}

    public static VenomJabPayload decode(FriendlyByteBuf buf) {
        return INSTANCE;
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        // 客户端只通知按键，持有物、朝向、目标与伤害全由服务端判定。
        ServerPlayer player = ctx.get().getSender();
        if (player != null && player.getMainHandItem().getItem() instanceof VenomSpearItem spear) {
            spear.jab(player, player.getMainHandItem());
        }
    }
}
