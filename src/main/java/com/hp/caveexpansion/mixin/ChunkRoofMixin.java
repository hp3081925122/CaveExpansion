package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.PendingRoof;
import net.minecraft.world.level.chunk.ChunkAccess;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(ChunkAccess.class)
abstract class ChunkRoofMixin implements PendingRoof {
    @Unique
    private volatile byte[] caveexpansion$pendingRoof;

    @Override
    public byte[] caveexpansion$getRoof() {
        return caveexpansion$pendingRoof;
    }

    @Override
    public void caveexpansion$setRoof(byte[] heights) {
        caveexpansion$pendingRoof = heights;
    }
}
