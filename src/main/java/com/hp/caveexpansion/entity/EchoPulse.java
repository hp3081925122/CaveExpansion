package com.hp.caveexpansion.entity;

import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID)
public record EchoPulse() implements CustomPacketPayload {
    static final EchoPulse INSTANCE = new EchoPulse();
    private static final Type<EchoPulse> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "echo_pulse"));
    private static final Map<Entity, Long> RETURNS = new WeakHashMap<>();

    @Override public Type<EchoPulse> type() { return TYPE; }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1").playToClient(TYPE, StreamCodec.<ByteBuf, EchoPulse>unit(INSTANCE),
                (payload, context) -> detect(context.player()));
    }

    // 只在使用者客户端取样一次，声波每刻向外扩散两格，不修改生物自身的发光状态。
    private static void detect(Player player) {
        RETURNS.clear();
        int range = EchoDetectorItem.RANGE;
        long now = player.level().getGameTime();
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(range))) {
            double distance = player.distanceToSqr(mob);
            if (distance <= range * range && mob.isAlive() && !mob.isInvisible()) {
                RETURNS.put(mob, now + (long) Math.ceil(Math.sqrt(distance) / 2));
            }
        }
    }

    public static boolean visible(Entity entity) {
        if (RETURNS.isEmpty()) return false;
        Long arrival = RETURNS.get(entity);
        if (arrival == null) return false;
        long elapsed = entity.level().getGameTime() - arrival;
        if (elapsed >= EchoDetectorItem.DURATION || !entity.isAlive()) RETURNS.remove(entity);
        return elapsed >= 0 && elapsed < EchoDetectorItem.DURATION && entity.isAlive() && !entity.isInvisible();
    }
}
