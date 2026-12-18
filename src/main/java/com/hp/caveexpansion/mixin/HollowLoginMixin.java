package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.HollowDepths;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
abstract class HollowLoginMixin {
    // 玩家构造时原版已经选好了主世界出生位置，读取存档后才会被旧坐标覆盖。
    @Unique private Vec3 caveexpansion$spawn;

    @Inject(method = "load", at = @At("HEAD"))
    private void caveexpansion$rememberSpawn(ServerPlayer player, CallbackInfoReturnable<Optional<CompoundTag>> result) {
        caveexpansion$spawn = player.position();
    }

    @Inject(method = "load", at = @At("RETURN"))
    private void caveexpansion$restoreSpawn(ServerPlayer player, CallbackInfoReturnable<Optional<CompoundTag>> result) {
        CompoundTag data = result.getReturnValue().orElse(null);
        if (data == null || !HollowDepths.disabledDimension(data.getString("Dimension"))) return;
        data.putString("Dimension", "minecraft:overworld");
        // 登录阶段尚未创建连接，使用原版构造玩家时同样的带朝向定位方法。
        player.moveTo(caveexpansion$spawn.x, caveexpansion$spawn.y, caveexpansion$spawn.z,
                player.getYRot(), player.getXRot());
        com.mojang.logging.LogUtils.getLogger().debug("[Cave Expansion] Restored Overworld spawn after disabling Hollow Depths");
        player.setDeltaMovement(Vec3.ZERO);
        player.fallDistance = 0;
    }
}
