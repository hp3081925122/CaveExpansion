package com.hp.caveexpansion.mixin;

import com.hp.caveexpansion.ForestStructureCheck;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.ChunkPos;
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

@Mixin(ChunkGenerator.class)
abstract class ForestStructureMixin {
    // 在写入起点和建立跨区块引用之前淘汰整座建筑，结构集仍能尝试下一个候选项。
    @ModifyExpressionValue(method = "tryGenerateStructure", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/Structure;generate("
                    + "Lnet/minecraft/core/Holder;Lnet/minecraft/resources/ResourceKey;"
                    + "Lnet/minecraft/core/RegistryAccess;Lnet/minecraft/world/level/chunk/ChunkGenerator;"
                    + "Lnet/minecraft/world/level/biome/BiomeSource;Lnet/minecraft/world/level/levelgen/RandomState;"
                    + "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;"
                    + "JLnet/minecraft/world/level/ChunkPos;ILnet/minecraft/world/level/LevelHeightAccessor;"
                    + "Ljava/util/function/Predicate;)Lnet/minecraft/world/level/levelgen/structure/StructureStart;"))
    private StructureStart caveexpansion$checkCavern(StructureStart start, StructureSet.StructureSelectionEntry entry,
            StructureManager structures, RegistryAccess registries, RandomState random,
            StructureTemplateManager templates, long seed, ChunkAccess chunk, ChunkPos sourceChunkPos,
            SectionPos sectionPos, ResourceKey<Level> dimension) {
        if (!start.isValid() || !((Object) this instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD)
                || dimension != Level.OVERWORLD
                || !(((StructureManagerAccessor) structures).caveexpansion$level() instanceof Level level)
                || level.dimension() != Level.OVERWORLD) return start;
        return ForestStructureCheck.intersects(start, registries, generator, random, seed, chunk)
                ? StructureStart.INVALID_START : start;
    }
}
