package com.hp.caveexpansion;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.*;

final class MosslightMine extends Structure {
    private static final String ID = "mosslight_mine";
    private static final Codec<MosslightMine> CODEC = simpleCodec(MosslightMine::new);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final RegistryObject<StructureType<MosslightMine>> TYPE =
            TYPES.register(ID, () -> () -> CODEC);
    static final RegistryObject<StructurePieceType> PIECE =
            PIECES.register(ID, () -> (context, tag) -> new MosslightPiece(MosslightMine.PIECE.get(), context.structureTemplateManager(), tag));
    private static final String[] SECTIONS = {"northwest", "north", "northeast", "west", "headframe", "east",
            "southwest", "south", "southeast"};
    static final int FOUNDATION_DEPTH = 14;

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private MosslightMine(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        int r = MosslightVillage.BLEND_RADIUS;
        return new BoundingBox(box.minX() - r, box.minY(), box.minZ() - r, box.maxX() + r, box.maxY(), box.maxZ() + r);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD)) return Optional.empty();
        BlockPos center = context.chunkPos().getMiddleBlockPosition(-12);
        for (int dx = -40; dx <= 40; dx += 16) {
            for (int dz = -40; dz <= 40; dz += 16) {
                if (!context.biomeSource().getNoiseBiome(QuartPos.fromBlock(center.getX() + dx), -3,
                        QuartPos.fromBlock(center.getZ() + dz), context.randomState().sampler()).is(FOREST)) {
                    return Optional.empty();
                }
            }
        }
        ForestTerrain terrain = new ForestTerrain(context.seed());
        int grade = ForestLayout.Foundation.MINE.height(terrain, center);
        // 最底层封岩与基岩之间留足净距，先过滤不合适的地形再检查邻近地基。
        if (grade == Integer.MIN_VALUE || grade - FOUNDATION_DEPTH < context.heightAccessor().getMinBuildHeight() + 6
                || !ForestLayout.mine(context, context.chunkPos())) return Optional.empty();
        for (int dx = -16; dx <= 16; dx += 16) {
            for (int dz = -16; dz <= 16; dz += 16) {
                int surface = generator.getFirstOccupiedHeight(center.getX() + dx, center.getZ() + dz,
                        Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                if (surface - ForestCavern.SURFACE_CLEARANCE <= grade + 17) return Optional.empty();
            }
        }
        for (Rotation rotation : Rotation.getShuffled(context.random())) {
            BlockPos path = center.offset(new BlockPos(0, 0, 25).rotate(rotation));
            double height = terrain.floorHeight(path.getX(), path.getZ(), 1);
            if (height <= ForestTerrain.WATER_LINE || Math.abs(height - grade) > 3) continue;
            BlockPos origin = context.chunkPos().getBlockAt(0, grade - FOUNDATION_DEPTH, 0);
            return Optional.of(MosslightPiece.grid(context, center, origin, rotation, ID, SECTIONS, PIECE.get()));
        }
        return Optional.empty();
    }

    static Block ore(long seed, String vein) {
        int roll = RandomSource.create(seed ^ (vein.hashCode() * 0x9E3779B97F4A7C15L)).nextInt(100);
        if (roll < 27) return Blocks.DEEPSLATE_IRON_ORE;
        if (roll < 45) return Blocks.DEEPSLATE_COPPER_ORE;
        if (roll < 60) return StarvineSilver.ORE.get();
        if (roll < 73) return Blocks.DEEPSLATE_COAL_ORE;
        if (roll < 83) return Blocks.DEEPSLATE_REDSTONE_ORE;
        if (roll < 92) return Blocks.DEEPSLATE_GOLD_ORE;
        if (roll < 98) return Blocks.DEEPSLATE_LAPIS_ORE;
        return Blocks.DEEPSLATE_DIAMOND_ORE;
    }
}
