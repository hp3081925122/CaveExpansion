package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.CaveSpearItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.model.effects.SpearAnimations;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class VenomSpearClient implements IClientItemExtensions {
    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new VenomSpearClient(), ForestMobs.VENOM_SPEAR.get(), ForestMobs.STARSILVER_SPEAR.get());
    }

    @Override
    public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm, ItemStack stack,
                                           float partial, float equip, float swing) {
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        boolean main = arm == player.getMainArm();
        pose.translate(side * 0.56F, -0.52F - equip * 0.6F, -0.72F);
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
            if (main && swing > 0) SpearAnimations.firstPersonAttack(swing, pose, side, arm);
        }
        return true;
    }
}
