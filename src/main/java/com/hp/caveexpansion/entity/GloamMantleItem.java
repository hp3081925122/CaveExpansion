package com.hp.caveexpansion.entity;

import java.util.function.Consumer;
import net.minecraft.ChatFormatting;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.phys.Vec3;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;

public final class GloamMantleItem extends Item implements ICurioItem {
    GloamMantleItem(Properties properties) {
        super(properties.stacksTo(1).rarity(Rarity.RARE));
    }

    @Override
    public boolean canEquipFromUse(SlotContext slot, ItemStack stack) { return true; }

    public static boolean equipped(Player player) {
        var inventory = CuriosApi.getCuriosInventory(player).orElse(null);
        if (inventory == null) return false;
        var back = inventory.getStacksHandler("back").orElse(null);
        if (back == null) return false;
        for (int i = 0; i < back.getSlots(); i++) {
            if (inventory.isSlotActive("back", i) && back.getStacks().getStackInSlot(i).is(ForestMobs.GLOAM_MANTLE.get())) {
                return true;
            }
        }
        return false;
    }

    public static boolean airborne(Player player) {
        return !player.onGround() && player.isAlive() && !player.getAbilities().flying && !player.isSpectator() && !player.isPassenger()
                && !player.isInWater() && !player.isInLava() && !player.isFallFlying() && !player.onClimbable()
                && !player.hasEffect(MobEffects.LEVITATION);
    }

    // 只引导水平方向，不向上抬升，也不触发鞘翅飞行状态。
    public static void glide(Player player) {
        Vec3 velocity = player.getDeltaMovement();
        if (velocity.y >= 0 || !airborne(player)) return;
        Vec3 forward = Vec3.directionFromRotation(0, player.getYRot());
        double speed = Math.min(0.55, Math.max(0.32, velocity.horizontalDistance()));
        Vec3 steering = velocity.lerp(forward.scale(speed), 0.18);
        player.setDeltaMovement(steering.x, Math.max(velocity.y, -0.075), steering.z);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> lines, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, lines, flag);
        lines.accept(Component.translatable("item.caveexpansion.gloam_mantle.effect").withStyle(ChatFormatting.GRAY));
        lines.accept(Component.translatable("item.caveexpansion.gloam_mantle.glide").withStyle(ChatFormatting.AQUA));
    }
}
