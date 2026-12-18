package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.VenomJabPayload;
import com.hp.caveexpansion.entity.CaveSpearItem;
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
import net.neoforged.neoforge.network.PacketDistributor;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class VenomSpearClient implements IClientItemExtensions {
    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new VenomSpearClient(), ForestMobs.VENOM_SPEAR.get(), ForestMobs.STARSILVER_SPEAR.get());
    }

    @SubscribeEvent
    public static void attack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack()) return;
        var player = Minecraft.getInstance().player;
        if (player == null || player.isSpectator() || !(player.getMainHandItem().getItem() instanceof CaveSpearItem)) return;
        event.setCanceled(true);
        boolean ready = !player.isUsingItem() && player.getAttackStrengthScale(0) >= 1;
        event.setSwingHand(false);
        if (!ready) return;
        PacketDistributor.sendToServer(VenomJabPayload.INSTANCE);
        player.swing(InteractionHand.MAIN_HAND);
        player.resetAttackStrengthTicker();
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partial, float equip, float swing) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        boolean main = arm == player.getMainArm();
        // 低版本用攻击冷却驱动换手下沉，突刺时保持手臂高度，避免矛尖落到视野外。
        float lowerHand = main && swing > 0 ? 0 : equip;
        pose.translate(side * 0.56F, -0.52F - lowerHand * 0.6F, -0.72F);
        if (main && player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND) {
            float time = player.getTicksUsingItem() + partial;
            float raise = Mth.clamp(time / CaveSpearItem.RAISE, 0, 1);
            float sway = Mth.clamp((time - CaveSpearItem.DISMOUNT_END + 20) / 20, 0, 1);
            float lower = Mth.clamp((time - CaveSpearItem.PUSH_END + 20) / 40, 0, 1);
            float rest = Mth.clamp((time - CaveSpearItem.END + 5) / 5, 0, 1);
            float tremor = Mth.sin(time * 0.33F) * sway * (1 - rest);
            // 蚀毒长矛跳过起势时的横转和侧移，后续摇晃、下垂和回位共用原动作。
            boolean upright = stack.is(ForestMobs.VENOM_SPEAR.get());
            float shift = upright ? 0 : 0.1F * (raise - sway);
            float turn = upright ? 0 : -90 * Mth.clamp((raise - 0.5F) * 20, 0, 1) + 90 * sway;
            pose.translate(side * (shift + tremor * 0.01F), tremor * 0.014F, 0);
            pose.rotateAround(Axis.XP.rotationDegrees(-65 * raise - 35 * lower + 100 * rest - tremor), 0, 0.1F, 0);
            pose.rotateAround(Axis.YN.rotationDegrees(side * (turn + 3 * tremor)), side * 0.15F, 0, 0);
        } else {
            pose.translate(-side * 0.08F, -0.03F, -0.08F);
            pose.scale(0.86F, 0.86F, 0.86F);
            if (!main || swing <= 0) return true;
            float start = prepare(swing);
            float t = Mth.clamp((swing - 0.05F) / 0.15F, 0, 1) - 1;
            float thrust = 1 + 2.70158F * t * t * t + 1.70158F * t * t;
            float end = retract(swing);
            pose.translate(side * 0.1F * (start - thrust), -0.075F * (start - end), 0.65F * (start - thrust));
            pose.mulPose(Axis.XP.rotationDegrees(-70 * (start - end)));
            pose.translate(0, 0, 0.25F * (thrust - end));
        }
        return true;
    }

    // 与原版长矛的预备、前刺、停留、回收四段时间一致。
    public static float prepare(float swing) {
        return (1 - Mth.cos(Mth.PI * Mth.clamp(swing / 0.05F, 0, 1))) * 0.5F;
    }

    public static float thrust(float swing) {
        float t = Mth.clamp((swing - 0.05F) / 0.15F, 0, 1);
        return t * t;
    }

    public static float retract(float swing) {
        float t = Mth.clamp((swing - 0.4F) / 0.6F, 0, 1);
        if (t <= 0 || t >= 1) return t;
        return t < 0.5F ? (float)Math.pow(2, 20 * t - 11) : 1 - (float)Math.pow(2, 9 - 20 * t);
    }
}
