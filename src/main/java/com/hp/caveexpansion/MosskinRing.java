package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.*;

final class MosskinRing extends Structure {
    private static final String ID = "mosskin_ring";
    private static final MapCodec<MosskinRing> CODEC = simpleCodec(MosskinRing::new);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final DeferredHolder<StructureType<?>, StructureType<MosskinRing>> TYPE =
            TYPES.register(ID, () -> () -> CODEC);
    private static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
            PIECES.register(ID, () -> (context, tag) -> new MosslightPiece(MosskinRing.PIECE.get(), context.structureTemplateManager(), tag));
    private static final String[] SECTIONS = {"arena"};
    private static final int BLEND_RADIUS = MosslightVillage.BLEND_RADIUS;

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private MosskinRing(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return box.inflatedBy(BLEND_RADIUS, 0, BLEND_RADIUS);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD)) return Optional.empty();
        BlockPos center = context.chunkPos().getMiddleBlockPosition(-12);
        for (int x = -24; x <= 24; x += 16) {
            for (int z = -24; z <= 24; z += 16) {
                if (!context.biomeSource().getNoiseBiome(QuartPos.fromBlock(center.getX() + x), -3,
                        QuartPos.fromBlock(center.getZ() + z), context.randomState().sampler()).is(FOREST)) {
                    return Optional.empty();
                }
            }
        }
        if (ForestTerrain.nearCandidate(context, "lantern_waystation", 3)
                || ForestTerrain.nearCandidate(context, "mosslight_village", 3)
                || ForestTerrain.nearCandidate(context, "mosslight_mine", 3)
                || ForestTerrain.nearCandidate(context, "giant_insect_nest", 3)) return Optional.empty();

        ForestTerrain terrain = new ForestTerrain(context.seed());
        double sum = 0, min = Double.MAX_VALUE, max = -Double.MAX_VALUE;
        for (int x = -8; x <= 8; x += 4) {
            for (int z = -8; z <= 8; z += 4) {
                double floor = terrain.floorHeight(center.getX() + x, center.getZ() + z, 1);
                min = Math.min(min, floor);
                max = Math.max(max, floor);
                sum += floor;
            }
        }
        int base = (int) Math.round(sum / 25);
        if (min < ForestTerrain.WATER_LINE || max - min > 8 || base < ForestTerrain.WATER_LINE + 3) {
            return Optional.empty();
        }
        for (int x = -8; x <= 8; x += 8) {
            for (int z = -8; z <= 8; z += 8) {
                int surface = generator.getFirstOccupiedHeight(center.getX() + x, center.getZ() + z,
                        Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                if (surface - ForestCavern.SURFACE_CLEARANCE <= base + 12) return Optional.empty();
            }
        }
        Rotation rotation = Rotation.getRandom(context.random());
        BlockPos origin = context.chunkPos().getBlockAt(0, base, 0);
        return Optional.of(MosslightPiece.grid(context, center, origin, rotation, ID, SECTIONS, PIECE.get()));
    }
}
