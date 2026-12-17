package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.MosskinQuiverItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CrossbowItem.class)
abstract class CrossbowQuiverMixin {
    // 1.20.1 弩装填时通过 creative 标志决定是否免消耗箭矢并沿用不可回收逻辑。
    @ModifyVariable(method = "loadProjectile", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private static boolean caveexpansion$conserveCrossbowArrow(boolean creative, LivingEntity shooter,
                                                               ItemStack crossbow, ItemStack ammo,
                                                               boolean hasAmmo, boolean isCreative) {
        if (creative) return true;
        return ammo.getItem() instanceof ArrowItem && shooter instanceof Player player
                && MosskinQuiverItem.equipped(player) && player.getRandom().nextInt(100) < 40;
    }

    @Inject(method = "getArrow", at = @At("RETURN"))
    private static void caveexpansion$markCrossbowArrow(Level level, LivingEntity shooter, ItemStack crossbow,
                                                        ItemStack ammo, CallbackInfoReturnable<AbstractArrow> cir) {
        if (shooter instanceof Player player && MosskinQuiverItem.equipped(player)) {
            MosskinQuiverItem.mark(cir.getReturnValue());
        }
    }
}
