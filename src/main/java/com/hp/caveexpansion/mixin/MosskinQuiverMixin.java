package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.entity.MosskinQuiverItem;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ProjectileWeaponItem.class)
abstract class MosskinQuiverMixin {
    // 原版只在实际扣弹时调用此方法，返回零会沿用原版的不可回收箭逻辑。
    @ModifyExpressionValue(method = "useAmmo", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;processAmmoUse("
                    + "Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;"
                    + "Lnet/minecraft/world/item/ItemStack;I)I"))
    private static int caveexpansion$conserveArrow(int count, ItemStack weapon, ItemStack ammo, LivingEntity shooter) {
        if (count > 0 && count <= ammo.getCount() && ammo.getItem() instanceof ArrowItem
                && shooter instanceof Player player && MosskinQuiverItem.equipped(player)
                && player.getRandom().nextInt(100) < 40) return 0;
        return count;
    }

    @ModifyExpressionValue(method = "shoot", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ProjectileWeaponItem;createProjectile("
                    + "Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;"
                    + "Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemStack;Z)"
                    + "Lnet/minecraft/world/entity/projectile/Projectile;"))
    private Projectile caveexpansion$markArrow(Projectile shot, ServerLevel level, LivingEntity shooter) {
        if (shot instanceof AbstractArrow arrow && shooter instanceof Player player && MosskinQuiverItem.equipped(player)) {
            MosskinQuiverItem.mark(arrow);
        }
        return shot;
    }
}
