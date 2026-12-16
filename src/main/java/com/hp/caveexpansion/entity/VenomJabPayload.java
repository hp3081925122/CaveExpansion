package com.hp.caveexpansion.entity;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID)
public record VenomJabPayload() implements CustomPacketPayload {
    public static final VenomJabPayload INSTANCE = new VenomJabPayload();
    private static final Type<VenomJabPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "venom_jab"));

    @Override public Type<VenomJabPayload> type() { return TYPE; }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        // 客户端只通知按键，持有物、朝向、目标与伤害全由服务端判定。
        event.registrar("1").playToServer(TYPE, StreamCodec.<ByteBuf, VenomJabPayload>unit(INSTANCE), (payload, context) -> {
            if (context.player() instanceof ServerPlayer player
                    && player.getMainHandItem().getItem() instanceof VenomSpearItem spear) {
                spear.jab(player, player.getMainHandItem());
            }
        });
    }
}
