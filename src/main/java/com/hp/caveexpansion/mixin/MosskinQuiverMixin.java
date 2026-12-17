package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.MosskinQuiverItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(BowItem.class)
abstract class MosskinQuiverMixin {
    // 1.20.1 弓箭在 releaseUsing 中通过 isInfinite 决定是否免消耗并设为不可回收。
    @Redirect(method = "releaseUsing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ArrowItem;isInfinite(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)Z",
            remap = false))
    private boolean caveexpansion$conserveArrow(ArrowItem arrowItem, ItemStack arrowStack, ItemStack bowStack, Player player) {
        if (arrowItem.isInfinite(arrowStack, bowStack, player)) return true;
        return MosskinQuiverItem.equipped(player) && player.getRandom().nextInt(100) < 40;
    }

    @Redirect(method = "releaseUsing", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/BowItem;customArrow(Lnet/minecraft/world/entity/projectile/AbstractArrow;)Lnet/minecraft/world/entity/projectile/AbstractArrow;",
            remap = false))
    private AbstractArrow caveexpansion$markArrow(BowItem bow, AbstractArrow arrow,
                                                  ItemStack stack, Level level, LivingEntity entity, int timeLeft) {
        AbstractArrow result = bow.customArrow(arrow);
        if (entity instanceof Player player && MosskinQuiverItem.equipped(player)) {
            MosskinQuiverItem.mark(result);
        }
        return result;
    }
}
