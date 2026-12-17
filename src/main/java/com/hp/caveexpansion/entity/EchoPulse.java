package com.hp.caveexpansion.entity;

import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record EchoPulse() {
    public static final EchoPulse INSTANCE = new EchoPulse();
    private static final Map<Entity, Long> RETURNS = new WeakHashMap<>();

    public void encode(FriendlyByteBuf buf) {}

    public static EchoPulse decode(FriendlyByteBuf buf) {
        return INSTANCE;
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.handle());
    }

    private static final class ClientHandler {
        private static void handle() {
            Player player = Minecraft.getInstance().player;
            if (player != null) detect(player);
        }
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
