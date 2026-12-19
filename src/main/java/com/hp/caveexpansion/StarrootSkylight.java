package com.hp.caveexpansion;

import com.mojang.serialization.Codec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.*;

/** 星根天井。井筒、树根和两座挑台都留在同一区块内，各段按从岩壁到栈道的顺序放置。 */
final class StarrootSkylight extends CaveStructure {
    private static final String ID = "starroot_skylight";
    private static final Codec<StarrootSkylight> CODEC = caveCodec(StarrootSkylight::new);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final RegistryObject<StructureType<StarrootSkylight>> TYPE =
            TYPES.register(ID, () -> () -> CODEC);
    static final RegistryObject<StructurePieceType> PIECE =
            PIECES.register(ID, () -> (ctx, tag) -> new MosslightPiece(StarrootSkylight.PIECE.get(), ctx.structureTemplateManager(), tag));
    private static final int RISE = 3;

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private StarrootSkylight(StructureSettings settings, Optional<HiddenCache> cache) {
        super(settings, cache);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        int r = MosslightVillage.BLEND_RADIUS + 2;
        return new BoundingBox(box.minX() - r, box.minY(), box.minZ() - r, box.maxX() + r, box.maxY(), box.maxZ() + r);
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                           RandomSource random, BoundingBox clip, ChunkPos chunk, PiecesContainer pieces) {
        CanopyHamlet.stabilizeRoof(level, clip, pieces);
        super.afterPlace(level, structures, generator, random, clip, chunk, pieces);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !HollowDepths.overworldEnabled() || !generator.stable(NoiseGeneratorSettings.OVERWORLD)) return Optional.empty();
        BlockPos center = context.chunkPos().getMiddleBlockPosition(-12);
        int x = center.getX(), z = center.getZ();
        // 用与洞室雕刻相同的四乘四采样，避免在收窄的岩壁中造出封死的出口。
        for (int dx = -24; dx <= 24; dx += 16) {
            for (int dz = -24; dz <= 24; dz += 16) {
                if (!context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x + dx), -3, QuartPos.fromBlock(z + dz),
                        context.randomState().sampler()).is(FOREST)) return Optional.empty();
            }
        }
        if (!ForestLayout.shaft(context, context.chunkPos())) return Optional.empty();
        ForestTerrain terrain = new ForestTerrain(context.seed());
        int surface = surface(context, x, z);
        if (surface < generator.getSeaLevel() || surface > 120) return Optional.empty();
        // 每跑下降三格，洞底只需在自然高度上下调整至多一格。
        int turns = (int)Math.round((surface - terrain.floorHeight(x, z, 1)) / RISE);
        int floor = surface - RISE * turns;
        if (floor < ForestTerrain.WATER_LINE + 3) return Optional.empty();
        int roof = ForestTerrain.MAX_ROOF;
        for (int dx = -7; dx <= 7; dx += 7) {
            for (int dz = -7; dz <= 7; dz += 7) {
                int ground = dx == 0 && dz == 0 ? surface : surface(context, x + dx, z + dz);
                double bottom = terrain.floorHeight(x + dx, z + dz, 1);
                if (ground < generator.getSeaLevel() || Math.abs(ground - surface) > 3
                        || bottom <= ForestTerrain.WATER_LINE || Math.abs(bottom - floor) > 4) return Optional.empty();
                roof = Math.min(roof, Math.min(ground - ForestCavern.SURFACE_CLEARANCE, terrain.roof(x + dx, z + dz, 1)));
            }
        }
        int sleeve = -Math.floorDiv(-(surface - roof + 4), RISE);
        for (Rotation entrance : Rotation.getShuffled(context.random())) {
            BlockPos path = center.offset(new BlockPos(2, 0, 8).rotate(entrance));
            int outside = surface(context, path.getX(), path.getZ());
            if (outside < generator.getSeaLevel() || Math.abs(outside - surface) > 1) continue;
            return Optional.of(new GenerationStub(center, builder -> {
                var top = center.atY(surface);
                int upper = sleeve + 2;
                int lower = upper + 2 + 4 * Math.max(0, (turns - upper - 2) / 8);
                assemble(context.structureTemplateManager(), builder, top, entrance, turns, sleeve, upper, lower);
                CanopyHamlet.connect(context, builder, top, entrance, upper, lower);
            }));
        }
        return Optional.empty();
    }

    // 井脚高度取决于地表和整跑台阶，但与中心地面相差至多半跑。先排除必然积水或过陡的候选。
    static boolean possibleLanding(ForestTerrain terrain, BlockPos center) {
        double middle = terrain.floorHeight(center.getX(), center.getZ(), 1);
        if (middle + RISE * 0.5 < ForestTerrain.WATER_LINE + 3) return false;
        for (int dx = -7; dx <= 7; dx += 7) for (int dz = -7; dz <= 7; dz += 7) {
            double ground = terrain.floorHeight(center.getX() + dx, center.getZ() + dz, 1);
            if (ground <= ForestTerrain.WATER_LINE || Math.abs(ground - middle) > 4 + RISE * 0.5) return false;
        }
        return true;
    }

    private static int surface(GenerationContext context, int x, int z) {
        return context.chunkGenerator().getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
    }

    private static void assemble(StructureTemplateManager manager, StructurePiecesBuilder builder, BlockPos top,
                                 Rotation entrance, int turns, int sleeve, int upper, int lower) {
        for (int i = 0; i < sleeve; i++) {
            // 最后一节向外伸出树根，接住矿物生成后从洞顶落向挑台的沙砾。
            add(manager, builder, i == sleeve - 1 ? "collar" : "lining", top.below(i * RISE + 2), entrance);
        }
        Rotation side = entrance;
        for (int i = 0; i < turns; i++) {
            add(manager, builder, "flight", top.below((i + 1) * RISE), side);
            side = side.getRotated(Rotation.CLOCKWISE_90);
        }
        // 立足点在岩壳以下，第二座挑台转向另一侧，离洞底至少保留两跑。
        for (int index : new int[]{upper, lower}) {
            Rotation facing = entrance.getRotated(Rotation.values()[index % 4]);
            add(manager, builder, "lookout", top.below(index * RISE + 4), facing);
        }
        add(manager, builder, "foot", top.below(turns * RISE), side);
        add(manager, builder, "crown", top.below(3), entrance);
    }

    // 统一以十五格见方模板的底面中心定位，旋转后楼梯和平台始终在同一轴线上。
    private static void add(StructureTemplateManager manager, StructurePiecesBuilder builder, String part,
                            BlockPos center, Rotation rotation) {
        var id = new ResourceLocation(MOD_ID, ID + "/" + part);
        var corner = center.offset(new BlockPos(-7, 0, -7).rotate(rotation));
        builder.addPiece(new MosslightPiece(PIECE.get(), manager, id, corner, rotation));
    }
}
