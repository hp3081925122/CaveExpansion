package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.EchoPulse;
import com.hp.caveexpansion.entity.VenomJabPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

/** 模组的双向网络通道。 */
public final class CaveNetwork {
    private static final String PROTOCOL = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );
    private static boolean registered;

    private CaveNetwork() {}

    public static void register() {
        if (registered) return;
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(AmberMotion.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AmberMotion::encode)
                .decoder(AmberMotion::decode)
                .consumerMainThread(AmberMotion::handle)
                .add();
        CHANNEL.messageBuilder(AmberMotion.Jump.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AmberMotion.Jump::encode)
                .decoder(AmberMotion.Jump::decode)
                .consumerMainThread(AmberMotion.Jump::handle)
                .add();
        CHANNEL.messageBuilder(AmberMotion.AxeImpact.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AmberMotion.AxeImpact::encode)
                .decoder(AmberMotion.AxeImpact::decode)
                .consumerMainThread(AmberMotion.AxeImpact::handle)
                .add();
        CHANNEL.messageBuilder(EchoPulse.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(EchoPulse::encode)
                .decoder(EchoPulse::decode)
                .consumerMainThread(EchoPulse::handle)
                .add();
        CHANNEL.messageBuilder(VenomJabPayload.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(VenomJabPayload::encode)
                .decoder(VenomJabPayload::decode)
                .consumerMainThread(VenomJabPayload::handle)
                .add();
        CHANNEL.messageBuilder(AmberMotion.MothDescent.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AmberMotion.MothDescent::encode)
                .decoder(AmberMotion.MothDescent::decode)
                .consumerMainThread(AmberMotion.MothDescent::handle)
                .add();
    }

    public static void sendToServer(Object packet) {
        CHANNEL.sendToServer(packet);
    }

    public static void sendToPlayer(ServerPlayer player, Object packet) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
    }

    public static void sendToTracking(Entity entity, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), packet);
    }

    public static void sendToTrackingAndSelf(Entity entity, Object packet) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), packet);
    }

    public static void sendToNear(ServerLevel level, double x, double y, double z, double radius, Object packet) {
        CHANNEL.send(PacketDistributor.NEAR.with(
                () -> new PacketDistributor.TargetPoint(x, y, z, radius, level.dimension())), packet);
    }
}
