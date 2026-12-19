package com.hp.caveexpansion;

import com.hp.caveexpansion.ForestTerrain.Coverage;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureStart;

import static com.hp.caveexpansion.ForestTerrain.*;

public final class ForestStructureCheck {
    static {
        LogUtils.getLogger().debug("[Cave Expansion] Inverted forest structure filter active after structure generation");
    }

    private ForestStructureCheck() {}

    // 共享群系仍有主世界标签。过滤地表建筑，并让整座建筑避开新维度的岩柱。
    public static boolean fitsDepths(StructureStart start, RegistryAccess registries, long seed) {
        var id = registries.registryOrThrow(Registries.STRUCTURE).getKey(start.getStructure());
        if (id == null || !Caveexpansion.MOD_ID.equals(id.getNamespace())) return false;
        ForestTerrain terrain = new ForestTerrain(seed);
        for (var piece : start.getPieces()) {
            var box = piece.getBoundingBox();
            for (int x = box.minX(); x < box.maxX() + 5; x += 5) {
                for (int z = box.minZ(); z < box.maxZ() + 5; z += 5) {
                    if (terrain.cavernWidth(Math.min(x, box.maxX()), Math.min(z, box.maxZ())) < 0.98) return false;
                }
            }
        }
        return true;
    }

    public static boolean intersects(StructureStart start, RegistryAccess registries, NoiseBasedChunkGenerator generator,
                                     RandomState random, long seed, LevelHeightAccessor height) {
        var id = registries.registryOrThrow(Registries.STRUCTURE).getKey(start.getStructure());
        if (id != null && Caveexpansion.MOD_ID.equals(id.getNamespace())) return false;

        // 只缓存本次选址涉及的区块。矿道等结构经常有多个部件经过同一区块。
        Map<Long, Coverage> samples = new HashMap<>();
        ForestTerrain terrain = new ForestTerrain(seed);
        for (var piece : start.getPieces()) {
            var box = piece.getBoundingBox();
            if (box.minY() >= MAX_ROOF || box.maxY() <= MIN_FLOOR) continue;
            for (int cx = box.minX() >> 4; cx <= box.maxX() >> 4; cx++) {
                for (int cz = box.minZ() >> 4; cz <= box.maxZ() >> 4; cz++) {
                    long key = ChunkPos.asLong(cx, cz);
                    var coverage = samples.get(key);
                    if (coverage == null) {
                        coverage = Coverage.sample(generator.getBiomeSource(), random.sampler(), cx, cz);
                        samples.put(key, coverage);
                    }
                    if (coverage.empty()) continue;
                    if (overlaps(box, cx << 4, cz << 4, coverage, terrain, generator, random, height)) {
                        LogUtils.getLogger().debug("[Cave Expansion] Skipped {} at {}: piece {} intersects a cavern in chunk [{}, {}]",
                                id, start.getChunkPos(), box, cx, cz);
                        return true;
                    }
                }
            }
        }
        return false;
    }

    private static boolean overlaps(BoundingBox box, int x0, int z0, Coverage coverage, ForestTerrain terrain,
                                    NoiseBasedChunkGenerator generator, RandomState random, LevelHeightAccessor height) {
        for (int x = Math.max(x0, box.minX()); x <= Math.min(x0 + 15, box.maxX()); x++) {
            for (int z = Math.max(z0, box.minZ()); z <= Math.min(z0 + 15, box.maxZ()); z++) {
                double width = coverage.width(x, z);
                if (width == 0) continue;
                boolean sea = coverage.isSea(x, z);
                int low = (int)Math.round(sea ? terrain.seabed(x, z, width) : terrain.floorHeight(x, z, width));
                if (box.maxY() <= low) continue;
                int high = sea ? terrain.seaRoof(x, z, width) : terrain.roof(x, z, width);
                if (high <= box.minY() || high - low < MIN_HEIGHT) continue;
                // 此时尚无区块高度图。只有预测相交的列才需要查询原始海床，不加载邻区块。
                int surface = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, random);
                high = Math.min(high, surface - ForestCavern.SURFACE_CLEARANCE);
                if (high > box.minY() && high - low >= MIN_HEIGHT) return true;
            }
        }
        return false;
    }
}
