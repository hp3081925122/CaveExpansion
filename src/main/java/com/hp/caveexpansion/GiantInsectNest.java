package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.BroodConfig;
import com.hp.caveexpansion.entity.ForestBroodmother;
import com.mojang.serialization.MapCodec;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.FOREST;
import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

final class GiantInsectNest extends Structure {
    private static final String ID = "giant_insect_nest";
    private static final MapCodec<GiantInsectNest> CODEC = simpleCodec(GiantInsectNest::new);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final DeferredHolder<StructureType<?>, StructureType<GiantInsectNest>> TYPE =
            TYPES.register(ID, () -> () -> CODEC);
    private static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
            PIECES.register(ID, () -> (context, tag) -> new Piece(context.structureTemplateManager(), tag));
    private static final String[] SECTIONS = {"west_crown", "crown", "east_crown", "west_gallery", "heart",
            "east_gallery", "nursery", "maw", "larder"};
    static final int BLEND = 10;

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
        NeoForge.EVENT_BUS.addListener(GiantInsectNest::wake);
    }

    // 只查玩家所在区块的已有结构引用，旧虫巢也从原模板读取唯一的出生位。
    private static void wake(LevelTickEvent.Post event) {
        if (!(event.getLevel() instanceof ServerLevel level) || level.dimension() != Level.OVERWORLD
                || level.getGameTime() % 10 != 0 || level.getDifficulty() == Difficulty.PEACEFUL
                || !BroodConfig.ENABLED.get()) return;
        var chunks = level.getChunkSource();
        for (var player : level.players()) {
            if (player.getY() > 0 || player.isCreative() || player.isSpectator() || !player.isAlive()) continue;
            BlockPos pos = player.blockPosition();
            var here = chunks.getChunkNow(pos.getX() >> 4, pos.getZ() >> 4);
            if (here == null) continue;
            for (var ref : here.getAllReferences().entrySet()) {
                if (!(ref.getKey() instanceof GiantInsectNest)) continue;
                for (long key : ref.getValue()) {
                    var chunk = chunks.getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
                    if (chunk == null) continue;
                    var start = chunk.getStartForStructure(ref.getKey());
                    if (start == null || !start.isValid()) continue;
                    for (var part : start.getPieces()) {
                        if (part instanceof Piece piece && piece.heart != null) {
                            ForestBroodmother.awaken(level, piece.heart, player);
                            break;
                        }
                    }
                }
            }
        }
    }

    private GiantInsectNest(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return box.inflatedBy(BLEND, 0, BLEND);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD)) return Optional.empty();
        BlockPos center = context.chunkPos().getMiddleBlockPosition(-12);
        // 九个区块的雕刻采样合并后恰好为六乘六，边缘也要处于完整洞室内。
        for (int x = -40; x <= 40; x += 16) {
            for (int z = -40; z <= 40; z += 16) {
                if (!context.biomeSource().getNoiseBiome(QuartPos.fromBlock(center.getX() + x), -3,
                        QuartPos.fromBlock(center.getZ() + z), context.randomState().sampler()).is(FOREST)) {
                    return Optional.empty();
                }
            }
        }
        if (!ForestLayout.nest(context, context.chunkPos())) return Optional.empty();

        ForestTerrain terrain = new ForestTerrain(context.seed());
        int base = ForestLayout.Foundation.NEST.height(terrain, center);
        if (base == Integer.MIN_VALUE) return Optional.empty();
        for (int dx = -16; dx <= 16; dx += 16) {
            for (int dz = -16; dz <= 16; dz += 16) {
                int x = center.getX() + dx, z = center.getZ() + dz;
                int surface = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                        context.heightAccessor(), context.randomState());
                if (Math.min(terrain.roof(x, z, 1), surface - ForestCavern.SURFACE_CLEARANCE) <= base + 20) {
                    return Optional.empty();
                }
            }
        }
        // 从入口向外再留一段干燥缓坡，不让采样落在湖心的一侧成为正门。
        for (Rotation rotation : Rotation.getShuffled(context.random())) {
            BlockPos approach = center.offset(new BlockPos(0, 0, 31).rotate(rotation));
            double ground = terrain.floorHeight(approach.getX(), approach.getZ(), 1);
            if (ground <= ForestTerrain.WATER_LINE || Math.abs(ground - base) > 3) continue;
            BlockPos origin = context.chunkPos().getBlockAt(0, base, 0);
            return Optional.of(new GenerationStub(center, builder -> {
                for (int i = 0; i < SECTIONS.length; i++) {
                    BlockPos offset = new BlockPos((i % 3 - 1) * 16, 0, (i / 3 - 1) * 16).rotate(rotation);
                    BlockPos corner = StructureTemplate.getZeroPositionWithTransform(origin.offset(offset),
                            Mirror.NONE, rotation, 16, 16);
                    ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MOD_ID, ID + "/" + SECTIONS[i]);
                    builder.addPiece(new Piece(context.structureTemplateManager(), id, corner, rotation));
                }
            }));
        }
        return Optional.empty();
    }

    private static final class Piece extends TemplateStructurePiece {
        private final BlockPos heart;

        Piece(StructureTemplateManager manager, ResourceLocation id, BlockPos pos, Rotation rotation) {
            super(PIECE.get(), 0, manager, id, id.toString(), settings(rotation, id.getPath()), pos);
            heart = marker();
        }

        Piece(StructureTemplateManager manager, CompoundTag tag) {
            super(PIECE.get(), tag, manager, id -> settings(Rotation.valueOf(tag.getString("Rot")), id.getPath()));
            heart = marker();
        }

        private BlockPos marker() {
            for (var block : template.filterBlocks(templatePosition, placeSettings, Blocks.STRUCTURE_BLOCK)) {
                if (block.nbt() != null && "broodmother".equals(block.nbt().getString("metadata"))) {
                    return block.pos().immutable();
                }
            }
            return null;
        }

        private static StructurePlaceSettings settings(Rotation rotation, String path) {
            return GloamWoodProcessor.apply(new StructurePlaceSettings().setRotation(rotation)
                    .addProcessor(BlockIgnoreProcessor.STRUCTURE_BLOCK)
                    .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING), path);
        }

        @Override
        protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
            super.addAdditionalSaveData(context, tag);
            tag.putString("Rot", getRotation().name());
        }

        @Override
        protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level,
                                        RandomSource random, BoundingBox clip) {
            // 主巢中心只留一个出生位，地面的发光菌褶指示其位置。
            if ("broodmother".equals(name) && clip.isInside(pos)) {
                level.setBlock(pos, Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
