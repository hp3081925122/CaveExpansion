package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.*;
import net.minecraft.world.level.levelgen.structure.pieces.PiecesContainer;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.*;

final class CanopyHamlet extends CaveStructure {
    private static final String ID = "canopy_hamlet";
    private static final MapCodec<CanopyHamlet> CODEC = caveCodec(CanopyHamlet::new);
    private static final DeferredRegister<StructureType<?>> TYPES = DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES = DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    private static final DeferredHolder<StructureType<?>, StructureType<CanopyHamlet>> TYPE =
            TYPES.register(ID, () -> () -> CODEC);
    static final DeferredHolder<StructurePieceType, StructurePieceType> PIECE =
            PIECES.register(ID, () -> (ctx, tag) -> new MosslightPiece(CanopyHamlet.PIECE.get(), ctx.structureTemplateManager(), tag));

    static void register(IEventBus bus) {
        TYPES.register(bus);
        PIECES.register(bus);
    }

    private CanopyHamlet(StructureSettings settings, Optional<HiddenCache> cache) {
        super(settings, cache);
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
        if (!forest(context, center.getX(), center.getZ())) return Optional.empty();
        for (Rotation facing : Rotation.getShuffled(context.random())) {
            Site site = choose(context, center, facing, Junction.NONE, null);
            if (site != null) return Optional.of(new GenerationStub(center, builder -> site.build(context, builder)));
        }
        return Optional.empty();
    }

    // 支桥随天井一起存档。只在选中完整树冠后打开栏杆，未连接的天井仍保留原有围护。
    static void connect(GenerationContext context, StructurePiecesBuilder builder, BlockPos top,
                        Rotation entrance, int upper, int lower) {
        if (!ForestLayout.canConnect(context, context.chunkPos())) return;
        for (int i = upper + 1; i <= lower + 3; i++) {
            int deck = top.getY() - i * 3;
            if (deck < -8) break;
            if (deck > 14) continue;
            Rotation facing = entrance.getRotated(Rotation.values()[(i + 2) % 4]);
            Site site = choose(context, top.atY(deck), facing, i == lower ? Junction.BALCONY : Junction.LANDING, null);
            if (site != null) {
                site.build(context, builder);
                return;
            }
        }
    }

    static boolean forest(GenerationContext context, int x, int z) {
        return context.biomeSource().getNoiseBiome(QuartPos.fromBlock(x), -3, QuartPos.fromBlock(z),
                context.randomState().sampler()).is(FOREST);
    }

    private record Crown(int x, int z, int base) {}
    private enum Junction { NONE, BALCONY, LANDING }

    // 在相邻地块选址时只预留有成对树冠和干燥井脚的聚落。复用同一套几何检查，不读取高度图或消耗生成随机数。
    static boolean reserves(GenerationContext context, ChunkPos pos, BoundingBox probe) {
        var center = pos.getMiddleBlockPosition(-12);
        for (Rotation facing : Rotation.values()) {
            if (choose(context, center, facing, Junction.NONE, probe) != null) return true;
        }
        return false;
    }

    private static Site choose(GenerationContext context, BlockPos origin, Rotation facing, Junction junction, BoundingBox probe) {
        ForestTerrain terrain = new ForestTerrain(context.seed());
        boolean linked = junction != Junction.NONE;
        var left = new ArrayList<Crown>();
        var right = new ArrayList<Crown>();
        // 从树心网格反推桥两端。局部正向为树屋门口，沿横轴架桥，避免切断贯通树干的天然旋梯。
        Rotation inverse = Rotation.values()[(4 - facing.ordinal()) % 4];
        int cx = Math.floorDiv(origin.getX(), 32), cz = Math.floorDiv(origin.getZ(), 32);
        for (int gx = cx - 2; gx <= cx + 2; gx++) {
            for (int gz = cz - 2; gz <= cz + 2; gz++) {
                var tree = terrain.tree(gx, gz);
                if (tree.rooted()) continue;
                var p = new BlockPos(tree.x() - origin.getX(), 0, tree.z() - origin.getZ()).rotate(inverse);
                int x = p.getX(), z = p.getZ();
                if (linked ? z < -54 || z > -26 : z < -24 || z > 11) continue;
                if (x >= -33 && x <= (linked ? -14 : -8)) left.add(new Crown(x, z, tree.base()));
                if (x >= 8 && x <= 31) right.add(new Crown(x, z, tree.base()));
            }
        }
        for (Crown a : left) for (Crown b : right) {
            int span = b.x - a.x;
            if (span < 24 || span > 43 || Math.abs(a.z - b.z) > 6 || Math.abs(a.base - b.base) > 7) continue;
            int deck = linked ? origin.getY() : Math.max(a.base, b.base) + 6;
            if (deck < Math.max(a.base, b.base) + 3 || deck > Math.min(a.base, b.base) + 13) continue;
            int bridge = Math.floorDiv(a.z + b.z, 2) + 8;
            BlockPos home = origin.atY(deck);
            BlockPos first = home.offset(new BlockPos(a.x, 0, a.z).rotate(facing));
            BlockPos second = home.offset(new BlockPos(b.x, 0, b.z).rotate(facing));
            BlockPos lift = first.offset(new BlockPos(-3, 0, 15).rotate(facing));
            // 屋身、吊桥、井底和连接天井的支路一起预留，旋转后再检查水平占地。
            var area = BoundingBox.encapsulatingPositions(linked ? List.of(first, second, lift, home)
                    : List.of(first, second, lift)).orElseThrow();
            var plot = area.inflatedBy(15);
            if (probe != null && !probe.intersects(plot.minX(), plot.minZ(), plot.maxX(), plot.maxZ())) continue;
            int floor = (int)Math.round(terrain.floorHeight(lift.getX(), lift.getZ(), 1));
            if (floor < ForestTerrain.WATER_LINE + 3 || !dryLanding(terrain, lift, floor)) continue;
            if (!ForestLayout.hamlet(context, plot, linked)) continue;
            if (probe == null && !clear(context, terrain, first, second, lift, deck)) continue;
            return new Site(home, facing, a, b, bridge, floor, junction);
        }
        return null;
    }

    static boolean dryLanding(ForestTerrain terrain, BlockPos pos, int floor) {
        for (int x = -4; x <= 4; x += 4) for (int z = -4; z <= 4; z += 4) {
            double y = terrain.floorHeight(pos.getX() + x, pos.getZ() + z, 1);
            if (y <= ForestTerrain.WATER_LINE || Math.abs(y - floor) > 2.5) return false;
        }
        return true;
    }

    private static boolean clear(GenerationContext context, ForestTerrain terrain, BlockPos a, BlockPos b, BlockPos lift, int deck) {
        // 周围区块须完整命中洞室采样，防止塔尖撞上收窄的洞顶。
        for (BlockPos p : new BlockPos[]{a, b, lift}) {
            int x = Math.floorDiv(p.getX(), 16) * 16, z = Math.floorDiv(p.getZ(), 16) * 16;
            for (int dx = -16; dx <= 32; dx += 16) for (int dz = -16; dz <= 32; dz += 16) {
                if (!forest(context, x + dx, z + dz)) return false;
            }
            int surface = context.chunkGenerator().getFirstOccupiedHeight(p.getX(), p.getZ(),
                    Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
            if (Math.min(surface - ForestCavern.SURFACE_CLEARANCE, terrain.roof(p.getX(), p.getZ(), 1))
                    < deck + 16) return false;
        }
        return true;
    }

    private record Site(BlockPos origin, Rotation facing, Crown a, Crown b, int bridge, int floor, Junction junction) {
        void build(GenerationContext context, StructurePiecesBuilder builder) {
            var parts = new Parts(context, builder, origin, facing);
            parts.add("lodge", a.x - 7, -5, a.z - 3);
            parts.add("watch", b.x - 7, -5, b.z - 3);
            parts.lift(a.x - 3, a.z + 15, floor, "hamlet_ranch");
            int start = a.x + 7, end = b.x - 7;
            for (int i = start; i <= end; i++) {
                int edge = Math.min(i - start, end - i);
                String part = switch (edge) {
                    case 0 -> "gate";
                    case 1 -> "arch";
                    case 2 -> i < end - 2 ? "down" : "up";
                    case 3 -> "sling";
                    default -> edge % 5 == 0 ? "lamp" : "span";
                };
                parts.add(part, i, edge <= 2 ? -3 : -4, bridge - 1);
            }
            if (junction == Junction.NONE) return;
            int lane = junction == Junction.BALCONY ? -4 : -3;
            int last = junction == Junction.BALCONY ? -7 : -4;
            // 丁字交叉处只移除面对支桥的两格栏杆。
            parts.add("opening", lane, 0, bridge + 2);
            parts.add("opening", lane, 1, last);
            for (int i = bridge + 3; i < last; i++) {
                int distance = last - i;
                String part = switch (distance) {
                    case 1 -> "gate";
                    case 2 -> "arch";
                    case 3 -> "up";
                    case 4 -> "sling";
                    default -> distance % 5 == 0 ? "lamp" : "span";
                };
                parts.rotated(part, lane + 2, distance <= 3 ? -3 : -4, i, Rotation.CLOCKWISE_90);
            }
        }
    }

    record Parts(GenerationContext context, StructurePiecesBuilder builder, BlockPos origin, Rotation facing) {
        // 聚落和集市共用升降井。井底先铺灵魂沙和缓冲池，由下往上拼水柱，最后封顶。
        void lift(int x, int z, int floor, String ranch) {
            int foot = floor - origin.getY();
            add("lift_foot", x - 3, foot - 3, z - 3);
            for (int y = foot + 4; y < -1;) {
                int height = y + 6 <= -1 ? 6 : 1;
                add(height == 6 ? "lift_six" : "lift_one", x - 2, y, z - 1);
                y += height;
            }
            add("lift_head", x - 2, -1, z - 2);
            // 井脚左右两侧各留一个候选位，入口朝向井脚。坡度太大时只保留原有升降井。
            ForestTerrain terrain = new ForestTerrain(context.seed());
            for (int side : new int[]{1, -1}) {
                BlockPos center = origin.offset(new BlockPos(x + side * 9, foot, z).rotate(facing));
                if (origin.getY() - floor < 10 || !dryLanding(terrain, center, floor)) continue;
                rotated(ranch, x + 4 * side, foot - 3, z - 4 * side,
                        side == 1 ? Rotation.NONE : Rotation.CLOCKWISE_180);
                break;
            }
        }

        void add(String name, int x, int y, int z) {
            rotated(name, x, y, z, Rotation.NONE);
        }

        void rotated(String name, int x, int y, int z, Rotation turn) {
            BlockPos corner = origin.offset(new BlockPos(x, y, z).rotate(facing));
            builder.addPiece(new MosslightPiece(PIECE.get(), context.structureTemplateManager(),
                    ResourceLocation.fromNamespaceAndPath(MOD_ID, ID + "/" + name), corner, facing.getRotated(turn)));
        }
    }

    @Override
    public void afterPlace(WorldGenLevel level, StructureManager structures, ChunkGenerator generator,
                           RandomSource random, BoundingBox clip, ChunkPos chunk, PiecesContainer pieces) {
        stabilizeRoof(level, clip, pieces);
        super.afterPlace(level, structures, generator, random, clip, chunk, pieces);
    }

    // 地下矿物先于建筑生成。只加固屋顶和栈道正上方裸露的沙砾底层，避免加载后落石封路。
    static void stabilizeRoof(WorldGenLevel level, BoundingBox clip, PiecesContainer pieces) {
        var terrain = new ForestTerrain(level.getSeed());
        for (var piece : pieces.pieces()) {
            if (piece.getType() != PIECE.get()) continue;
            var box = piece.getBoundingBox();
            for (int x = Math.max(box.minX(), clip.minX()); x <= Math.min(box.maxX(), clip.maxX()); x++) {
                for (int z = Math.max(box.minZ(), clip.minZ()); z <= Math.min(box.maxZ(), clip.maxZ()); z++) {
                    BlockPos p = new BlockPos(x, terrain.roof(x, z, 1), z);
                    if (level.getBlockState(p).is(Blocks.GRAVEL) && level.getBlockState(p.below()).isAir()) {
                        level.setBlock(p, Blocks.TUFF.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                }
            }
        }
    }
}
