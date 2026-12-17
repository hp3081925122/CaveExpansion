package com.hp.caveexpansion;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID)
public record AmberMotion(int id, double x, double y, double z) implements CustomPacketPayload {
    public static final Type<AmberMotion> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MOD_ID, "amber_motion"));
    public static final StreamCodec<ByteBuf, AmberMotion> CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, AmberMotion::id,
            ByteBufCodecs.DOUBLE, AmberMotion::x,
            ByteBufCodecs.DOUBLE, AmberMotion::y,
            ByteBufCodecs.DOUBLE, AmberMotion::z,
            AmberMotion::new);

    AmberMotion(Entity entity) {
        this(entity.getId(), entity.getDeltaMovement().x, entity.getDeltaMovement().y, entity.getDeltaMovement().z);
    }

    @Override public Type<AmberMotion> type() { return TYPE; }

    public record Jump(boolean pressed, boolean inAir) implements CustomPacketPayload {
        public static final Type<Jump> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MOD_ID, "amber_jump"));
        public static final StreamCodec<ByteBuf, Jump> CODEC = StreamCodec.composite(
                ByteBufCodecs.BOOL, Jump::pressed,
                ByteBufCodecs.BOOL, Jump::inAir,
                Jump::new);

        @Override public Type<Jump> type() { return TYPE; }
    }

    public record AxeImpact(double x, double y, double z, boolean bite) implements CustomPacketPayload {
        public static final Type<AxeImpact> TYPE = new Type<>(Identifier.fromNamespaceAndPath(MOD_ID, "aether_axe_impact"));
        public static final StreamCodec<ByteBuf, AxeImpact> CODEC = StreamCodec.composite(
                ByteBufCodecs.DOUBLE, AxeImpact::x,
                ByteBufCodecs.DOUBLE, AxeImpact::y,
                ByteBufCodecs.DOUBLE, AxeImpact::z,
                ByteBufCodecs.BOOL, AxeImpact::bite,
                AxeImpact::new);

        @Override public Type<AxeImpact> type() { return TYPE; }
    }

    public static void handleJump(Jump key, IPayloadContext context) {
        if (context.player() instanceof ServerPlayer player) AmberArmor.input(player, key.pressed, key.inAir);
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        // 客户端处理器改由客户端 RegisterClientPayloadHandlersEvent 绑定，避免服务端类加载客户端渲染类。
        registrar.playToClient(AxeImpact.TYPE, AxeImpact.CODEC);
        registrar.playToClient(TYPE, CODEC);
        registrar.playToServer(Jump.TYPE, Jump.CODEC, AmberMotion::handleJump);
    }
}
