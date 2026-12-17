package com.hp.caveexpansion.client;

import com.hp.caveexpansion.AetherAmber;
import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.RotwoodMandibleItem;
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
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import org.hp.hpslib.camera.HpsCameraShake;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class RotwoodMandibleClient implements IClientItemExtensions {
    private static final int CLEAVE_TICKS = 8, CANCEL_TICKS = 5;
    private static boolean wasCharging, wasPrimed;
    private static float releasedCharge;
    private static int cleaveTicks, cancelTicks;

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new RotwoodMandibleClient(), ForestMobs.ROTWOOD_MANDIBLE.get(), AetherAmber.MANDIBLE.get());
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (player == null) {
            wasCharging = false;
            cleaveTicks = cancelTicks = 0;
            return;
        }
        boolean charging = player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND
                && player.getUseItem().getItem() instanceof RotwoodMandibleItem;
        if (charging) {
            int used = player.getTicksUsingItem();
            float u = Mth.clamp((float) used / RotwoodMandibleItem.WINDUP, 0, 1);
            releasedCharge = u * u * (3 - 2 * u);
            wasPrimed = used >= RotwoodMandibleItem.WINDUP;
            cleaveTicks = cancelTicks = 0;
        } else if (wasCharging) {
            if (wasPrimed && player.swinging && player.swingingArm == InteractionHand.MAIN_HAND) {
                cleaveTicks = CLEAVE_TICKS;
                cancelTicks = 0;
                HpsCameraShake.shake(player.getMainHandItem().is(AetherAmber.MANDIBLE.get()) ? 0.14F : 0.28F, 6);
            } else if (releasedCharge > 0.05F) {
                cancelTicks = CANCEL_TICKS;
                cleaveTicks = 0;
            }
        } else {
            if (cleaveTicks > 0) cleaveTicks--;
            if (cancelTicks > 0) cancelTicks--;
        }
        wasCharging = charging;
    }

    private static void applyRaisedPose(PoseStack pose, int side, float charge, float lock, float tremor) {
        pose.translate(side * (0.06F * charge + 0.003F * tremor),
                0.23F * charge + 0.024F * lock + 0.004F * tremor,
                0.13F * charge + 0.018F * lock);
        pose.rotateAround(Axis.XP.rotationDegrees(26.0F * charge + 4.5F * lock + 1.0F * tremor), 0, -0.22F, 0);
        pose.rotateAround(Axis.ZP.rotationDegrees(side * (-10.0F * charge - 1.8F * lock - 0.6F * tremor)), 0, -0.22F, 0);
        pose.mulPose(Axis.YP.rotationDegrees(side * (8.0F * charge)));
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partial, float equip, float swing) {
        if (arm != player.getMainArm()) return false;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        boolean charging = player.isUsingItem() && player.getUsedItemHand() == InteractionHand.MAIN_HAND
                && player.getUseItem() == stack;

        if (charging) {
            // 从原版默认持物坐标连续起手，向右上肩侧沉稳仰举蓄力，避免投矛动作的突兀瞬移与拉伸变形。
            pose.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);
            float time = player.getTicksUsingItem() + partial;
            float u = Mth.clamp(time / RotwoodMandibleItem.WINDUP, 0, 1);
            float charge = u * u * (3 - 2 * u);
            float over = Math.max(0, time - RotwoodMandibleItem.WINDUP);
            float lock = over > 0 && over < 6 ? Mth.sin(over * Mth.PI / 6) * (1 - over / 6) : 0;
            float tremor = over > 0 ? Mth.sin(over * 0.9F) * Math.min(1, over / 4) : 0;
            applyRaisedPose(pose, side, charge, lock, tremor);
            return true;
        }

        if (cleaveTicks > 0) {
            if (stack.is(AetherAmber.MANDIBLE.get())) {
                // 过肩前掷，手腕向内翻转后回收，投掷时不沿用砸地的停顿。
                float t = CLEAVE_TICKS - cleaveTicks + partial;
                float reach = 1 - Mth.clamp(t / 2.5F, 0, 1);
                float back = Mth.clamp((t - 2.5F) / (CLEAVE_TICKS - 2.5F), 0, 1);
                float raised = reach * reach;
                float follow = 1 - raised - back * back * (3 - 2 * back);
                pose.translate(side * 0.56F, -0.52F, -0.72F);
                applyRaisedPose(pose, side, raised, 0, 0);
                pose.translate(-side * 0.17F * follow, -0.09F * follow, -0.48F * follow);
                pose.rotateAround(Axis.XP.rotationDegrees(-53 * follow), 0, -0.22F, 0);
                pose.mulPose(Axis.ZP.rotationDegrees(side * 33 * follow));
                return true;
            }
            // 松手释放裂木穿根时，直接从高举过肩位垂直重劈向地面并短暂压实顿帧，再沉稳回正。
            pose.translate(side * 0.56F, -0.52F, -0.72F);
            float t = CLEAVE_TICKS - cleaveTicks + partial;
            if (t < 2.2F) {
                float rev = 1 - Mth.clamp(t / 2.2F, 0, 1);
                float chop = 1 - rev * rev * rev;
                pose.translate(side * Mth.lerp(chop, 0.06F, -0.1F),
                        Mth.lerp(chop, 0.23F, -0.34F),
                        Mth.lerp(chop, 0.13F, -0.18F));
                pose.rotateAround(Axis.XP.rotationDegrees(Mth.lerp(chop, 26.0F, -68.0F)), 0, -0.22F, 0);
                pose.rotateAround(Axis.ZP.rotationDegrees(side * Mth.lerp(chop, -10.0F, 12.0F)), 0, -0.22F, 0);
                pose.mulPose(Axis.YP.rotationDegrees(side * Mth.lerp(chop, 8.0F, -14.0F)));
            } else if (t < 3.6F) {
                pose.translate(side * -0.1F, -0.34F, -0.18F);
                pose.rotateAround(Axis.XP.rotationDegrees(-68.0F), 0, -0.22F, 0);
                pose.rotateAround(Axis.ZP.rotationDegrees(side * 12.0F), 0, -0.22F, 0);
                pose.mulPose(Axis.YP.rotationDegrees(side * -14.0F));
            } else {
                float u = Mth.clamp((t - 3.6F) / (CLEAVE_TICKS - 3.6F), 0, 1);
                float rec = 1 - u * u * (3 - 2 * u);
                pose.translate(side * -0.1F * rec, -0.34F * rec, -0.18F * rec);
                pose.rotateAround(Axis.XP.rotationDegrees(-68.0F * rec), 0, -0.22F, 0);
                pose.rotateAround(Axis.ZP.rotationDegrees(side * 12.0F * rec), 0, -0.22F, 0);
                pose.mulPose(Axis.YP.rotationDegrees(side * -14.0F * rec));
            }
            return true;
        }

        if (cancelTicks > 0) {
            // 未蓄满提前松手时平滑放下重斧，避免跳帧回位。
            pose.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);
            float u = Mth.clamp((CANCEL_TICKS - cancelTicks + partial) / CANCEL_TICKS, 0, 1);
            float remain = releasedCharge * (1 - u * u * (3 - 2 * u));
            applyRaisedPose(pose, side, remain, 0, 0);
            return true;
        }
        return false;
    }
}
