package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.HollowDepths;
import java.util.stream.Stream;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.WorldDimensions;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldDimensions.class)
abstract class HollowDimensionsMixin {
    // 在存档与数据包合并后过滤，避免旧存档中保存的维度重新生效。
    @Inject(method = "keysInOrder", at = @At("RETURN"), cancellable = true)
    private static void caveexpansion$filterDimensions(CallbackInfoReturnable<Stream<ResourceKey<LevelStem>>> result) {
        if (!HollowDepths.enabled()) {
            result.setReturnValue(result.getReturnValue().filter(key -> Registries.levelStemToLevel(key) != HollowDepths.LEVEL));
        }
    }
}
