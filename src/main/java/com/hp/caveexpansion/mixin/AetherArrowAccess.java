package com.hp.caveexpansion.mixin;

import net.minecraft.world.entity.projectile.AbstractArrow;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractArrow.class)
public interface AetherArrowAccess {
    @Accessor("inGround")
    boolean caveexpansion$grounded();

    @Invoker("setPierceLevel")
    void caveexpansion$setPierceLevel(byte level);
}
