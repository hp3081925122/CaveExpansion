package com.hp.caveexpansion;

import com.hp.caveexpansion.client.AmberEffects;
import com.hp.caveexpansion.client.RotwoodEffects;
import com.hp.caveexpansion.entity.GiantStarMoth;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID)
public record AmberMotion(int id, double x, double y, double z) implements CustomPacketPayload {
    private static final Type<AmberMotion> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "amber_motion"));

    AmberMotion(Entity entity) {
        this(entity.getId(), entity.getDeltaMovement().x, entity.getDeltaMovement().y, entity.getDeltaMovement().z);
    }

    @Override public Type<AmberMotion> type() { return TYPE; }

    public record Jump(boolean pressed, boolean inAir) implements CustomPacketPayload {
        private static final Type<Jump> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "amber_jump"));
        @Override public Type<Jump> type() { return TYPE; }
    }

    public record MothDescent(int id, boolean pressed) implements CustomPacketPayload {
        private static final Type<MothDescent> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "moth_descent"));
        @Override public Type<MothDescent> type() { return TYPE; }
    }

    public record AxeImpact(double x, double y, double z, boolean bite) implements CustomPacketPayload {
        private static final Type<AxeImpact> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(MOD_ID, "aether_axe_impact"));
        @Override public Type<AxeImpact> type() { return TYPE; }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar = event.registrar("1");
        registrar.playToServer(MothDescent.TYPE, StreamCodec.composite(ByteBufCodecs.VAR_INT, MothDescent::id,
                        ByteBufCodecs.BOOL, MothDescent::pressed, MothDescent::new),
                (key, context) -> {
                    var player = context.player();
                    if (player.getVehicle() instanceof GiantStarMoth moth
                            && moth.getId() == key.id && moth.getControllingPassenger() == player) {
                        moth.setDescending(key.pressed);
                    }
                });
        registrar.playToClient(AxeImpact.TYPE, StreamCodec.composite(
                ByteBufCodecs.DOUBLE, AxeImpact::x, ByteBufCodecs.DOUBLE, AxeImpact::y,
                ByteBufCodecs.DOUBLE, AxeImpact::z, ByteBufCodecs.BOOL, AxeImpact::bite, AxeImpact::new),
                (impact, context) -> RotwoodEffects.impact(context.player().level(), impact));
        registrar.playToClient(TYPE, StreamCodec.composite(ByteBufCodecs.VAR_INT, AmberMotion::id,
                ByteBufCodecs.DOUBLE, AmberMotion::x, ByteBufCodecs.DOUBLE, AmberMotion::y,
                ByteBufCodecs.DOUBLE, AmberMotion::z, AmberMotion::new), (motion, context) -> {
            var entity = context.player().level().getEntity(motion.id);
            if (entity instanceof AbstractArrow arrow) {
                arrow.setDeltaMovement(motion.x, motion.y, motion.z);
                AmberEffects.track(arrow);
            } else if (entity instanceof net.minecraft.world.entity.player.Player player) {
                AmberEffects.step(player);
            }
        });
        registrar.playToServer(Jump.TYPE, StreamCodec.composite(ByteBufCodecs.BOOL, Jump::pressed,
                        ByteBufCodecs.BOOL, Jump::inAir, Jump::new),
                (key, context) -> {
                    if (context.player() instanceof ServerPlayer player) AmberArmor.input(player, key.pressed, key.inAir);
                });
    }
}
