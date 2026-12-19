package com.hp.caveexpansion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;

abstract class CaveStructure extends Structure {
    // 旧数据包没有藏宝配置时沿用原布局。
    static final com.mojang.serialization.MapCodec<Optional<HiddenCache>> CACHE = HiddenCache.CODEC.optionalFieldOf("hidden_cache");
    final Optional<HiddenCache> cache;

    CaveStructure(StructureSettings settings, Optional<HiddenCache> cache) {
        super(settings);
        this.cache = cache;
    }

    static <S extends CaveStructure> Codec<S> caveCodec(BiFunction<StructureSettings, Optional<HiddenCache>, S> factory) {
        return RecordCodecBuilder.create(instance -> instance.group(
                settingsCodec(instance), CACHE.forGetter(site -> site.cache)
        ).apply(instance, factory));
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                           RandomSource random, BoundingBox clip, ChunkPos chunk, PiecesContainer pieces) {
        if (cache.isPresent()) cache.get().place(level, clip, pieces);
    }
}
