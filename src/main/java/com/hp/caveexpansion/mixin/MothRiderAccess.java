package com.hp.caveexpansion.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

// 读取原版骑乘输入包在服务端写入的跳跃状态。
@Mixin(LivingEntity.class)
public interface MothRiderAccess {
    @Accessor("jumping")
    boolean caveexpansion$mothRiderJumping();
}
