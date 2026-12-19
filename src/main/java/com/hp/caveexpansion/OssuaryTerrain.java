package com.hp.caveexpansion;

import com.hp.caveexpansion.Saltworks.Host;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

import static com.hp.caveexpansion.OssuarySea.*;

// 只从世界坐标还原岩层和海蚀柱，同一块礁岩在相邻区块生成时有一致的轮廓。
final class OssuaryTerrain {
    private final ChunkAccess chunk;
    private final ForestTerrain terrain;
    private final BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
    private final BlockState shale = SHALE.get().defaultBlockState();
    private final BlockState chalk = CHALK.get().defaultBlockState();
    private final BlockState salt = SALT.get().defaultBlockState();
    private final BlockState silt = SILT.get().defaultBlockState();
    private final BlockState light = GLASS.get().defaultBlockState();
    private final BlockState fan = FAN.get().defaultBlockState();
    private final BlockState shell = AMMONITE.get().defaultBlockState();
    private final BlockState clam = CLAM.get().defaultBlockState();
    private final BlockState iron = Saltworks.ORE.get().defaultBlockState();
    private final BlockState pearl = Saltworks.NACRE_ROCK.get().defaultBlockState();
    private final BlockState vent = Saltworks.VENT.get().defaultBlockState();
    private final byte[] bed = new byte[256];

    OssuaryTerrain(ChunkAccess chunk, ForestTerrain terrain) {
        this.chunk = chunk;
        this.terrain = terrain;
    }

    // 在覆盖原地层之前确定母岩，菊石页岩也沿用页岩底纹。
    private BlockState ironIn(BlockState rock) {
        return iron.setValue(Saltworks.BrineIronOre.HOST, rock == silt ? Host.SILT : rock == chalk ? Host.CHALK : Host.SHALE);
    }

    private BlockState pearlIn(BlockState rock) {
        return pearl.setValue(Saltworks.Pearlstone.HOST, rock == salt ? Host.SALT : rock == chalk ? Host.CHALK : Host.SHALE);
    }

    void column(int x, int z, int low, int high, boolean reserved) {
        long hash = terrain.hash(x, z);
        double streak = terrain.noise(x, z, 19);
        double detail = terrain.noise(x, z, 5);
        double vein = streak + 0.35 * detail;
        // 用同一团沉积噪声连续贯穿数列，页岩中找盐铁，白垩岩中找珠母。
        double sediment = terrain.noise(x, z, 3);
        boolean ironSeam = sediment > 0.62 && streak < -0.14;
        boolean pearlSeam = sediment < -0.66 && streak > 0.14;
        int center = 2 + (int)Math.round(detail * 2.5);
        int gap = high - low;
        // 深槽露出菊石页岩，跃上岸阶后先是泥滩，再是干涸的盐池和白垩岩。
        BlockState top = low < -41 || gap < 18 ? shale : low > -27 ? chalk
                : vein < -0.22 ? silt : vein < 0.22 ? chalk : salt;
        for (int i = 1; i <= 5; i++) {
            int y = low - i;
            BlockState layer = y < -40 || i > 3 ? shale : (top == silt && i == 1 ? silt : chalk);
            if (layer == shale && vein > 0.28 && ((hash >>> (i * 5)) & 31) == 0) layer = shell;
            if (ironSeam && (i == center || i == center + 1 && (hash & 3) == 0)) layer = ironIn(layer);
            else if (pearlSeam && i == center) layer = pearlIn(layer);
            put(x, y, z, layer);
        }
        // 潮光晶沿干涸的水痕成段析出，遗迹内让灯和木栈桥承担照明。
        double stratum = terrain.noise(x, z, 8);
        boolean lamp = Math.abs(vein - 0.12) < 0.041 && stratum > (reserved ? 0.32 : 0.17);
        if (top == shale && (hash & 63) == 0) top = shell;
        if (ironSeam && (center <= 1 || top == shale)) top = ironIn(top);
        if (pearlSeam && (center <= 1 || top == chalk)) top = pearlIn(top);
        put(x, low, z, lamp ? light : top);

        int drop = (int)Math.max(0, (detail - 0.33) * 8 + 3 * streak);
        drop = Math.min(drop, Math.max(0, gap / 4));
        // 头顶岩脊里嵌蓝光晶层，避开桅杆和灯塔的顶部。
        if (reserved) drop = 0;
        for (int i = 0; i <= drop; i++) {
            boolean bright = i == drop && (detail > 0.77 || drop > 1 && stratum > 0.44);
            put(x, high - i, z, bright ? light : i > 2 ? chalk : shale);
        }
        if (gap < 9 || reserved) return;

        // 同一片海蚀石林保留深色底座、风化夹层和浅色帽岩。
        double field = terrain.noise(x, z, 26);
        double ridge = field * 0.63 + stratum * 0.58 + detail * 0.16;
        int rise = Math.min(gap - drop - 4, (int)Math.max(0, (ridge - 0.48) * 25));
        if (rise > 0) {
            for (int i = 1; i <= rise; i++) {
                BlockState layer = i == rise ? (ridge > 0.97 ? light : salt)
                        : i >= rise - 2 || (low + i + 128) % 7 == 0 ? chalk : shale;
                if (layer == shale && ((hash >>> ((i * 4) & 63)) & 31) == 0) layer = shell;
                put(x, low + i, z, layer);
            }
        }
        int roll = (int)(hash >>> 21 & 255);
        if (rise == 0 && gap > 25 && (hash >>> 29 & 511) == 0) {
            put(x, low, z, vent);
        } else if (rise == 0 && gap > 20 && (hash >>> 12 & 255) == 0) {
            put(x, low + 1, z, clam);
        } else {
            if (roll < 21 && top == salt && stratum < -0.1) {
                put(x, low + rise + 1, z, Saltworks.FLOWER.get().defaultBlockState());
            } else if (roll < 40 && top == silt && stratum < -0.35) {
                put(x, low + rise + 1, z, Saltworks.REED.get().defaultBlockState());
            } else if (roll < 25 && top == shale && detail < 0.1) {
                put(x, low + rise + 1, z, Saltworks.LACE.get().defaultBlockState());
            } else if (roll < (rise > 0 ? 22 : vein < -0.28 && detail > -0.05 ? 27 : 2)) {
                put(x, low + rise + 1, z, fan);
            }
            if (gap - drop - rise > 13) bed[(x & 15) + (z & 15) * 16] = (byte)(low + rise + 64);
        }
    }

    // 露头的中心和朝向按种子变化，整组放不下就保留原海床，不在区块边缘截断。
    void outcrop() {
        int x0 = chunk.getPos().getMinBlockX(), z0 = chunk.getPos().getMinBlockZ();
        long seed = terrain.hash(x0 + 119, z0 - 71);
        int kind = (int)(seed & 7);
        if (kind > 4) return;
        int cx = x0 + 6 + (int)(seed >> 4 & 3), cz = z0 + 6 + (int)(seed >> 6 & 3);
        int dx = (seed & 256) == 0 ? 1 : 0, dz = dx == 0 ? 1 : 0;
        if ((seed & 512) != 0) { dx = -dx; dz = -dz; }
        int height = surface(cx, cz);
        if (height == -64) return;
        int length = kind == 2 ? 3 : 1;
        for (int u = -5; u <= 5; u++) for (int v = -length; v <= length; v++) {
            int y = surface(cx + u * dx - v * dz, cz + u * dz + v * dx);
            if (Math.abs(y - height) > 3) return;
        }
        if (kind == 4) {
            var log = Saltworks.LOG.get().defaultBlockState().setValue(RotatedPillarBlock.AXIS,
                    dx == 0 ? Direction.Axis.Z : Direction.Axis.X);
            int middle = height + 1;
            for (int u = -4; u <= 3; u++) {
                int x = cx + dx * u, z = cz + dz * u;
                if (surface(x, z) < middle) put(x, middle, z, log);
            }
            put(cx, middle, cz, Saltworks.STRIPPED.get().defaultBlockState());
            put(cx, middle + 1, cz, fan);
            return;
        }
        if (kind == 2) {
            for (int k = -1; k <= 1; k++) {
                int shift = 3 * k;
                int rise = k == 0 ? 6 : 4;
                for (int u = -4; u <= 4; u++) {
                    int x = cx + u * dx - shift * dz, z = cz + u * dz + shift * dx;
                    int y = height + rise - (Math.abs(u) * Math.abs(u)) / 5;
                    if (k != 0 && u * k > 1) continue;
                    int from = Math.abs(u) == 4 ? surface(x, z) + 1 : Math.max(surface(x, z) + 1, y - 2);
                    for (int h = from; h <= y; h++) {
                        boolean resonant = k == 0 && u == 0 && h == y - 1;
                        put(x, h, z, resonant ? Saltworks.MARROW.get().defaultBlockState() : BONE.get().defaultBlockState());
                    }
                }
            }
            return;
        }
        String[] motif = kind == 3 ? SPIRAL : CORAL;
        for (int i = 0; i < motif.length; i++) for (int u = -5; u <= 5; u++) {
            char cell = motif[i].charAt(u + 5);
            if (cell == ' ') continue;
            int y = height + motif.length - i;
            int depth = cell == 'r' || cell == 'f' ? 0 : 1;
            for (int side = -depth; side <= depth; side++) {
                int x = cx + dx * u - side * dz, z = cz + dz * u + side * dx;
                int ground = surface(x, z);
                if (i == motif.length - 1) {
                    for (int h = ground + 1; h < y; h++) put(x, h, z, shale);
                }
                if (y <= ground) continue;
                BlockState material = switch (cell) {
                    case 'r', 'R' -> REEF.get().defaultBlockState();
                    case 'f' -> fan;
                    case 's' -> shale;
                    case 'g' -> light;
                    case 'w' -> BONE.get().defaultBlockState();
                    default -> chalk;
                };
                put(x, y, z, material);
            }
        }
    }

    private int surface(int x, int z) {
        return bed[(x & 15) + (z & 15) * 16] - 64;
    }

    private static final String[] SPIRAL = {
            "   wwwww   ",
            "  wwcccww  ",
            " wwcssscww ",
            " wcswwwscw ",
            " wcswgwwcw ",
            " wcscccwcw ",
            " wwsssswcw ",
            "  wwwwwwcw ",
            "   cccccc  ",
            "   ssssss  "
    };
    private static final String[] CORAL = {
            "     f     ",
            "  f  r  f  ",
            "  r  rr r f",
            "f rrr rrr r",
            "rr  r r  rr",
            " rr RRR rr ",
            "  rrRRRrr  ",
            "   RRRRR   ",
            "   ssRss   "
    };

    private void put(int x, int y, int z, BlockState state) {
        chunk.setBlockState(cursor.set(x, y, z), state, false);
    }
}
