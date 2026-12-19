package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

/** 林冠上的小型建筑共用一个结构集。每个候选位置只能选中一座，四种建筑可分别定位。 */
final class CanopySite extends CaveStructure {
    private enum Kind implements StringRepresentable {
        HOUSE("abandoned_treehouse", 10), NEST("giant_bird_nest", 7),
        ALTAR("starlight_altar", 12), MARKET("canopy_market", 11);

        final String id;
        final int clearance;

        Kind(String id, int clearance) {
            this.id = id;
            this.clearance = clearance;
        }

        @Override
        public String getSerializedName() {
            return id;
        }
    }

    private static final MapCodec<CanopySite> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance), CACHE.forGetter(site -> site.cache),
            StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(site -> site.kind)
    ).apply(instance, CanopySite::new));
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredHolder<StructureType<?>, StructureType<CanopySite>> TYPE =
            TYPES.register("canopy_site", () -> () -> CODEC);
    private final Kind kind;

    static void register(IEventBus bus) {
        TYPES.register(bus);
    }

    private CanopySite(StructureSettings settings, Optional<HiddenCache> cache, Kind kind) {
        super(settings, cache);
        this.kind = kind;
    }

    @Override
    public StructureType<?> type() {
        return TYPE.get();
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !HollowDepths.allowsStructures(generator)) return Optional.empty();
        BlockPos center = context.chunkPos().getMiddleBlockPosition(-12);
        if (!CanopyHamlet.forest(context, center.getX(), center.getZ())) return Optional.empty();
        ForestTerrain terrain = new ForestTerrain(context.seed());
        var tree = terrain.tree(Math.floorDiv(center.getX(), 32), Math.floorDiv(center.getZ(), 32));
        var anchor = new BlockPos(tree.x(), -12, tree.z());
        if (tree.rooted()) return Optional.empty();

        int peak = 0;
        for (int i = 1; i < 7; i++) if (tree.leafTop(i) > tree.leafTop(peak)) peak = i;
        int deck = kind == Kind.NEST ? tree.leafTop(peak) : tree.base() + 7;
        BlockPos trunk = anchor.atY(deck);
        for (Rotation facing : Rotation.getShuffled(context.random())) {
            if (kind == Kind.NEST && facing != branchFacing(tree, peak)) continue;
            int access = kind == Kind.MARKET ? 17 : 3;
            BlockPos entry = trunk.offset(new BlockPos(0, 0, access).rotate(facing));
            if (kind != Kind.MARKET && !new ChunkPos(entry).equals(new ChunkPos(
                    trunk.offset(new BlockPos(0, 0, 2).rotate(facing))))) continue;
            int floor = (int)Math.round(terrain.floorHeight(entry.getX(), entry.getZ(), 1));
            if (floor < ForestTerrain.WATER_LINE + 3 || !CanopyHamlet.dryLanding(terrain, entry, floor)) continue;
            if (!fits(context, terrain, trunk, facing)) continue;
            return Optional.of(new GenerationStub(center, builder -> place(context, builder, trunk, facing, floor)));
        }
        return Optional.empty();
    }

    private static Rotation branchFacing(ForestTerrain.Tree tree, int peak) {
        double angle = tree.phase() + peak * 2 * Math.PI / 7;
        if (Math.abs(Math.cos(angle)) > Math.abs(Math.sin(angle))) {
            return Math.cos(angle) > 0 ? Rotation.COUNTERCLOCKWISE_90 : Rotation.CLOCKWISE_90;
        }
        return Math.sin(angle) > 0 ? Rotation.NONE : Rotation.CLOCKWISE_180;
    }

    private boolean fits(GenerationContext context, ForestTerrain terrain, BlockPos trunk, Rotation facing) {
        BlockPos middle = trunk.offset(new BlockPos(0, 0, 9).rotate(facing));
        if (!ForestLayout.canopy(context, middle)) return false;
        int x = Math.floorDiv(middle.getX(), 16) * 16, z = Math.floorDiv(middle.getZ(), 16) * 16;
        for (int dx = -16; dx <= 32; dx += 16) for (int dz = -16; dz <= 32; dz += 16) {
            if (!CanopyHamlet.forest(context, x + dx, z + dz)) return false;
        }
        // 邻树只允许枝叶与平台边缘相接，不能让主干穿过屋顶或井口。
        int gx = Math.floorDiv(trunk.getX(), 32), gz = Math.floorDiv(trunk.getZ(), 32);
        for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) {
            if (dx == 0 && dz == 0) continue;
            var neighbor = terrain.tree(gx + dx, gz + dz);
            if (Math.abs(neighbor.x() - middle.getX()) <= 13 && Math.abs(neighbor.z() - middle.getZ()) <= 13) return false;
        }
        for (int dx = -8; dx <= 8; dx += 8) for (int dz = -8; dz <= 8; dz += 8) {
            int px = middle.getX() + dx, pz = middle.getZ() + dz;
            int surface = context.chunkGenerator().getFirstOccupiedHeight(px, pz, Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(), context.randomState());
            if (Math.min(terrain.roof(px, pz, 1), surface - ForestCavern.SURFACE_CLEARANCE)
                    <= trunk.getY() + kind.clearance) return false;
        }
        return true;
    }

    private void place(GenerationContext context, StructurePiecesBuilder builder, BlockPos trunk, Rotation facing, int floor) {
        add(context, builder, trunk, facing, kind.id, -9, -5, 0);
        if (kind == Kind.MARKET) {
            new CanopyHamlet.Parts(context, builder, trunk, facing).lift(0, 17, floor, "market_ranch");
            return;
        }
        int base = floor - trunk.getY();
        add(context, builder, trunk, facing, "root_entry", -2, base - 3, 1);
        // 梯子和背板始终同区块放置，最后一节与树屋地板齐平。
        for (int y = base + 4; y <= 0;) {
            boolean full = y + 7 <= 0;
            add(context, builder, trunk, facing, full ? "root_ladder" : "root_step", -1, y, 2);
            y += full ? 8 : 1;
        }
    }

    private static void add(GenerationContext context, StructurePiecesBuilder builder, BlockPos trunk, Rotation facing,
                            String name, int x, int y, int z) {
        var id = ResourceLocation.fromNamespaceAndPath(MOD_ID, "canopy_sites/" + name);
        builder.addPiece(new MosslightPiece(CanopyHamlet.PIECE.get(), context.structureTemplateManager(), id,
                trunk.offset(new BlockPos(x, y, z).rotate(facing)), facing));
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource random,
                           BoundingBox clip, ChunkPos chunk, PiecesContainer pieces) {
        CanopyHamlet.stabilizeRoof(level, clip, pieces);
        super.afterPlace(level, structures, generator, random, clip, chunk, pieces);
    }
}
