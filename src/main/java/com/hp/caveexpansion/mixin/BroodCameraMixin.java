package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.client.BroodCamera;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class BroodCameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(Vec3 position);
    @Shadow protected abstract void setRotation(float yaw, float pitch, float roll);

    @Inject(method = "setup", at = @At("TAIL"))
    private void caveexpansion$intro(BlockGetter level, Entity entity, boolean thirdPerson, boolean mirror,
                                     float partial, CallbackInfo ci) {
        var shot = BroodCamera.sample((Camera) (Object) this, partial);
        if (shot == null) return;
        detached = true;
        setPosition(shot.position());
        setRotation(shot.yaw(), shot.pitch(), shot.roll());
    }
}
