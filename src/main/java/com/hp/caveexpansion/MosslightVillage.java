package com.hp.caveexpansion;

import com.mojang.serialization.Codec;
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
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.*;

final class MosslightVillage extends Structure {
    private static final String ID = "mosslight_village";
    private static final Codec<MosslightVillage> CODEC = simpleCodec(MosslightVillage::new);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final RegistryObject<StructureType<MosslightVillage>> TYPE =
            TYPES.register(ID, () -> () -> CODEC);
    private static final RegistryObject<StructurePieceType> PIECE =
            PIECES.register(ID, () -> (context, tag) -> new MosslightPiece(MosslightVillage.PIECE.get(), context.structureTemplateManager(), tag));
    private static final String[] SECTIONS = {"northwest", "north", "northeast", "west", "square", "east",
            "southwest", "south", "southeast"};
    static final int BLEND_RADIUS = 10;

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private MosslightVillage(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return new BoundingBox(box.minX() - BLEND_RADIUS, box.minY(), box.minZ() - BLEND_RADIUS,
                box.maxX() + BLEND_RADIUS, box.maxY(), box.maxZ() + BLEND_RADIUS);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD)) return Optional.empty();
        BlockPos center = context.chunkPos().getMiddleBlockPosition(-12);
        // 与洞室雕刻的四角插值共用采样网格，三乘三区块内的房屋都要落在洞室内部。
        for (int x = -40; x <= 40; x += 16) {
            for (int z = -40; z <= 40; z += 16) {
                if (!context.biomeSource().getNoiseBiome(QuartPos.fromBlock(center.getX() + x), -3,
                        QuartPos.fromBlock(center.getZ() + z), context.randomState().sampler()).is(FOREST)) {
                    return Optional.empty();
                }
            }
        }
        if (!ForestLayout.clearOfStation(context, context.chunkPos())) return Optional.empty();

        ForestTerrain terrain = new ForestTerrain(context.seed());
        int base = ForestLayout.Foundation.VILLAGE.height(terrain, center);
        if (base == Integer.MIN_VALUE) return Optional.empty();
        for (int x = -16; x <= 16; x += 16) {
            for (int z = -16; z <= 16; z += 16) {
                int surface = generator.getFirstOccupiedHeight(center.getX() + x, center.getZ() + z,
                        Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
                if (surface - ForestCavern.SURFACE_CLEARANCE <= base + 17) return Optional.empty();
            }
        }
        Rotation rotation = Rotation.getRandom(context.random());
        BlockPos origin = context.chunkPos().getBlockAt(0, base, 0);
        return Optional.of(MosslightPiece.grid(context, center, origin, rotation, ID, SECTIONS, PIECE.get()));
    }
}
