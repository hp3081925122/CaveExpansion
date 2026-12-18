package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.*;
import static com.hp.caveexpansion.ForestTerrain.smooth;

final class OssuarySite extends Structure {
    private enum Kind implements StringRepresentable {
        WHALE("whale_fall", 46, 18, 27),
        SHIP("stranded_galleon", 26, 15, 31),
        BEACON("tide_beacon", 9, 9, 31);

        final String id;
        final int halfWidth, halfDepth, height;

        Kind(String id, int halfWidth, int halfDepth, int height) {
            this.id = id;
            this.halfWidth = halfWidth;
            this.halfDepth = halfDepth;
            this.height = height;
        }

        @Override public String getSerializedName() { return id; }
    }

    static final int BLEND = 10;
    private static final MapCodec<OssuarySite> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance), StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(site -> site.kind)
    ).apply(instance, OssuarySite::new));
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final DeferredHolder<StructureType<?>, StructureType<OssuarySite>> TYPE =
            TYPES.register("ossuary_site", () -> () -> CODEC);
    private static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE = PIECES.register("ossuary_site",
            () -> (ctx, tag) -> new MosslightPiece(OssuarySite.PIECE.get(), ctx.structureTemplateManager(), tag));

    private final Kind kind;

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private OssuarySite(StructureSettings settings, Kind kind) {
        super(settings);
        this.kind = kind;
    }

    @Override public StructureType<?> type() { return TYPE.get(); }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return box.inflatedBy(BLEND, 0, BLEND);
    }

    double edge(BoundingBox box, int x, int z) {
        int dx = Math.max(0, Math.max(box.minX() + 6 - x, x - box.maxX() + 6));
        int dz = Math.max(0, Math.max(box.minZ() + 6 - z, z - box.maxZ() + 6));
        return Math.hypot(dx, dz) - 6;
    }

    // 长轴跟着模板转动。鲸肋落脚在两岸，中段脊骨越过槽谷，船底则卡在两端的岩台上。
    int ground(BoundingBox box, Rotation rotation, int x, int z) {
        if (kind == Kind.BEACON) return box.minY();
        var axis = rotation.rotate(Direction.EAST);
        int dx = x - box.getCenter().getX(), dz = z - box.getCenter().getZ();
        int along = dx * axis.getStepX() + dz * axis.getStepZ();
        int across = dz * axis.getStepX() - dx * axis.getStepZ();
        if (kind == Kind.WHALE) {
            double cut = smooth((18 - Math.abs(along - 1)) / 9.0) * smooth((12 - Math.abs(across)) / 5.0);
            return box.minY() + 1 - (int)Math.round(10 * cut);
        }
        double gap = smooth((14 - Math.abs(along + 0.22 * across)) / 8.0);
        return box.minY() + 3 - (int)Math.round(13 * gap);
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!HollowDepths.seaEnabled() || !(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD)) return Optional.empty();
        var center = context.chunkPos().getMiddleBlockPosition(-12);
        var sampler = context.randomState().sampler();
        var source = context.biomeSource();
        if (!source.getNoiseBiome(center.getX() >> 2, -3, center.getZ() >> 2, sampler).is(OSSUARY_SEA)) {
            return Optional.empty();
        }
        var terrain = new ForestTerrain(context.seed());
        int base = (int)Math.clamp(Math.round(terrain.seabed(center.getX(), center.getZ(), 1)), -37, -31);
        // 先检查气候再查高度，避免定位指令在其他群系计算整片海床。
        for (Rotation turn : Rotation.getShuffled(context.random())) {
            boolean swap = turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90;
            int rx = swap ? kind.halfDepth : kind.halfWidth;
            int rz = swap ? kind.halfWidth : kind.halfDepth;
            if (!fits(context, generator, center, terrain, base, rx, rz)) continue;
            BlockPos corner = center.atY(base).offset(new BlockPos(-kind.halfWidth, 0, -kind.halfDepth).rotate(turn));
            var id = ResourceLocation.fromNamespaceAndPath(MOD_ID, "ossuary_sea/" + kind.id);
            return Optional.of(new GenerationStub(center, builder -> builder.addPiece(
                    new MosslightPiece(PIECE.get(), context.structureTemplateManager(), id, corner, turn))));
        }
        return Optional.empty();
    }

    private boolean fits(GenerationContext context, NoiseBasedChunkGenerator generator, BlockPos center,
                         ForestTerrain terrain, int base, int rx, int rz) {
        int cx = center.getX(), cz = center.getZ();
        int marginX = (rx + 20) / 16, marginZ = (rz + 20) / 16;
        for (int i = -marginX; i <= marginX; i++) for (int j = -marginZ; j <= marginZ; j++) {
            if (!context.biomeSource().getNoiseBiome((cx >> 2) + i * 4, -3, (cz >> 2) + j * 4,
                    context.randomState().sampler()).is(OSSUARY_SEA)) return false;
        }
        for (int dx = -rx; dx <= rx; dx += rx) for (int dz = -rz; dz <= rz; dz += rz) {
            int x = cx + dx, z = cz + dz;
            int surface = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(), context.randomState());
            if (Math.min(terrain.seaRoof(x, z, 1), surface - ForestCavern.SURFACE_CLEARANCE)
                    <= base + kind.height) return false;
        }
        return true;
    }
}
