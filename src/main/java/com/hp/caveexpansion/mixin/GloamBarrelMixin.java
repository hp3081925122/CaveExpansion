package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.Caveexpansion;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockEntityType.class)
abstract class GloamBarrelMixin {
    // 旧版没有方块实体扩展事件，只放行暮青木桶，原版木桶的物品与战利品数据原样读写。
    @Inject(method = "isValid", at = @At("RETURN"), cancellable = true)
    private void caveexpansion$acceptGloamBarrel(BlockState state, CallbackInfoReturnable<Boolean> result) {
        if ((Object) this == BlockEntityType.BARREL && !result.getReturnValue()
                && Caveexpansion.GLOAM_BARREL.isPresent() && state.is(Caveexpansion.GLOAM_BARREL.get())) {
            result.setReturnValue(true);
        }
    }
}
