package com.hp.caveexpansion;

/** 地形只依赖种子和世界坐标。各层使用不同盐值，避免多个尺度在原点叠出同一个峰。 */
final class ForestTerrain {
    static final int WATER_LINE = -48;
    private final long seed;

    ForestTerrain(long seed) {
        this.seed = seed;
    }

    long hash(int x, int z) {
        return hash(x, z, 0);
    }

    private long hash(int x, int z, long salt) {
        long v = seed ^ salt ^ (x * 0x9E3779B97F4A7C15L) ^ (z * 0xD1B54A32D192ED03L);
        v = (v ^ v >>> 30) * 0xBF58476D1CE4E5B9L;
        v = (v ^ v >>> 27) * 0x94D049BB133111EBL;
        return v ^ v >>> 31;
    }

    static double smooth(double t) {
        t = Math.clamp(t, 0, 1);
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

    double floorHeight(int x, int z, double width) {
        // 大尺度的谷地与缓坡承接高台，低频偏移让坡脊弯曲，短波只负责地表小起伏。
        double bendX = 12 * noise(x,z,47);
        double bendZ = 10 * noise(x,z,53);
        double ridge = noise(x+bendX,z+bendZ,67);
        double terrace = smooth((ridge+0.32)/0.75);
        double slope = 9.0*noise(x,z,43) + 4.0*noise(x,z,23) + 1.5*noise(x,z,10);
        double valley = Math.clamp(-46 + 14*terrace + slope, -54, -22);
        return mix(-10, valley, width);
    }

    int roof(int x, int z, double width) {
        double ceiling = 36 + 9*noise(x,z,37) + 3*noise(x,z,9);
        return (int)Math.round(mix(-10, ceiling, width));
    }
}
