package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.HollowDepths;
import com.hp.caveexpansion.ForestStructureCheck;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ChunkGenerator.class)
abstract class ForestStructureMixin {
    // 只过滤已生成的起点，避免与 StructBlend 争用生成调用。原版仍能在起点无效时尝试下一个候选项。
    @ModifyVariable(method = "tryGenerateStructure", at = @At("STORE"), ordinal = 0)
    private StructureStart caveexpansion$checkCavern(StructureStart start, StructureSet.StructureSelectionEntry entry,
            StructureManager structures, RegistryAccess registries, RandomState random,
            StructureTemplateManager templates, long seed, ChunkAccess chunk) {
        if (!start.isValid() || !((Object) this instanceof NoiseBasedChunkGenerator generator)
                || !(((StructureManagerAccessor)structures).caveexpansion$level() instanceof Level level)) return start;
        if (level.dimension() == HollowDepths.LEVEL && HollowDepths.usesCaverns(generator)) {
            return ForestStructureCheck.fitsDepths(start, registries, seed) ? start : StructureStart.INVALID_START;
        }
        if (level.dimension() != Level.OVERWORLD || !HollowDepths.overworldEnabled()
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD)) return start;
        return ForestStructureCheck.intersects(start, registries, generator, random, seed, chunk)
                ? StructureStart.INVALID_START : start;
    }
}
