package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.TemplateStructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockIgnoreProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.*;

/** 灯塔和采果工坊各占一个区块的中心，吊桥跨过中间的区块。 */
final class LanternWaystation extends Structure {
    private static final String ID = "lantern_waystation";
    private static final MapCodec<LanternWaystation> CODEC = simpleCodec(LanternWaystation::new);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final DeferredHolder<StructureType<?>, StructureType<LanternWaystation>> TYPE =
            TYPES.register(ID, () -> () -> CODEC);
    private static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
            PIECES.register(ID, () -> (context, tag) -> new Piece(context.structureTemplateManager(), tag));
    private static final ResourceLocation ENTRY = template("entry");
    private static final ResourceLocation SPIRAL = template("spiral");
    private static final ResourceLocation BEACON = template("beacon");
    private static final ResourceLocation BRIDGE = template("bridge");
    private static final ResourceLocation WORKSHOP = template("workshop");
    private static final ResourceLocation WAYSTONE = ResourceLocation.fromNamespaceAndPath("waystones", "waystone");
    private static final BlockPos WAYSTONE_POS = new BlockPos(3, 11, 6);
    private static final int TURN_HEIGHT = 12;
    private static final BlockPos ENTRY_CENTER = new BlockPos(6, 0, 6);
    private static final BlockPos PATH_OFFSET = new BlockPos(0, 0, 8);
    static final int BLEND_RADIUS = 6;

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private static ResourceLocation template(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, ID + "/" + path);
    }

    private LanternWaystation(StructureSettings settings) {
        super(settings);
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        // 让相邻区块也能在雕刻时取得结构引用，石路外的缓坡才能跨过区块边界。
        return box.inflatedBy(BLEND_RADIUS, 0, BLEND_RADIUS);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD)) return Optional.empty();
        BlockPos center = context.chunkPos().getMiddleBlockPosition(-12);
        if (!forestAt(context, center)) return Optional.empty();

        // 结构起点早于雕刻。沿用洞室的四乘四气候采样，全部命中时洞宽恰为一。
        if (!forestStrip(context, center, Rotation.NONE, -24, 24)) return Optional.empty();
        ForestTerrain terrain = new ForestTerrain(context.seed());
        int base = towerBase(terrain, center);
        if (base == Integer.MIN_VALUE) return Optional.empty();
        int turns = base <= -39 ? 3 : 2;
        int deck = base + turns * TURN_HEIGHT;
        if (!clearAbove(context, center, deck + 14)) return Optional.empty();

        for (Rotation rotation : Rotation.getShuffled(context.random())) {
            if (!forestStrip(context, center, rotation, 40, 56)) continue;
            if (!fitsArm(terrain, center, rotation, base, deck)) continue;
            if (ForestLayout.palace(context, footprint(center, rotation).inflatedBy(3))) continue;
            BlockPos lamp = center.offset(new BlockPos(16, 0, 0).rotate(rotation));
            BlockPos workshop = center.offset(new BlockPos(32, 0, 0).rotate(rotation));
            if (!clearAbove(context, lamp, deck + 6) || !clearAbove(context, workshop, deck + 16)) continue;
            return Optional.of(new GenerationStub(center, builder -> assemble(
                    context.structureTemplateManager(), builder, center.atY(base), rotation, turns)));
        }
        return Optional.empty();
    }

    private static BoundingBox footprint(BlockPos center, Rotation rotation) {
        BlockPos workshop = center.offset(new BlockPos(32, 0, 0).rotate(rotation));
        BlockPos entry = center.offset(new BlockPos(0, 0, 3).rotate(rotation));
        return BoundingBox.encapsulatingPositions(List.of(center, workshop, entry)).orElseThrow().inflatedBy(7);
    }

    // 每个朝向单独检查工坊和入口的坡度，不让一个驿站同时占住四座吊桥的空间。
    static boolean reserves(ForestTerrain terrain, BlockPos center, BoundingBox area) {
        int base = towerBase(terrain, center);
        if (base == Integer.MIN_VALUE) return false;
        int deck = base + (base <= -39 ? 3 : 2) * TURN_HEIGHT;
        for (Rotation rotation : Rotation.values()) {
            var box = footprint(center, rotation);
            if (area.intersects(box.minX(), box.minZ(), box.maxX(), box.maxZ())
                    && fitsArm(terrain, center, rotation, base, deck)) return true;
        }
        return false;
    }

    private static boolean forestAt(GenerationContext context, BlockPos pos) {
        return context.biomeSource().getNoiseBiome(QuartPos.fromBlock(pos.getX()), -3,
                QuartPos.fromBlock(pos.getZ()), context.randomState().sampler()).is(FOREST);
    }

    private static boolean forestStrip(GenerationContext context, BlockPos center, Rotation rotation, int from, int to) {
        for (int x = from; x <= to; x += 16) {
            for (int z = -24; z <= 24; z += 16) {
                if (!forestAt(context, center.offset(new BlockPos(x, 0, z).rotate(rotation)))) return false;
            }
        }
        return true;
    }

    private static boolean clearAbove(GenerationContext context, BlockPos pos, int top) {
        int surface = context.chunkGenerator().getFirstOccupiedHeight(pos.getX(), pos.getZ(),
                Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
        return surface - ForestCavern.SURFACE_CLEARANCE > top;
    }

    private static int towerBase(ForestTerrain terrain, BlockPos center) {
        int base = (int)Math.round(terrain.floorHeight(center.getX(), center.getZ(), 1)) + 1;
        if (base < ForestTerrain.WATER_LINE + 3 || base > -27) return Integer.MIN_VALUE;
        for (int dx = -6; dx <= 6; dx += 3) {
            for (int dz = -6; dz <= 6; dz += 3) {
                double ground = terrain.floorHeight(center.getX() + dx, center.getZ() + dz, 1);
                if (ground < ForestTerrain.WATER_LINE || Math.abs(ground - (base - 1)) > 4) return Integer.MIN_VALUE;
            }
        }
        return base;
    }

    private static boolean fitsArm(ForestTerrain terrain, BlockPos center, Rotation rotation, int base, int deck) {
        BlockPos path = center.offset(PATH_OFFSET.rotate(rotation));
        double approach = terrain.floorHeight(path.getX(), path.getZ(), 1);
        if (approach < ForestTerrain.WATER_LINE || Math.abs(approach - (base - 1)) > 4) return false;
        BlockPos lamp = center.offset(new BlockPos(16, 0, 0).rotate(rotation));
        if (terrain.floorHeight(lamp.getX(), lamp.getZ(), 1) > deck - 15) return false;
        BlockPos workshop = center.offset(new BlockPos(32, 0, 0).rotate(rotation));
        for (int dx = -6; dx <= 6; dx += 3) {
            for (int dz = -6; dz <= 6; dz += 3) {
                if (terrain.floorHeight(workshop.getX() + dx, workshop.getZ() + dz, 1) > deck - 13) return false;
            }
        }
        return true;
    }

    private static void assemble(StructureTemplateManager manager, StructurePiecesBuilder builder,
                                 BlockPos base, Rotation rotation, int turns) {
        builder.addPiece(new Piece(manager, ENTRY, base, rotation, -6, -1, -6));
        for (int i = 1; i < turns; i++) {
            builder.addPiece(new Piece(manager, SPIRAL, base, rotation, -5, i * TURN_HEIGHT + 1, -5));
        }
        BlockPos deck = base.above(turns * TURN_HEIGHT);
        builder.addPiece(new Piece(manager, BEACON, deck, rotation, -6, 0, -6));
        builder.addPiece(new Piece(manager, BRIDGE, deck, rotation, 7, -12, -2));
        builder.addPiece(new Piece(manager, WORKSHOP, deck, rotation, 25, -10, -7));
    }

    static final class Piece extends TemplateStructurePiece {
        Piece(StructureTemplateManager manager, ResourceLocation id, BlockPos origin,
              Rotation rotation, int dx, int dy, int dz) {
            super(PIECE.get(), 0, manager, id, id.toString(), settings(rotation, id.getPath()),
                    origin.offset(new BlockPos(dx, dy, dz).rotate(rotation)));
        }

        Piece(StructureTemplateManager manager, CompoundTag tag) {
            super(PIECE.get(), tag, manager, id -> settings(Rotation.valueOf(tag.getString("Rot")), id.getPath()));
        }

        boolean isEntry() {
            return ENTRY.toString().equals(templateName);
        }

        BlockPos towerBase() {
            return templatePosition.offset(ENTRY_CENTER.rotate(getRotation()));
        }

        BlockPos pathCenter() {
            return towerBase().offset(PATH_OFFSET.rotate(getRotation()));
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
        public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                                RandomSource random, BoundingBox clip, ChunkPos chunk, BlockPos origin) {
            super.postProcess(level, structures, generator, random, clip, chunk, origin);
            if (!WORKSHOP.toString().equals(templateName)) return;

            BlockPos pos = templatePosition.offset(WAYSTONE_POS.rotate(getRotation()));
            if (!clip.isInside(pos) || !clip.isInside(pos.above())) return;
            // 由传送石碑自身的地物放置上下两格并登记传送点，未安装时跳过。
            var waystone = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).getOptional(WAYSTONE);
            if (waystone.isEmpty() || !level.isEmptyBlock(pos) || !level.isEmptyBlock(pos.above())) return;
            BlockPos floor = pos.below();
            if (!level.getBlockState(floor).isFaceSturdy(level, floor, Direction.UP)) return;
            waystone.get().place(level, generator, RandomSource.create(level.getSeed() ^ pos.asLong()), pos);
        }

        @Override
        protected void handleDataMarker(String name, BlockPos pos, ServerLevelAccessor level,
                                        RandomSource random, BoundingBox clip) {
            if ("keeper".equals(name)) {
                // 此标记只落在工坊中心区块，随模板旋转，站长面向吊桥。
                var keeper = ForestMobs.WAYSTATION_KEEPER.get().create(level.getLevel());
                if (keeper != null) {
                    level.setBlock(pos, net.minecraft.world.level.block.Blocks.CAVE_AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    keeper.moveTo(pos, getRotation().rotate(Direction.WEST).toYRot(), 0);
                    keeper.setPost(pos);
                    keeper.setPersistenceRequired();
                    EventHooks.finalizeMobSpawn(keeper, level, level.getCurrentDifficultyAt(pos), MobSpawnType.STRUCTURE, null);
                    level.addFreshEntityWithPassengers(keeper);
                }
                return;
            }
            // 工坊上方的倒悬树干接到实际岩顶，遇到矿道、岩石或其他建筑即停止。
            if (!"root".equals(name)) return;
            for (BlockPos p = pos; p.getY() <= 48 && clip.isInside(p); p = p.above()) {
                var old = level.getBlockState(p);
                if (!old.isAir() && !old.is(LEAVES.get()) && !old.is(FRUIT.get()) && !old.is(LOG.get())) break;
                level.setBlock(p, LOG.get().defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }
}
