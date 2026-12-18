package com.hp.caveexpansion;

import com.hp.caveexpansion.client.AmberEffects;
import com.hp.caveexpansion.client.RotwoodEffects;
import com.hp.caveexpansion.entity.GiantStarMoth;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

public record AmberMotion(int id, double x, double y, double z) {
    AmberMotion(Entity entity) {
        this(entity.getId(), entity.getDeltaMovement().x, entity.getDeltaMovement().y, entity.getDeltaMovement().z);
    }

    void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(id);
        buf.writeDouble(x);
        buf.writeDouble(y);
        buf.writeDouble(z);
    }

    static AmberMotion decode(FriendlyByteBuf buf) {
        return new AmberMotion(buf.readVarInt(), buf.readDouble(), buf.readDouble(), buf.readDouble());
    }

    void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.handleMotion(this));
    }

    public record Jump(boolean pressed, boolean inAir) {
        void encode(FriendlyByteBuf buf) {
            buf.writeBoolean(pressed);
            buf.writeBoolean(inAir);
        }

        static Jump decode(FriendlyByteBuf buf) {
            return new Jump(buf.readBoolean(), buf.readBoolean());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) AmberArmor.input(player, pressed, inAir);
        }
    }

    public record MothDescent(int id, boolean pressed) {
        void encode(FriendlyByteBuf buf) {
            buf.writeVarInt(id);
            buf.writeBoolean(pressed);
        }

        static MothDescent decode(FriendlyByteBuf buf) {
            return new MothDescent(buf.readVarInt(), buf.readBoolean());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            ServerPlayer player = ctx.get().getSender();
            if (player != null && player.getVehicle() instanceof GiantStarMoth moth
                    && moth.getId() == id && moth.getControllingPassenger() == player) {
                moth.setDescending(pressed);
            }
        }
    }

    public record AxeImpact(double x, double y, double z, boolean bite) {
        void encode(FriendlyByteBuf buf) {
            buf.writeDouble(x);
            buf.writeDouble(y);
            buf.writeDouble(z);
            buf.writeBoolean(bite);
        }

        static AxeImpact decode(FriendlyByteBuf buf) {
            return new AxeImpact(buf.readDouble(), buf.readDouble(), buf.readDouble(), buf.readBoolean());
        }

        void handle(Supplier<NetworkEvent.Context> ctx) {
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientHandler.handleImpact(this));
        }
    }

    private static final class ClientHandler {
        private static void handleMotion(AmberMotion motion) {
            var level = Minecraft.getInstance().level;
            if (level == null) return;
            var entity = level.getEntity(motion.id);
            if (entity instanceof AbstractArrow arrow) {
                arrow.setDeltaMovement(motion.x, motion.y, motion.z);
                AmberEffects.track(arrow);
            } else if (entity instanceof Player player) {
                AmberEffects.step(player);
            }
        }

        private static void handleImpact(AxeImpact impact) {
            var level = Minecraft.getInstance().level;
            if (level != null) RotwoodEffects.impact(level, impact);
        }
    }
}
