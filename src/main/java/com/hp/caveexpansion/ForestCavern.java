package com.hp.caveexpansion;

import com.mojang.logging.LogUtils;
import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.TerrainAdjustment;
import net.minecraft.world.level.levelgen.structure.structures.MineshaftStructure;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.ChunkDataEvent;
import net.minecraftforge.event.level.ChunkEvent;
import net.minecraftforge.eventbus.api.IEventBus;

import static com.hp.caveexpansion.Caveexpansion.*;
import static com.hp.caveexpansion.ForestTerrain.*;

public final class ForestCavern {
    static final int SURFACE_CLEARANCE = 12;
    private static final String ROOF_NBT = "CavePendingRoof";

    static void register(IEventBus bus) {
        MinecraftForge.EVENT_BUS.addListener(ForestCavern::savePendingRoof);
        MinecraftForge.EVENT_BUS.addListener(ForestCavern::loadPendingRoof);
        MinecraftForge.EVENT_BUS.addListener(ForestCavern::stabilizeRoof);
    }

    private static void savePendingRoof(ChunkDataEvent.Save event) {
        byte[] heights = ((PendingRoof) event.getChunk()).caveexpansion$getRoof();
        if (heights != null && heights.length == 256) {
            event.getData().putByteArray(ROOF_NBT, heights);
        }
    }

    private static void loadPendingRoof(ChunkDataEvent.Load event) {
        // 旧版可能将其他维度的洞顶高度写入同坐标的完整区块，已完成的区块不能重放修复。
        if (event.getChunk() instanceof LevelChunk) return;
        if (event.getData().contains(ROOF_NBT)) {
            byte[] heights = event.getData().getByteArray(ROOF_NBT);
            if (heights.length == 256) {
                ((PendingRoof) event.getChunk()).caveexpansion$setRoof(heights);
            }
        }
    }

    // 邻区块的沙砾矿脉也可能改写岩壳。等所有装饰完成，在首次方块更新前只检查本区块的两层原始岩顶。
    private static void stabilizeRoof(ChunkEvent.Load event) {
        if (!(event.getChunk() instanceof LevelChunk chunk)) return;
        PendingRoof roof = (PendingRoof) chunk;
        byte[] heights = roof.caveexpansion$getRoof();
        if (heights != null) roof.caveexpansion$setRoof(null);
        if (heights == null || heights.length != 256) return;
        if (!event.isNewChunk() || !HollowDepths.supportsForest(chunk.getLevel())) {
            LogUtils.getLogger().debug("[Cave Expansion] Discarded stale roof data for chunk {} in {}",
                    chunk.getPos(), chunk.getLevel().dimension().location());
            return;
        }
        var sections = chunk.getSections();
        int skipped = 0;
        int restored = 0;
        for (int i = 0; i < 256; i++) {
            // 相对于洞底下限编码，零表示此列没有雕刻洞室。
            int high = MIN_FLOOR + heights[i];
            if (high < MIN_FLOOR + MIN_HEIGHT || high > MAX_ROOF) continue;
            int x = i & 15, z = i >> 4;
            for (int y = high; y <= high + 1; y++) {
                int index = chunk.getSectionIndex(y);
                if (index < 0 || index >= sections.length) {
                    skipped++;
                    continue;
                }
                var section = sections[index];
                var state = section.getBlockState(x, y & 15, z);
                if (!state.is(Blocks.GRAVEL) && !state.is(Blocks.SAND) && !state.is(Blocks.RED_SAND)) continue;
                // 两者都是不透光的完整方块，直接替换区段数据，不触发邻区块加载或流体更新。
                section.setBlockState(x, y & 15, z, Blocks.DEEPSLATE.defaultBlockState());
                restored++;
            }
        }
        if (skipped > 0) {
            LogUtils.getLogger().debug("[Cave Expansion] Skipped {} out-of-range roof blocks in chunk {} in {}",
                    skipped, chunk.getPos(), chunk.getLevel().dimension().location());
        }
        if (restored > 0) {
            chunk.setUnsaved(true);
            LogUtils.getLogger().debug("[Cave Expansion] Stabilized {} falling roof blocks in chunk {}", restored, chunk.getPos());
        }
    }

    private final ChunkAccess chunk;
    private final NoiseBasedChunkGenerator generator;
    private final RandomState random;
    private final BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
    private final int x0, z0;
    private final ForestTerrain terrain;
    private static final int NO_STRUCTURE = Integer.MIN_VALUE;
    private final int[] structureTop = new int[256];
    private final boolean[] foundation = new boolean[256];
    private final boolean[] halfStep = new boolean[256];
    private final int[] floor = new int[256], roof = new int[256];
    private final BlockState log = LOG.get().defaultBlockState();
    private final BlockState leaves = LEAVES.get().defaultBlockState();
    private final BlockState fruit = FRUIT.get().defaultBlockState();

    private ForestCavern(ChunkAccess chunk, long seed, NoiseBasedChunkGenerator generator, RandomState random) {
        this.chunk = chunk;
        this.generator = generator;
        this.random = random;
        Arrays.fill(structureTop,NO_STRUCTURE);
        terrain = new ForestTerrain(seed);
        x0 = chunk.getPos().getMinBlockX();
        z0 = chunk.getPos().getMinBlockZ();
    }

    public static void generate(ChunkAccess chunk, NoiseBasedChunkGenerator generator, RandomState random, long seed, StructureManager structures) {
        BiomeSource source = generator.getBiomeSource();
        Climate.Sampler climate = random.sampler();
        var coverage = Coverage.sample(source, climate, chunk.getPos().x, chunk.getPos().z);
        if (!coverage.empty()) new ForestCavern(chunk, seed, generator, random).carve(coverage, source, climate, structures);
    }

    private void carve(Coverage coverage, BiomeSource source, Climate.Sampler climate, StructureManager structures) {
        boolean depths = HollowDepths.usesCaverns(generator);
        for (int i = 0; i < 256; i++) {
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            double width = depths ? terrain.cavernWidth(x,z) : coverage.width(x,z);
            if (width == 0) continue;
            boolean sea = coverage.isSea(x, z);
            int ceiling = sea ? terrain.seaRoof(x,z,width) : terrain.roof(x,z,width);
            int high = Math.min(ceiling, chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z) - SURFACE_CLEARANCE);
            double height = sea ? terrain.seabed(x,z,width) : terrain.floorHeight(x,z,width);
            int low = (int)Math.round(height);
            // 沿弯曲的腐殖带保留半格坡度，带外仍有整格地面供植物和生物生成。
            halfStep[i] = !sea && height > low && low >= WATER_LINE && width > 0.8
                    && Math.abs(terrain.noise(x,z,29)) < 0.21;
            if (high - low < MIN_HEIGHT) continue;
            floor[i] = low;
            roof[i] = high;
        }
        if (chunk.hasAnyStructureReferences()) protectFoundations(structures);
        if (!depths) {
            if (coverage.woods() != Footprint.NONE) sealWater(coverage.woods(), false);
            if (coverage.coast() != Footprint.NONE) sealWater(coverage.coast(), true);
            matchCavernBiomes(coverage,climate);
        }
        var shore = coverage.coast() == Footprint.NONE ? null : new OssuaryTerrain(chunk, terrain);
        byte[] heights = null;
        for (int i = 0; i < 256; i++) {
            if (roof[i] - floor[i] < MIN_HEIGHT) {
                floor[i] = roof[i] = 0;
                continue;
            }
            int x = x0 + (i & 15), z = z0 + (i >> 4);
            int low = floor[i], high = roof[i];
            for (int y = low + 1; y < high; y++) {
                if (!chunk.getBlockState(pos.set(x,y,z)).isAir()) {
                    chunk.setBlockState(pos, Blocks.CAVE_AIR.defaultBlockState(), false);
                }
            }
            // 岩壳覆盖切面，陡坡多补两层深板岩，避免薄壳下的含水层从侧面露出。
            put(x,high,z,Blocks.DEEPSLATE.defaultBlockState());
            put(x,high+1,z,Blocks.DEEPSLATE.defaultBlockState());
            if (heights == null) heights = new byte[256];
            heights[i] = (byte)(high - MIN_FLOOR);
            if (shore != null && coverage.isSea(x, z)) {
                shore.column(x, z, low, high, structureTop[i] != NO_STRUCTURE || foundation[i]);
                continue;
            }
            int depth = high-low < 55 || foundation[i] ? 5 : 3;
            for (int j = 1; j <= depth; j++) put(x,low-j,z,Blocks.DEEPSLATE.defaultBlockState());
            if (foundation[i]) put(x,low,z,Blocks.TUFF.defaultBlockState());
            else ground(x,low,z,high-low,halfStep[i]);
            // 地表装饰保留在矿道下方，树冠不能穿过矿道、试炼密室等结构的内部。
            floor[i] = Math.max(low,structureTop[i]);
        }
        if (heights != null) ((PendingRoof) chunk).caveexpansion$setRoof(heights);
        if (shore != null) shore.outcrop();
        if (coverage.woods() == Footprint.NONE) return;
        // 每个候选树的全部随机量仅由树心决定。邻区块重建同一树形，各写自己的一段。
        for (int gx = Math.floorDiv(x0-16,32); gx <= Math.floorDiv(x0+31,32); gx++) {
            for (int gz = Math.floorDiv(z0-16,32); gz <= Math.floorDiv(z0+31,32); gz++) {
                var tree = terrain.tree(gx, gz);
                int x = tree.x(), z = tree.z();
                if (x < x0-16 || x > x0+31 || z < z0-16 || z > z0+31) continue;
                if (depths && terrain.cavernWidth(x, z) < 0.9) continue;
                if (source.getNoiseBiome(x >> 2, -3, z >> 2, climate).is(FOREST)) tree(tree);
            }
        }
    }

    // 海床或结构会截断洞室。只补邻列开挖后会露出的水，保留原版干洞的通道。
    private void sealWater(Footprint mask, boolean sea) {
        double a = mask.a(), b = mask.b(), c = mask.c(), d = mask.d();
        int sealed = 0;
        for (int i = 0; i < 256; i++) {
            int u = i & 15, v = i >> 4;
            int x = x0 + u, z = z0 + v;
            if (u > 0) sealed += sealSide(i,x,z,floor[i-1],roof[i-1],sea);
            if (u < 15) sealed += sealSide(i,x,z,floor[i+1],roof[i+1],sea);
            if (v > 0) sealed += sealSide(i,x,z,floor[i-16],roof[i-16],sea);
            if (v < 15) sealed += sealSide(i,x,z,floor[i+16],roof[i+16],sea);
            if (u > 0 && u < 15 && v > 0 && v < 15) continue;

            // 雕刻时邻区块可能还没有地形。东、南边界恰好是插值端点；
            // 西、北外一格的覆盖率增量最多为相邻采样权重差 1/2 的十六分之一。
            double edgeX = mix(a,c,v/16.0), edgeZ = mix(a,b,u/16.0);
            if (u == 0) sealed += sealBorder(i,x,z,x-1,z,edgeX+1.0/32,sea);
            if (u == 15) sealed += sealBorder(i,x,z,x+1,z,mix(b,d,v/16.0),sea);
            if (v == 0) sealed += sealBorder(i,x,z,x,z-1,edgeZ+1.0/32,sea);
            if (v == 15) sealed += sealBorder(i,x,z,x,z+1,mix(c,d,u/16.0),sea);
        }
        if (sealed > 0) {
            LogUtils.getLogger().debug("[Cave Expansion] Sealed {} exposed water blocks in chunk {}",sealed,chunk.getPos());
        }
    }

    private int sealBorder(int i, int x, int z, int nx, int nz, double coverage, boolean sea) {
        double width = Footprint.widthFor(coverage);
        if (width == 0) return 0;
        int high = sea ? terrain.seaRoof(nx,nz,width) : terrain.roof(nx,nz,width);
        // 仅在补岩会伸出海床时采样对面的原始地形，避免深海出现沿区块边界的石墙。
        // 原版返回首个空位，比区块高度图中的实心表面高一格。
        int surface = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG,x,z) + 1;
        if (high > surface && chunk.getBlockState(pos.set(x,surface,z)).is(Blocks.WATER)) {
            int neighbor = generator.getBaseHeight(nx,nz,Heightmap.Types.OCEAN_FLOOR_WG,chunk,random);
            high = Math.min(high,neighbor-1-SURFACE_CLEARANCE);
        }
        double low = sea ? terrain.seabed(nx,nz,width) : terrain.floorHeight(nx,nz,width);
        return sealSide(i,x,z,(int)Math.round(low),high,sea);
    }

    private int sealSide(int i, int x, int z, int low, int high, boolean sea) {
        if (high-low < 5) return 0;
        int bottom = (sea ? low : Math.max(WATER_LINE,low))+1;
        if (roof[i]-floor[i] < 5) return sealRange(x,z,bottom,high);
        // 洞顶已有两层岩壳，洞底至少有三层垫岩，中间会被挖空，无需扫描。
        return sealRange(x,z,Math.max(bottom,roof[i]+2),high)
                + sealRange(x,z,bottom,Math.min(high,floor[i]-3));
    }

    private int sealRange(int x, int z, int from, int to) {
        int count = 0;
        for (int y = from; y < to; y++) {
            if (chunk.getBlockState(pos.set(x,y,z)).is(Blocks.WATER)) {
                chunk.setBlockState(pos,Blocks.DEEPSLATE.defaultBlockState(),false);
                count++;
            }
        }
        return count;
    }

    // 气候采样只决定洞室的平面范围。每四格按实际洞室高度补齐群系，其他位置保留原调色板。
    private void matchCavernBiomes(Coverage coverage, Climate.Sampler climate) {
        int bottom = Integer.MAX_VALUE, top = Integer.MIN_VALUE;
        for (int i = 0; i < 256; i++) {
            if (roof[i]-floor[i] < 16) continue;
            bottom = Math.min(bottom,floor[i]-3);
            top = Math.max(top,roof[i]+1);
        }
        if (bottom > top) return;
        int qx = QuartPos.fromBlock(x0), qz = QuartPos.fromBlock(z0);
        for (int sy = bottom >> 4; sy <= top >> 4; sy++) {
            var section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
            section.fillBiomesFromNoise((x,y,z,sampler) -> {
                int i = (x-qx)*4 + (z-qz)*64;
                int blockY = QuartPos.toBlock(y);
                if (roof[i]-floor[i] >= 16 && blockY >= floor[i]-3 && blockY <= roof[i]+1) {
                    return coverage.isSea(x << 2, z << 2) ? coverage.sea() : coverage.forest();
                }
                return section.getNoiseBiome(x & 3,y & 3,z & 3);
            },climate,qx,QuartPos.fromSection(sy),qz);
        }
    }

    // 原版带地形适配的结构在引用区周围有十二格余量，岩台在余量内逐渐放坡。
    private void protectFoundations(StructureManager structures) {
        int[] original = floor.clone();
        for (var start : structures.startsForStructure(chunk.getPos(),
                s -> s instanceof MineshaftStructure || s instanceof LanternWaystation || s instanceof MosslightVillage || s instanceof MosskinRing
                        || s instanceof MosslightMine || s instanceof GiantInsectNest || s instanceof StarrootSkylight || s instanceof ForestRuin
                        || s instanceof OssuarySite || s.terrainAdaptation() != TerrainAdjustment.NONE)) {
            if (start.getStructure() instanceof OssuarySite site) {
                var piece = start.getPieces().get(0);
                var box = piece.getBoundingBox();
                for (int i = 0; i < 256; i++) {
                    if (roof[i] - floor[i] < MIN_HEIGHT) continue;
                    int x = x0 + (i & 15), z = z0 + (i >> 4);
                    double edge = site.edge(box, x, z);
                    if (edge >= OssuarySite.BLEND) continue;
                    boolean inside = box.intersects(x, z, x, z);
                    if (!inside && structureTop[i] != NO_STRUCTURE) continue;
                    int base = site.ground(box, piece.getRotation(), x, z);
                    if (inside) {
                        floor[i] = base;
                        structureTop[i] = Math.max(structureTop[i], box.maxY() + 1);
                    } else floor[i] = (int)Math.round(mix(floor[i], base, smooth(1 - edge / OssuarySite.BLEND)));
                }
                continue;
            }
            if (start.getStructure() instanceof StarrootSkylight) {
                // 树冠支路可能延伸到邻树，井底仍应以第一节井筒为中心。
                var shaft = start.getPieces().get(0).getBoundingBox();
                int bottom = shaft.minY();
                for (var part : start.getPieces()) {
                    if (part.getType() == StarrootSkylight.PIECE.get()) bottom = Math.min(bottom, part.getBoundingBox().minY());
                }
                reserveSettlement(shaft, bottom - shaft.minY(), 0);
                continue;
            }
            if (start.getStructure() instanceof GiantInsectNest) {
                reserveNest(start.getBoundingBox(), start.getPieces().get(0).getRotation().rotate(Direction.SOUTH));
                continue;
            }
            if (start.getStructure() instanceof ForestRuin ruin) {
                // 结构起点的包围盒包含过渡带。只按模板本体整地，避免把周围的腐叶土也换成凝灰岩。
                var ruinPiece = start.getPieces().get(0);
                var box = ruinPiece.getBoundingBox();
                for (int i = 0; i < 256; i++) {
                    if (roof[i] - floor[i] < MIN_HEIGHT || foundation[i]) continue;
                    double edge = ruin.edge(box, x0 + (i & 15), z0 + (i >> 4));
                    if (edge >= ForestRuin.BLEND) continue;
                    int target = ruin.groundY(box, ruinPiece.getRotation(), x0 + (i & 15), z0 + (i >> 4));
                    floor[i] = (int)Math.round(mix(floor[i], target, smooth(1 - edge / ForestRuin.BLEND)));
                    halfStep[i] = false;
                    foundation[i] = edge <= 0 && !ruin.aquatic();
                    if (edge < 1.5) structureTop[i] = Math.max(structureTop[i], box.maxY() + 1);
                }
                continue;
            }
            if (start.getStructure() instanceof MosskinRing) {
                reserveSettlement(start.getBoundingBox(), 0, 1.0);
                continue;
            }
            if (start.getStructure() instanceof MosslightVillage) {
                reserveSettlement(start.getBoundingBox(), 0, 14.5);
                continue;
            }
            if (start.getStructure() instanceof MosslightMine) {
                reserveSettlement(start.getBoundingBox(), MosslightMine.FOUNDATION_DEPTH, 9.5);
                continue;
            }
            boolean mine = start.getStructure() instanceof MineshaftStructure;
            for (var piece : start.getPieces()) {
                if (piece instanceof LanternWaystation.Piece station) {
                    reserveWaystation(station);
                    continue;
                }
                if (!piece.isCloseToChunk(chunk.getPos(), mine ? 0 : 11)) continue;
                var box = piece.getBoundingBox();
                // 最高树冠位于第十六层。更高的矿井只经过树干，由原版开通走廊，不能抹掉下方整列树冠。
                if (box.minY() > 16 || box.maxY() < -54) continue;
                if (mine) {
                    // 废弃矿井会随机保留走廊顶层的方块，预留通道以免切出零散悬叶。
                    for (int x = Math.max(x0,box.minX()); x <= Math.min(x0+15,box.maxX()); x++) {
                        for (int z = Math.max(z0,box.minZ()); z <= Math.min(z0+15,box.maxZ()); z++) {
                            int i = (z-z0)*16+x-x0;
                            if (box.minY() < roof[i] && box.maxY() > original[i]) {
                                structureTop[i] = Math.max(structureTop[i],box.maxY()+1);
                            }
                        }
                    }
                    continue;
                }
                for (int i = 0; i < 256; i++) {
                    if (roof[i] == floor[i]) continue;
                    int x = x0+(i&15), z = z0+(i>>4);
                    int dx = Math.max(0, Math.max(box.minX()-x, x-box.maxX()));
                    int dz = Math.max(0, Math.max(box.minZ()-z, z-box.maxZ()));
                    int distanceSq = dx*dx + dz*dz;
                    if (distanceSq >= 121) continue;
                    double t = smooth(1 - Math.sqrt(distanceSq)/11);
                    int base = (int)Math.round(mix(original[i], box.minY()-1, t));
                    floor[i] = Math.max(floor[i], base);
                    if (distanceSq == 0) {
                        foundation[i] = true;
                        structureTop[i] = Math.max(structureTop[i],box.maxY()+1);
                    }
                }
            }
        }
    }

    // 在模板局部坐标内合并主巢、两侧育幼囊和入口的地基。外沿留给洞底自然过渡。
    private void reserveNest(BoundingBox box, Direction entrance) {
        BlockPos center = box.getCenter();
        for (int i = 0; i < 256; i++) {
            if (roof[i] - floor[i] < 5 || foundation[i]) continue;
            double dx = x0 + (i & 15) + 0.5 - center.getX();
            double dz = z0 + (i >> 4) + 0.5 - center.getZ();
            double x = Math.abs(dx * entrance.getStepZ() - dz * entrance.getStepX());
            double z = dx * entrance.getStepX() + dz * entrance.getStepZ();
            double hall = Math.hypot(x, z + 6) - 17;
            double galleries = Math.hypot(Math.max(0, x - 15), z - 9) - 9;
            double gate = Math.hypot(x, Math.max(0, Math.abs(z - 17) - 5)) - 7;
            double edge = Math.min(hall, Math.min(galleries, gate));
            if (edge >= GiantInsectNest.BLEND) continue;
            floor[i] = (int) Math.round(mix(floor[i], box.minY(), smooth(1 - edge / GiantInsectNest.BLEND)));
            halfStep[i] = false;
            foundation[i] = edge <= 0;
            if (edge < 2) structureTop[i] = Math.max(structureTop[i], box.maxY() + 1);
        }
    }

    // 地面建筑共用圆角地基，矿井的包围盒从地下起算，整地时要还原井口标高。
    private void reserveSettlement(BoundingBox box, int depth, double core) {
        BlockPos center = box.getCenter();
        for (int i = 0; i < 256; i++) {
            if (roof[i] - floor[i] < 5 || foundation[i]) continue;
            double dx = Math.abs(x0 + (i & 15) + 0.5 - center.getX());
            double dz = Math.abs(z0 + (i >> 4) + 0.5 - center.getZ());
            double edge = Math.hypot(Math.max(0, dx - core), Math.max(0, dz - core)) - 9;
            if (edge >= MosslightVillage.BLEND_RADIUS) continue;
            double weight = smooth(1 - edge / MosslightVillage.BLEND_RADIUS);
            floor[i] = (int) Math.round(mix(floor[i], box.minY() + depth, weight));
            halfStep[i] = false;
            foundation[i] = edge <= 0;
            if (edge < 1.5) structureTop[i] = Math.max(structureTop[i], box.maxY() + 1);
        }
    }

    // 仅塔脚接地。桥下和悬屋下保留原来的洞底，树木从各段实际屋顶以上开始生长。
    private void reserveWaystation(LanternWaystation.Piece piece) {
        var box = piece.getBoundingBox();
        int margin = 2;
        for (int z = Math.max(z0,box.minZ()-margin); z <= Math.min(z0+15,box.maxZ()+margin); z++) {
            for (int x = Math.max(x0,box.minX()-margin); x <= Math.min(x0+15,box.maxX()+margin); x++) {
                int i = (z-z0)*16+x-x0;
                if (roof[i]-floor[i] < 5) continue;
                structureTop[i] = Math.max(structureTop[i],box.maxY()+1);
            }
        }
        if (!piece.isEntry() || !piece.isCloseToChunk(chunk.getPos(), LanternWaystation.BLEND_RADIUS)) return;
        BlockPos tower = piece.towerBase(), path = piece.pathCenter();
        for (int i = 0; i < 256; i++) {
            if (foundation[i] || roof[i]-floor[i] < 5) continue;
            int x = x0+(i&15), z = z0+(i>>4);
            int towerEdge = Math.max(Math.abs(x-tower.getX()),Math.abs(z-tower.getZ()))-5;
            int pathEdge = Math.max(Math.abs(x-path.getX()),Math.abs(z-path.getZ()))-2;
            int distance = Math.min(towerEdge,pathEdge);
            if (distance >= LanternWaystation.BLEND_RADIUS) continue;
            double weight = smooth(1 - distance / (double)LanternWaystation.BLEND_RADIUS);
            floor[i] = (int)Math.round(mix(floor[i],box.minY(),weight));
            halfStep[i] = false;
            foundation[i] = distance < 0;
        }
    }

    private void ground(int x, int y, int z, int space, boolean bank) {
        long h = terrain.hash(x,z);
        if (y < WATER_LINE) {
            put(x,y,z,h % 23 == 0 ? ALGAE.get().defaultBlockState() : Blocks.CLAY.defaultBlockState());
            for (int wy = y+1; wy <= WATER_LINE; wy++) put(x,wy,z,Blocks.WATER.defaultBlockState());
            return;
        }
        if (space < 18) {
            put(x,y,z,Blocks.TUFF.defaultBlockState());
            return;
        }
        if (bank) {
            put(x,y,z,HUMUS.get().defaultBlockState());
            put(x,y+1,z,BANK.get().defaultBlockState());
            return;
        }
        double patch = terrain.noise(x,z,11) + (h&7)*0.028;
        boolean moss = patch > 0.28;
        put(x,y,z,moss ? Blocks.MOSS_BLOCK.defaultBlockState() : HUMUS.get().defaultBlockState());
        // 潮湿的洼地留给蓝铃，干燥坡脊上生长橙色叶尖的余烬蕨。
        int roll = (int)(h >>> 9 & 255);
        double glade = terrain.noise(x,z,17);
        if (roll < (y <= WATER_LINE+2 ? 34 : glade > 0.38 ? 23 : 3)) {
            put(x,y+1,z,MOONBELL.get().defaultBlockState());
        } else if (roll >= 230 && (glade < -0.12 || patch < -0.35)) {
            put(x,y+1,z,FERN.get().defaultBlockState());
        } else if (moss && (h & 3) == 0) {
            put(x,y+1,z,Blocks.MOSS_CARPET.defaultBlockState());
        }
    }

    private void put(int x, int y, int z, BlockState state) {
        chunk.setBlockState(pos.set(x,y,z),state,false);
    }

    private void tree(ForestTerrain.Tree tree) {
        int x = tree.x(), z = tree.z(), base = tree.base();
        long h = tree.shape();
        double phase = tree.phase();
        int radius = tree.radius();
        boolean rooted = tree.rooted();
        boolean fallen = (h >>> 56 & 7) == 7;
        boolean alongX = h < 0;
        BlockState sideways = log.setValue(RotatedPillarBlock.AXIS, alongX ? Direction.Axis.X : Direction.Axis.Z);
        // 每棵树固定选一条根须，在根尖与岩顶接合处形成矿脉。相邻区块使用同一树心和角度。
        double veinAngle = (Math.floorMod(h >>> 44, 5) * Math.PI * 2 - phase) / 5;
        int veinX = (int)Math.round((radius + 7.0) * Math.cos(veinAngle));
        int veinZ = (int)Math.round((radius + 7.0) * Math.sin(veinAngle));
        tree.crown(this::blob);
        for (int i = 0; i < 256; i++) {
            if (roof[i] <= floor[i]) continue;
            int bx = x0 + (i & 15), bz = z0 + (i >> 4);
            int dx = bx-x, dz = bz-z;
            double r = Math.sqrt(dx*dx + dz*dz);
            if (r > 16) continue;
            double spur = Math.pow(Math.max(0,Math.cos(5*Math.atan2(dz,dx)+phase)), 3);
            int start = r <= radius ? base : roof[i] - (int)((radius+1+spur*8-r)*0.8);
            for (int y = Math.max(floor[i]+1,start); y < roof[i]; y++) put(bx,y,bz,log);
            if (structureTop[i] != NO_STRUCTURE) continue;
            int veinDistance = (dx-veinX)*(dx-veinX) + (dz-veinZ)*(dz-veinZ);
            if (roof[i] - floor[i] > 18 && (veinDistance <= 1 || veinDistance == 2 && (terrain.hash(bx,bz) & 3) == 0)
                    && chunk.getBlockState(pos.set(bx,roof[i],bz)).is(Blocks.DEEPSLATE)) {
                put(bx,roof[i],bz,StarvineSilver.ORE.get().defaultBlockState());
            }
            if (rooted && Math.max(Math.abs(dx),Math.abs(dz)) <= 4) {
                spiral(bx,bz,i,dx,dz,base);
                continue;
            }
            if (fallen && floor[i] >= WATER_LINE && roof[i]-floor[i] > 10) {
                int along = alongX ? dx : dz;
                int across = (alongX ? dz : dx) - (int)Math.round(along * 0.24);
                if (Math.abs(along) <= 10 && Math.abs(across) <= 1) {
                    int top = floor[i] + (across == 0 ? 3 : 2);
                    for (int y = floor[i]+1; y <= top; y++) put(bx,y,bz,sideways);
                    if ((terrain.hash(bx,bz) & 3) == 0) put(bx,top+1,bz,Blocks.MOSS_CARPET.defaultBlockState());
                }
            }
            if (floor[i] >= WATER_LINE && r < 12 && (terrain.hash(bx,bz) & 15) < 12-r
                    && chunk.getBlockState(pos.set(bx,floor[i]+1,bz)).isAir()) {
                put(bx,floor[i]+1,bz,LITTER.get().defaultBlockState());
            }
            if ((terrain.hash(bx,bz) & 15) != 0 || r < radius || r > 14) continue;
            for (int y = Math.max(floor[i]+3,base-7); y <= Math.min(roof[i]-1,base+11); y++) {
                if (chunk.getBlockState(pos.set(bx,y,bz)) != leaves) continue;
                int count = 3 + (int)(terrain.hash(bx,bz) >> 8 & 7);
                for (int j = 1; j <= count && y-j > floor[i]+2; j++) {
                    if (!chunk.getBlockState(pos.set(bx,y-j,bz)).isAir()) break;
                    put(bx,y-j,bz,fruit);
                }
                break;
            }
        }
    }

    // 每圈十二级，内沿相邻格的角度差小于一级。穿过枝叶时留出两格净空。
    private void spiral(int x, int z, int i, int dx, int dz, int base) {
        int r = Math.max(Math.abs(dx),Math.abs(dz));
        if (r <= 3) {
            for (int y = floor[i]+1; y < roof[i]; y++) put(x,y,z,log);
            return;
        }

        // 正方形阶道的四角不与树干共面，先清出转角再铺台阶，防止残枝仅对角相接。
        if (Math.abs(dx)==4 && Math.abs(dz)==4) {
            for (int y = Math.max(floor[i]+1,base-7); y < Math.min(roof[i],base+20); y++) put(x,y,z,Blocks.CAVE_AIR.defaultBlockState());
        }
        int offset = Math.floorMod((int)Math.floor(Math.atan2(dz,dx) * 6 / Math.PI),12);
        for (int y = -60+offset; y <= base+13 && y+2 < roof[i]; y += 12) {
            if (y <= floor[i]) continue;
            put(x,y,z,log);
            put(x,y+1,z,Blocks.CAVE_AIR.defaultBlockState());
            put(x,y+2,z,Blocks.CAVE_AIR.defaultBlockState());
        }
    }

    private void blob(int x, int y, int z, int r, int height, boolean foliage) {
        for (int bx = Math.max(x0,x-r); bx <= Math.min(x0+15,x+r); bx++) {
            for (int bz = Math.max(z0,z-r); bz <= Math.min(z0+15,z+r); bz++) {
                int i = (bz-z0)*16 + bx-x0;
                // 建筑或洞壁截断树冠中心面时，不保留孤立的上下尖角。
                if (foliage && (floor[i] >= y || roof[i] <= y)) continue;
                // 木质分枝在穿过阶道的地方也要有连续厚度。
                int dy = terrain.thickness(bx-x, bz-z, bx, bz, r, height, foliage);
                if (dy < 0) continue;
                for (int by = Math.max(floor[i]+1,y-dy); by <= Math.min(roof[i]-1,y+dy); by++) {
                    if (!foliage || chunk.getBlockState(pos.set(bx,by,bz)).isAir()) {
                        put(bx,by,bz,foliage ? leaves : log);
                    }
                }
            }
        }
    }
}
