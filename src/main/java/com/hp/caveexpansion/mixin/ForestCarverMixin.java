package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.HollowDepths;
import com.hp.caveexpansion.ForestCavern;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NoiseBasedChunkGenerator.class)
abstract class ForestCarverMixin {
    // 独立维度先铺满岩层，再只雕刻森林洞室，避免主世界峡谷切断基岩下的树根。
    @Inject(method = "applyCarvers", at = @At("HEAD"), cancellable = true)
    private void caveexpansion$depths(WorldGenRegion region, long seed, RandomState random, BiomeManager manager,
            StructureManager structures, ChunkAccess chunk, CallbackInfo ci) {
        if (region.getLevel().dimension() != HollowDepths.LEVEL) return;
        NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) (Object) this;
        if (!HollowDepths.usesCaverns(generator)) return;
        ForestCavern.generate(chunk, generator, random, seed, structures);
        ci.cancel();
    }

    @Inject(method = "applyCarvers", at = @At("TAIL"))
    private void caveexpansion$carve(WorldGenRegion region, long seed, RandomState random, BiomeManager manager,
                                     StructureManager structures, ChunkAccess chunk, CallbackInfo ci) {
        NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) (Object) this;
        if (region.getLevel().dimension() == Level.OVERWORLD
                && HollowDepths.overworldEnabled() && generator.stable(NoiseGeneratorSettings.OVERWORLD)) {
            ForestCavern.generate(chunk, generator, random, seed, structures);
        }
    }
}
