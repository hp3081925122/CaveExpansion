package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.VenomJabPayload;
import com.hp.caveexpansion.entity.VenomSpearItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class VenomSpearClient implements IClientItemExtensions {
    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new VenomSpearClient(), ForestMobs.VENOM_SPEAR.get());
    }

    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || !(player.getMainHandItem().getItem() instanceof VenomSpearItem)) return;
        event.setCanceled(true);
        boolean ready = !player.isUsingItem() && player.getAttackStrengthScale(0) >= 1;
        event.setSwingHand(ready);
        if (!ready) return;
        ClientPacketDistributor.sendToServer(VenomJabPayload.INSTANCE);
        player.resetAttackStrengthTicker();
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partial, float equip, float swing) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        boolean main = arm == player.getMainArm();
        pose.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);
        if (main && player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
            float time = player.getTicksUsingItem() + partial;
            float raise = Mth.clamp(time / VenomSpearItem.RAISE, 0, 1);
            float sway = Mth.clamp((time - VenomSpearItem.DISMOUNT_END + 20) / 20, 0, 1);
            float lower = Mth.clamp((time - VenomSpearItem.PUSH_END + 20) / 40, 0, 1);
            float rest = Mth.clamp((time - VenomSpearItem.END + 5) / 5, 0, 1);
            float tremor = Mth.sin(time * 0.33F) * sway * (1 - rest);
            pose.translate(side * (0.1F * (raise - sway) + tremor * 0.01F), tremor * 0.014F, 0);
            pose.rotateAround(Axis.XP.rotationDegrees(-65 * raise - 35 * lower + 100 * rest - tremor), 0, 0.1F, 0);
            pose.rotateAround(Axis.YN.rotationDegrees(side * (-90 * Mth.clamp((raise - 0.5F) * 20, 0, 1)
                    + 90 * sway + 3 * tremor)), side * 0.15F, 0, 0);
        } else {
            pose.translate(-side * 0.08F, -0.03F, -0.08F);
            pose.scale(0.86F, 0.86F, 0.86F);
            if (!main || swing <= 0) return true;
            float start = Mth.clamp(swing / 0.1F, 0, 1);
            float thrust = Mth.clamp((swing - 0.1F) / 0.22F, 0, 1);
            float end = Mth.clamp((swing - 0.4F) / 0.6F, 0, 1);
            pose.translate(side * 0.1F * (start - thrust), -0.075F * (start - end), 0.65F * (start - thrust));
            pose.mulPose(Axis.XP.rotationDegrees(-70 * (start - end)));
            pose.translate(0, 0, 0.25F * (thrust - end));
        }
        return true;
    }
}
