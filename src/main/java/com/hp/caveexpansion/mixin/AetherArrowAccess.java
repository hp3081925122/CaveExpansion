package com.hp.caveexpansion.mixin;

import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractArrow.class)
public interface AetherArrowAccess {
    @Invoker("isInGround")
    boolean caveexpansion$grounded();

    @Invoker("setPierceLevel")
    void caveexpansion$setPierceLevel(byte level);
}
