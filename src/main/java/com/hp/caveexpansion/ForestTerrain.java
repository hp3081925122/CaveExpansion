package com.hp.caveexpansion;

import net.minecraft.util.Mth;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import static com.hp.caveexpansion.Caveexpansion.FOREST;

/** 地形只依赖种子和世界坐标。各层使用不同盐值，避免多个尺度在原点叠出同一个峰。 */
final class ForestTerrain {
    static final int WATER_LINE = -48;
    static final int MIN_FLOOR = -54;
    static final int MIN_HEIGHT = 5;
    private static final int ROOF_BASE = 36, ROOF_RIDGE = 9, ROOF_DETAIL = 3;
    static final int MAX_ROOF = ROOF_BASE + ROOF_RIDGE + ROOF_DETAIL;
    private final long seed;

    ForestTerrain(long seed) {
        this.seed = seed;
    }

    // 结构选址和雕刻共用同一批气候采样点，四角插值让洞口在区块之间平滑收拢。
    record Coverage(Holder<Biome> forest, Holder<Biome> sea, Footprint woods, Footprint coast) {
        private static final Coverage EMPTY = new Coverage(null, null, Footprint.NONE, Footprint.NONE);

        static Coverage sample(BiomeSource source, Climate.Sampler climate, int chunkX, int chunkZ) {
            int trees = 0, shore = 0;
            Holder<Biome> forest = null, sea = null;
            boolean seaEnabled = HollowDepths.seaEnabled();
            for (int i = 0; i < 16; i++) {
                var biome = source.getNoiseBiome((chunkX + (i & 3) - 1) * 4, -3, (chunkZ + (i >> 2) - 1) * 4, climate);
                if (biome.is(FOREST)) {
                    forest = biome;
                    trees |= 1 << i;
                } else if (seaEnabled && biome.is(Caveexpansion.OSSUARY_SEA)) {
                    sea = biome;
                    shore |= 1 << i;
                }
            }
            if ((trees | shore) == 0) return EMPTY;
            var woods = Footprint.of(trees);
            var coast = Footprint.of(shore);
            return woods == Footprint.NONE && coast == Footprint.NONE ? EMPTY : new Coverage(forest, sea, woods, coast);
        }

        boolean empty() { return this == EMPTY; }

        boolean isSea(int x, int z) {
            return coast != Footprint.NONE && (woods == Footprint.NONE || coast.width(x, z) > woods.width(x, z));
        }

        double width(int x, int z) {
            return Math.max(woods.width(x, z), coast.width(x, z));
        }
    }

    record Footprint(double a, double b, double c, double d) {
        static final Footprint NONE = new Footprint(0, 0, 0, 0);

        static Footprint of(int mask) {
            if (mask == 0) return NONE;
            double a = weight(mask), b = weight(mask >> 1), c = weight(mask >> 4), d = weight(mask >> 5);
            return Math.max(Math.max(a,b), Math.max(c,d)) <= 0.2 ? NONE : new Footprint(a, b, c, d);
        }

        private static double weight(int mask) {
            return (4 * (mask >> 5 & 1) + 2 * Integer.bitCount(mask & 0x252)
                    + Integer.bitCount(mask & 0x505)) / 16.0;
        }

        double width(int x, int z) {
            if (this == NONE) return 0;
            double u = (x & 15) / 16.0, v = (z & 15) / 16.0;
            return widthFor(mix(mix(a,b,u), mix(c,d,u), v));
        }

        static double widthFor(double coverage) {
            double width = smooth((coverage - 0.2) / 0.72);
            return width < 0.06 ? 0 : width;
        }
    }

    long hash(int x, int z) {
        return hash(x, z, 0);
    }

    @FunctionalInterface
    interface TreePart {
        void add(int x, int y, int z, int radius, int height, boolean leaves);
    }

    // 雕刻和断树共用原始树形，避免沿连在一起的树叶搜到邻树。
    int thickness(int dx, int dz, int x, int z, int radius, int height, boolean leaves) {
        double dist = (dx * dx + dz * dz) / (double) (radius * radius);
        if (leaves) dist += (hash(x, z) & 7) * 0.026;
        if (dist > 1) return -1;
        return Math.max(leaves ? 0 : 1, (int) (height * Math.sqrt(1 - dist)));
    }

    // 树冠建筑和洞室共用树心，不能让两处独立抽取树木的位置或高度。
    record Tree(int x, int z, long shape) {
        int base() { return (int)(shape >> 8 & 15) - 10; }
        boolean rooted() { return (shape >>> 56 & 7) == 0; }
        double phase() { return (shape >> 12 & 255) * Math.PI / 128; }
        int tip(int branch) { return base() + (int)(shape >> (35 + branch * 3) & 7); }
        int leafTop(int branch) { return tip(branch) + 3 + branch % 2; }
        int radius() { return rooted() ? 3 : 2 + (int) (shape >> 20 & 1); }

        void crown(TreePart part) {
            for (int i = 0; i < 7; i++) {
                double angle = phase() + i * Math.PI * 2 / 7;
                double dx = Math.cos(angle), dz = Math.sin(angle);
                int length = 6 + (int) (shape >> (21 + i * 2) & 3);
                int tip = tip(i);
                for (int j = 0; j <= length; j++) {
                    int bx = x + (int) Math.round(dx * j), bz = z + (int) Math.round(dz * j);
                    part.add(bx, tip + length - j, bz, j < 4 ? 2 : 1, 2, false);
                    if (j == length) part.add(bx, tip, bz, 4 + i % 3, 3 + i % 2, true);
                }
            }
            part.add(x, base() - 2, z, 6, 4, true);
        }
    }

    Tree tree(int gx, int gz) {
        long shape = hash(gx + 137, gz - 59);
        return new Tree(gx * 32 + 9 + (int)(shape & 15), gz * 32 + 9 + (int)(shape >> 4 & 15), shape);
    }

    private long hash(int x, int z, long salt) {
        long v = seed ^ salt ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xD1B54A32D192ED03L);
        v = (v ^ v >>> 30) * 0xBF58476D1CE4E5B9L;
        v = (v ^ v >>> 27) * 0x94D049BB133111EBL;
        return v ^ v >>> 31;
    }

    static double smooth(double t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    static double mix(double a, double b, double t) {
        return a + (b - a) * t;
    }

    double noise(double x, double z, int scale) {
        double sx = x / scale, sz = z / scale;
        int u = (int)Math.floor(sx), v = (int)Math.floor(sz);
        double a = smooth(sx - u);
        double b = smooth(sz - v);
        long salt = 0x632BE59BD9B4E019L * scale;
        return mix(mix(hash(u,v,salt), hash(u+1,v,salt), a),
                mix(hash(u,v+1,salt), hash(u+1,v+1,salt), a), b) * 0x1.0p-63;
    }

    // 独立维度没有群系边界，用两层起伏形成宽阔洞厅、收窄的山口和贯通岩柱。
    double cavernWidth(int x, int z) {
        double ridge = noise(x, z, 61) + 0.22 * noise(x, z, 23) + 0.08 * noise(x, z, 9);
        return smooth((0.75 - ridge) / 0.34);
    }

    double floorHeight(int x, int z, double width) {
        // 大尺度的谷地与缓坡承接高台，低频偏移让坡脊弯曲，短波只负责地表小起伏。
        double bendX = 12 * noise(x,z,47);
        double bendZ = 10 * noise(x,z,53);
        double ridge = noise(x+bendX,z+bendZ,67);
        double terrace = smooth((ridge+0.32)/0.75);
        double slope = 9.0*noise(x,z,43) + 4.0*noise(x,z,23) + 1.5*noise(x,z,10);
        double valley = Mth.clamp(-46 + 14*terrace + slope, MIN_FLOOR, -22);
        return mix(-10, valley, width);
    }

    // 海床横跨盐滩、层状岸阶和深切的水道。侵蚀线两边保留可步行的浅坡。
    double seabed(int x, int z, double width) {
        double meander = noise(x + 14 * noise(x, z, 48), z + 12 * noise(x, z, 37), 63);
        double shelf = 10 * smooth((meander - 0.21) / 0.3) + 5 * smooth((meander - 0.56) / 0.16);
        double channel = 1 - smooth((Math.abs(meander + 0.28) - 0.028) / 0.15);
        double floor = -35 + shelf - 16 * channel + 4 * noise(x, z, 32) + 1.8 * noise(x, z, 13)
                + 0.7 * noise(x, z, 6);
        return mix(-10, Math.max(MIN_FLOOR, floor), width);
    }

    int seaRoof(int x, int z, double width) {
        double strata = noise(x, z, 47) + 0.24 * noise(x, z, 15);
        double ceiling = 26 + 10 * strata - 8 * smooth((-strata - 0.36) * 2) + 2 * noise(x, z, 7);
        return (int) Math.round(mix(-10, ceiling, width));
    }

    // 按结构集的真实分布排查候选点，不请求相邻区块。
    static boolean nearCandidate(Structure.GenerationContext context, ChunkPos center, ResourceLocation id, int radius) {
        var set = context.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(id);
        if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement placement)) return false;
        int step = placement.spacing();
        for (int x = Math.floorDiv(center.x - radius, step); x <= Math.floorDiv(center.x + radius, step); x++) {
            for (int z = Math.floorDiv(center.z - radius, step); z <= Math.floorDiv(center.z + radius, step); z++) {
                if (center.getChessboardDistance(placement.getPotentialStructureChunk(context.seed(), x * step, z * step))
                        <= radius) return true;
            }
        }
        return false;
    }

    int roof(int x, int z, double width) {
        double ceiling = ROOF_BASE + ROOF_RIDGE*noise(x,z,37) + ROOF_DETAIL*noise(x,z,9);
        return (int)Math.round(mix(-10, ceiling, width));
    }
}
