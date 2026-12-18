package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.HollowDepths;
import java.util.Optional;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.players.PlayerList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(PlayerList.class)
abstract class HollowLoginMixin {
    @Inject(method = "loadPlayerData", at = @At("RETURN"))
    private void caveexpansion$restoreSpawn(CallbackInfoReturnable<Optional<CompoundTag>> result) {
        CompoundTag data = result.getReturnValue().orElse(null);
        if (data == null || !HollowDepths.disabledDimension(data.getStringOr("Dimension", ""))) return;
        // 不复用洞穴坐标，让原版登录流程在主世界选择安全出生点。
        data.putString("Dimension", "minecraft:overworld");
        data.remove("Pos");
        data.remove("Motion");
        data.remove("fall_distance");
    }
}
