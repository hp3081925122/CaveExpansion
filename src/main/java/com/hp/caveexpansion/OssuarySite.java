package com.hp.caveexpansion;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.*;
import static com.hp.caveexpansion.ForestTerrain.smooth;

final class OssuarySite extends CaveStructure {
    // 同一组的最小间距由结构集保证。不同组按下面的顺序留地，低优先级只查询更早的组。
    private enum Zone {
        WHALE("ossuary_whales", 46), LANDMARK("ossuary_sites", 29),
        ROUTE("ossuary_voyages", 15), SHELTER("ossuary_shelters", 7);

        private static final Zone[] ORDER = values();
        final String id;
        final int radius;

        Zone(String id, int radius) {
            this.id = id;
            this.radius = radius;
        }

        boolean clear(GenerationContext context, ChunkPos center) {
            if (this == WHALE) return true;
            var point = new BoundingBox(center.getMiddleBlockPosition(-12));
            for (int i = 0; i < ordinal(); i++) {
                Zone larger = ORDER[i];
                var area = point.inflatedBy(radius + larger.radius + 3);
                if (ForestLayout.any(context, larger.id, area, p -> larger.clear(context, p))) return false;
            }
            return true;
        }
    }

    private enum Kind implements StringRepresentable {
        WHALE_FALL("whale_fall", Zone.WHALE, 46, 18, 28),
        STRANDED_GALLEON("stranded_galleon", Zone.LANDMARK, 26, 15, 32),
        SALTWIND_HARBOR("saltwind_harbor", Zone.LANDMARK, 29, 23, 21),
        PRIVATEER_DRYDOCK("privateer_drydock", Zone.LANDMARK, 22, 16, 22),
        SUNKEN_BELFRY("sunken_belfry", Zone.LANDMARK, 17, 17, 32),
        CROWN_REEF("crown_reef", Zone.LANDMARK, 18, 15, 17),
        TIDE_OBSERVATORY("tide_observatory", Zone.LANDMARK, 22, 22, 26),
        WHALEBONE_CATHEDRAL("whalebone_cathedral", Zone.LANDMARK, 26, 21, 30),
        HIGH_FLOTILLA("high_flotilla", Zone.LANDMARK, 22, 14, 29),
        TIDE_BEACON("tide_beacon", Zone.ROUTE, 9, 9, 32),
        EVAPORATION_PANS("evaporation_pans", Zone.ROUTE, 14, 13, 12),
        PEARL_HATCHERY("pearl_hatchery", Zone.ROUTE, 14, 11, 14),
        BRINE_IRON_PIT("brine_iron_pit", Zone.ROUTE, 15, 12, 19),
        BONE_DIVERS_CAMP("bone_divers_camp", Zone.ROUTE, 14, 11, 13),
        CHART_HOUSE("chart_house", Zone.ROUTE, 12, 12, 16),
        BRIG_WRECK("brig_wreck", Zone.ROUTE, 13, 11, 15),
        HANGING_CHAPEL("hanging_chapel", Zone.ROUTE, 12, 10, 24),
        TIDE_VAULT("tide_vault", Zone.ROUTE, 13, 13, 15),
        TIDE_LIFT("tide_lift", Zone.ROUTE, 11, 11, 17),
        DRIFTERS_CAMP("drifters_camp", Zone.SHELTER, 7, 7, 8),
        BROKEN_AQUEDUCT("broken_aqueduct", Zone.SHELTER, 7, 5, 11),
        FOSSIL_SHELF("fossil_shelf", Zone.SHELTER, 7, 6, 8),
        TOLL_BOOTH("toll_booth", Zone.SHELTER, 6, 6, 10),
        JELLY_NURSERY("jelly_nursery", Zone.SHELTER, 6, 6, 9),
        SHELL_SHRINE("shell_shrine", Zone.SHELTER, 7, 7, 10),
        ABANDONED_SKIFF("abandoned_skiff", Zone.SHELTER, 7, 4, 9),
        WINDCHIME_ARCH("windchime_arch", Zone.SHELTER, 6, 5, 13),
        FOX_DEN("fox_den", Zone.SHELTER, 6, 6, 7),
        BONEHUNTER_HIDEOUT("bonehunter_hideout", Zone.SHELTER, 7, 6, 10);

        final String id;
        final Zone zone;
        final int halfWidth, halfDepth, height;

        Kind(String id, Zone zone, int halfWidth, int halfDepth, int height) {
            this.id = id;
            this.zone = zone;
            this.halfWidth = halfWidth;
            this.halfDepth = halfDepth;
            this.height = height;
        }

        @Override public String getSerializedName() { return id; }
    }

    static final int BLEND = 10;
    private static final Codec<OssuarySite> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance), CACHE.forGetter(site -> site.cache),
            StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(site -> site.kind)
    ).apply(instance, OssuarySite::new));
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final RegistryObject<StructureType<OssuarySite>> TYPE =
            TYPES.register("ossuary_site", () -> () -> CODEC);
    private static final RegistryObject<StructurePieceType> PIECE = PIECES.register("ossuary_site",
            () -> (ctx, tag) -> new MosslightPiece(OssuarySite.PIECE.get(), ctx.structureTemplateManager(), tag));

    private final Kind kind;

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private OssuarySite(StructureSettings settings, Optional<HiddenCache> cache, Kind kind) {
        super(settings, cache);
        this.kind = kind;
    }

    @Override public StructureType<?> type() { return TYPE.get(); }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return new BoundingBox(box.minX() - BLEND, box.minY(), box.minZ() - BLEND,
                box.maxX() + BLEND, box.maxY(), box.maxZ() + BLEND);
    }

    double edge(BoundingBox box, int x, int z) {
        int dx = Math.max(0, Math.max(box.minX() + 6 - x, x - box.maxX() + 6));
        int dz = Math.max(0, Math.max(box.minZ() + 6 - z, z - box.maxZ() + 6));
        return Math.hypot(dx, dz) - 6;
    }

    // 长轴跟着模板转动。鲸肋落脚在两岸，中段脊骨越过槽谷，船底则卡在两端的岩台上。
    int ground(BoundingBox box, Rotation rotation, int x, int z) {
        int base = box.minY();
        if (kind != Kind.WHALE_FALL && kind != Kind.STRANDED_GALLEON &&
                kind != Kind.SALTWIND_HARBOR && kind != Kind.BRINE_IRON_PIT) return base;
        var axis = rotation.rotate(Direction.EAST);
        int dx = x - box.getCenter().getX(), dz = z - box.getCenter().getZ();
        int along = dx * axis.getStepX() + dz * axis.getStepZ();
        int across = dz * axis.getStepX() - dx * axis.getStepZ();
        if (kind == Kind.BRINE_IRON_PIT) return base + (Math.abs(along) <= 10 && Math.abs(across) <= 7 ? 0 : 9);
        if (kind == Kind.SALTWIND_HARBOR) return base + (across <= 5 || Math.abs(along) >= 26 ? 5 : 0);
        if (kind == Kind.WHALE_FALL) {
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
        if (!kind.zone.clear(context, context.chunkPos())) return Optional.empty();
        var terrain = new ForestTerrain(context.seed());
        int cx = center.getX(), cz = center.getZ();
        long floor = Math.round(terrain.seabed(cx, cz, 1));
        int grade = switch (kind.zone) {
            case WHALE, LANDMARK -> (int)Mth.clamp(floor, -37, -31);
            case ROUTE -> (int)Mth.clamp(floor, -42, -27);
            case SHELTER -> (int)Mth.clamp(floor, -47, -22);
        };
        int entrance = kind == Kind.TIDE_LIFT ? landing(context, generator, cx, cz) : 0;
        if (entrance == Integer.MIN_VALUE) return Optional.empty();
        int base = switch (kind) {
            case BRINE_IRON_PIT -> grade - 9;
            case SALTWIND_HARBOR -> grade - 3;
            case TIDE_LIFT -> entrance - Math.round((entrance - grade) / 4F) * 4;
            default -> grade;
        };
        if (base < context.heightAccessor().getMinBuildHeight() + 6) return Optional.empty();
        // 同一长宽的四个朝向共用一次地形判断，不重复计算地表高度。
        int checked = 0;
        for (Rotation turn : Rotation.getShuffled(context.random())) {
            boolean swap = turn == Rotation.CLOCKWISE_90 || turn == Rotation.COUNTERCLOCKWISE_90;
            int shape = swap && kind.halfDepth != kind.halfWidth ? 2 : 1;
            if ((checked & shape) != 0) continue;
            checked |= shape;
            int rx = swap ? kind.halfDepth : kind.halfWidth;
            int rz = swap ? kind.halfWidth : kind.halfDepth;
            if (!fits(context, generator, center, terrain, base, rx, rz)) continue;
            return Optional.of(new GenerationStub(center, builder -> {
                builder.addPiece(part(context, kind.id, center.atY(base), turn, kind.halfWidth, kind.halfDepth));
                if (kind != Kind.TIDE_LIFT) return;
                // 井底自带四格双向气泡柱。井筒全部在起始区块内，自下而上逐节接到地表。
                for (int y = base + 4; y < entrance; y += 4) {
                    builder.addPiece(part(context, "tide_lift_shaft", center.atY(y), turn, 2, 2));
                }
                builder.addPiece(part(context, "tide_lift_top", center.atY(entrance), turn, 5, 5));
            }));
        }
        return Optional.empty();
    }

    private static MosslightPiece part(GenerationContext context, String name, BlockPos center, Rotation rotation, int rx, int rz) {
        BlockPos corner = center.offset(new BlockPos(-rx, 0, -rz).rotate(rotation));
        var id = new ResourceLocation(MOD_ID, "ossuary_sea/" + name);
        return new MosslightPiece(PIECE.get(), context.structureTemplateManager(), id, corner, rotation);
    }

    private static int landing(GenerationContext context, NoiseBasedChunkGenerator generator, int cx, int cz) {
        int surface = generator.getFirstOccupiedHeight(cx, cz, Heightmap.Types.OCEAN_FLOOR_WG,
                context.heightAccessor(), context.randomState());
        if (surface < generator.getSeaLevel() || surface > 150) return Integer.MIN_VALUE;
        for (int dx = -5; dx <= 5; dx += 5) for (int dz = -5; dz <= 5; dz += 5) {
            if (dx == 0 && dz == 0) continue;
            int other = generator.getFirstOccupiedHeight(cx + dx, cz + dz, Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(), context.randomState());
            if (other < generator.getSeaLevel() || Math.abs(other - surface) > 1) return Integer.MIN_VALUE;
        }
        return surface;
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
