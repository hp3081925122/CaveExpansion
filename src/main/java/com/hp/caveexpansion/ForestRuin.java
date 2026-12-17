package com.hp.caveexpansion;

import net.minecraft.util.Mth;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.BlockPos;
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
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;
import static com.hp.caveexpansion.ForestLayout.SiteGroup;
import static com.hp.caveexpansion.ForestTerrain.WATER_LINE;

final class ForestRuin extends Structure {
    private enum Kind implements StringRepresentable {
        LUMBERYARD("rotwood_lumberyard", 12, 11, 10, SiteGroup.YARD),
        COURTYARD("ancient_tree_courtyard", 14, 14, 18, SiteGroup.COURT),
        GLOWLAKE_FISHERY("glowlake_fishery", 6, 7, 13, SiteGroup.LAKE),
        MUSHROOM_COTTAGE("mushroom_cottage", 5, 6, 11, SiteGroup.HOMES),
        LOGGING_CAMP("logging_camp", 8, 9, 10, SiteGroup.HOMES),
        FOREST_WATCHTOWER("forest_watchtower", 4, 4, 16, SiteGroup.HOMES),
        GLOAM_BATTLE_TOWER("gloam_battle_tower", 10, 10, 55, SiteGroup.TOWER),
        TRAVELING_CARAVAN("traveling_caravan", 7, 6, 9, SiteGroup.HOMES),
        MOSSKIN_RANCH("mosskin_ranch", 11, 10, 11, SiteGroup.HOMES),
        ABANDONED_CAMP("abandoned_camp", 4, 5, 7, SiteGroup.REMAINS),
        OVERTURNED_CART("overturned_cart", 2, 4, 6, SiteGroup.REMAINS),
        INFESTED_COTTAGE("infested_cottage", 6, 7, 10, SiteGroup.REMAINS),
        GLOWLAKE_WRECK("glowlake_wreck", 8, 4, 13, SiteGroup.LAKE),
        BROKEN_LIFT("broken_lift", 5, 5, 19, SiteGroup.REMAINS),
        BROKEN_ARCH("broken_arch", 3, 6, 10, SiteGroup.RELICS),
        SUNKEN_TEMPLE("sunken_temple", 15, 15, 18, SiteGroup.LAKE),
        BURIED_CEMETERY("buried_cemetery", 12, 13, 10, SiteGroup.RELICS),
        STARSILVER_PALACE("starsilver_palace", 22, 22, 22, SiteGroup.PALACE);

        final String id;
        final int halfWidth, halfDepth, clearance;

        final SiteGroup group;

        Kind(String id, int halfWidth, int halfDepth, int clearance, SiteGroup group) {
            this.group = group;
            this.id = id;
            this.halfWidth = halfWidth;
            this.halfDepth = halfDepth;
            this.clearance = clearance;
        }

        @Override public String getSerializedName() { return id; }
    }

    static final int BLEND = 7;
    // 墓园模板以地下主墓室的地板为底，地表在其上十格。
    private static final int CEMETERY_DEPTH = 10;
    private static final Codec<ForestRuin> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            settingsCodec(instance), StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(ruin -> ruin.kind)
    ).apply(instance, ForestRuin::new));
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final RegistryObject<StructureType<ForestRuin>> TYPE =
            TYPES.register("forest_ruin", () -> () -> CODEC);
    static final RegistryObject<StructurePieceType> PIECE = PIECES.register("forest_ruin",
            () -> (ctx, tag) -> new MosslightPiece(ForestRuin.PIECE.get(), ctx.structureTemplateManager(), tag));
    private final Kind kind;

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private ForestRuin(StructureSettings settings, Kind kind) {
        super(settings);
        this.kind = kind;
    }

    @Override public StructureType<?> type() { return TYPE.get(); }

    @Override
    public BoundingBox adjustBoundingBox(BoundingBox box) {
        return new BoundingBox(box.minX() - BLEND, box.minY(), box.minZ() - BLEND,
                box.maxX() + BLEND, box.maxY(), box.maxZ() + BLEND);
    }

    // 以旋转后的模板边界计算圆角，避免在废墟四周切出矩形平台。
    double edge(BoundingBox box, int x, int z) {
        if (kind == Kind.COURTYARD) {
            return Math.hypot(x - box.minX() - 14, z - box.minZ() - 14) - 14;
        }
        int curve = Math.min(4, Math.min(kind.halfWidth, kind.halfDepth) / 2);
        int dx = Math.max(0, Math.max(box.minX() + curve - x, x - box.maxX() + curve));
        int dz = Math.max(0, Math.max(box.minZ() + curve - z, z - box.maxZ() + curve));
        return Math.hypot(dx, dz) - curve;
    }

    boolean aquatic() { return kind.group == SiteGroup.LAKE; }

    int groundY(BoundingBox box, Rotation turn, int x, int z) {
        if (kind == Kind.BURIED_CEMETERY) return box.minY() + CEMETERY_DEPTH;
        if (kind != Kind.GLOWLAKE_FISHERY) return box.minY();
        var facing = turn.rotate(net.minecraft.core.Direction.SOUTH);
        int shore = (x - box.getCenter().getX()) * facing.getStepX() + (z - box.getCenter().getZ()) * facing.getStepZ();
        return WATER_LINE + Mth.clamp(shore - 6, -3, 1);
    }

    private int foundation(ForestTerrain terrain, BlockPos center, int radius) {
        if (aquatic()) {
            double depth = WATER_LINE - terrain.floorHeight(center.getX(), center.getZ(), 1);
            if (kind == Kind.GLOWLAKE_FISHERY) return depth >= -1 && depth <= 4 ? WATER_LINE - 3 : Integer.MIN_VALUE;
            if (depth < 2) return Integer.MIN_VALUE;
            for (int dx = -radius; dx <= radius; dx += radius) for (int dz = -radius; dz <= radius; dz += radius) {
                if (terrain.floorHeight(center.getX() + dx, center.getZ() + dz, 1) > WATER_LINE + 1) return Integer.MIN_VALUE;
            }
            return WATER_LINE - 4;
        }
        if (kind == Kind.STARSILVER_PALACE) return ForestLayout.Foundation.VILLAGE.height(terrain, center);
        if (radius >= 10) return ForestLayout.Foundation.RUIN.height(terrain, center);
        double sum = 0, low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
        for (int dx = -radius; dx <= radius; dx += radius) for (int dz = -radius; dz <= radius; dz += radius) {
            double y = terrain.floorHeight(center.getX() + dx, center.getZ() + dz, 1);
            sum += y;
            low = Math.min(low, y);
            high = Math.max(high, y);
        }
        return low > WATER_LINE && high - low <= 7 ? (int)Math.round(sum / 9) : Integer.MIN_VALUE;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)
                || !generator.stable(NoiseGeneratorSettings.OVERWORLD)) return Optional.empty();
        BlockPos center = context.chunkPos().getMiddleBlockPosition(-12);
        int radius = Math.max(kind.halfWidth, kind.halfDepth);
        if (!CanopyHamlet.forest(context, center.getX(), center.getZ())
                || !ForestLayout.ruin(context, context.chunkPos(), kind.group, radius)) return Optional.empty();
        int border = radius < 8 ? 24 : 40;
        for (int dx = -border; dx <= border; dx += 16) for (int dz = -border; dz <= border; dz += 16) {
            if (!CanopyHamlet.forest(context, center.getX() + dx, center.getZ() + dz)) return Optional.empty();
        }

        ForestTerrain terrain = new ForestTerrain(context.seed());
        int base = foundation(terrain, center, radius);
        if (base == Integer.MIN_VALUE) return Optional.empty();
        for (int dx = -radius; dx <= radius; dx += radius) for (int dz = -radius; dz <= radius; dz += radius) {
            int x = center.getX() + dx, z = center.getZ() + dz;
            int surface = generator.getFirstOccupiedHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG,
                    context.heightAccessor(), context.randomState());
            if (Math.min(terrain.roof(x, z, 1), surface - ForestCavern.SURFACE_CLEARANCE)
                    <= base + kind.clearance) return Optional.empty();
        }
        for (Rotation turn : Rotation.getShuffled(context.random())) {
            BlockPos entry = center.offset(new BlockPos(0, 0, kind.halfDepth + BLEND).rotate(turn));
            double approach = terrain.floorHeight(entry.getX(), entry.getZ(), 1);
            if (kind == Kind.GLOWLAKE_FISHERY) {
                BlockPos lake = center.offset(new BlockPos(0, 0, -7).rotate(turn));
                if (approach <= WATER_LINE || approach > WATER_LINE + 5
                        || terrain.floorHeight(lake.getX(), lake.getZ(), 1) > WATER_LINE - 1) continue;
            } else if (!aquatic() && (approach <= WATER_LINE || Math.abs(approach - base) > 3)) continue;
            int bottom = kind == Kind.BURIED_CEMETERY ? base - CEMETERY_DEPTH : base;
            BlockPos corner = center.atY(bottom).offset(new BlockPos(-kind.halfWidth, 0, -kind.halfDepth).rotate(turn));
            String variant = switch (kind) {
                case ABANDONED_CAMP, OVERTURNED_CART, BROKEN_ARCH -> "_" + (1 + context.random().nextInt(3));
                default -> "";
            };
            var id = new ResourceLocation(MOD_ID, "forest_ruin/" + kind.id + variant);
            return Optional.of(new GenerationStub(center, builder -> builder.addPiece(
                    new MosslightPiece(PIECE.get(), context.structureTemplateManager(), id, corner, turn))));
        }
        return Optional.empty();
    }
}
