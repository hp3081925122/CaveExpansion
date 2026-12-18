package com.hp.caveexpansion.compat.jade;

import com.hp.caveexpansion.Caveexpansion;
import com.hp.caveexpansion.entity.GiantStarMoth;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import snownee.jade.api.EntityAccessor;
import snownee.jade.api.IEntityComponentProvider;
import snownee.jade.api.ITooltip;
import snownee.jade.api.IWailaClientRegistration;
import snownee.jade.api.IWailaPlugin;
import snownee.jade.api.WailaPlugin;
import snownee.jade.api.config.IPluginConfig;

@WailaPlugin(Caveexpansion.MOD_ID)
public final class MothJadePlugin implements IWailaPlugin {
    @Override
    public void registerClient(IWailaClientRegistration registration) {
        registration.registerEntityComponent(Stats.INSTANCE, GiantStarMoth.class);
    }

    private enum Stats implements IEntityComponentProvider {
        INSTANCE;

        private static final ResourceLocation UID = ResourceLocation.fromNamespaceAndPath(Caveexpansion.MOD_ID, "giant_star_moth");
        private static final String KEY = "jade.caveexpansion.giant_star_moth.";

        @Override
        public ResourceLocation getUid() { return UID; }

        @Override
        public void appendTooltip(ITooltip tooltip, EntityAccessor accessor, IPluginConfig config) {
            if (!(accessor.getEntity() instanceof GiantStarMoth moth)) return;
            if (!accessor.showDetails()) {
                tooltip.add(Component.translatable(KEY + "hint"));
                return;
            }
            tooltip.add(Component.translatable(KEY + "time", moth.flightSeconds()));
            tooltip.add(Component.translatable(KEY + "recovery", number(moth.recoveryRate(), 100)));
            tooltip.add(Component.translatable(KEY + "speed", number(moth.flightSpeed(), 10)));
        }

        private static String number(double value, int scale) {
            long scaled = Math.round(value * scale);
            return scaled % scale == 0 ? Long.toString(scaled / scale) : Double.toString((double) scaled / scale);
        }
    }
}
