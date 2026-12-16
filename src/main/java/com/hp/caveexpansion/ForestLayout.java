package com.hp.caveexpansion;

import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure.GenerationContext;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

/** 只按种子和候选位置预留水平占地，不读邻区块，也不依赖区块生成顺序。 */
final class ForestLayout {
    private static final int HAMLET_RADIUS = 40;
    private static final int BRANCH_RADIUS = 57;
    private static final int BASE_RADIUS = 24;
    private static final int BASE_GAP = 3;

    private ForestLayout() {}

    // 选址和避让共用同一组坡度、水位条件。只算洞底噪声，不生成附近的结构或地形。
    enum Foundation {
        VILLAGE(7), NEST(8), MINE(6), RUIN(4);

        private final int step;

        Foundation(int step) {
            this.step = step;
        }

        int height(ForestTerrain terrain, BlockPos center) {
            double sum = 0, low = Double.MAX_VALUE, high = -Double.MAX_VALUE;
            for (int dx = -3 * step; dx <= 3 * step; dx += step) {
                for (int dz = -3 * step; dz <= 3 * step; dz += step) {
                    double floor = terrain.floorHeight(center.getX() + dx, center.getZ() + dz, 1);
                    if (floor < ForestTerrain.WATER_LINE) return Integer.MIN_VALUE;
                    sum += floor;
                    low = Math.min(low, floor);
                    high = Math.max(high, floor);
                }
            }
            int base = (int)Math.round(sum / 49);
            boolean fits = this == VILLAGE ? high - low <= 12 && base >= ForestTerrain.WATER_LINE + 3
                    : Math.max(high - base, base - low) <= 7 && base >= ForestTerrain.WATER_LINE + 4;
            return fits ? base : Integer.MIN_VALUE;
        }

        boolean fits(GenerationContext context, ChunkPos pos) {
            var center = pos.getMiddleBlockPosition(-12);
            if (height(new ForestTerrain(context.seed()), center) == Integer.MIN_VALUE) return false;
            // 大型地基要求六乘六个采样点全部在森林内，四角有一点出界即可排除。
            for (int dx = -40; dx <= 40; dx += 80) {
                for (int dz = -40; dz <= 40; dz += 80) {
                    if (!CanopyHamlet.forest(context, center.getX() + dx, center.getZ() + dz)) return false;
                }
            }
            return true;
        }
    }

    // 大型地基按村庄、虫巢、矿井的顺序让位。
    static boolean clearOfStation(GenerationContext context, ChunkPos pos) {
        return !station(context, square(pos, BASE_RADIUS + BASE_GAP));
    }

    static boolean nest(GenerationContext context, ChunkPos pos) {
        return clearOfStation(context, pos) && !any(context, "mosslight_village", square(pos, BASE_RADIUS * 2 + BASE_GAP),
                p -> clearOfStation(context, p));
    }

    static boolean mine(GenerationContext context, ChunkPos pos) {
        var limit = square(pos, BASE_RADIUS * 2 + BASE_GAP);
        return clearOfStation(context, pos) && !settlement(context, limit);
    }

    private static boolean settlement(GenerationContext context, BoundingBox limit) {
        return any(context, "mosslight_village", limit, p -> clearOfStation(context, p) && Foundation.VILLAGE.fits(context, p))
                || any(context, "giant_insect_nest", limit, p -> nest(context, p) && Foundation.NEST.fits(context, p));
    }

    // 按结构集预留最大半径，不递归试生成相邻建筑。同组由原版按权重选一座。
    enum SiteGroup {
        YARD("rotwood_lumberyard", 12),
        COURT("ancient_tree_courtyard", 14),
        PALACE("starsilver_palace", 22),
        LAKE("lake_sites", 15),
        HOMES("forest_homes", 11),
        RELICS("forest_relics", 13),
        REMAINS("forest_remains", 7);

        final String id;
        final int radius;

        SiteGroup(String id, int radius) {
            this.id = id;
            this.radius = radius;
        }
    }

    private static final SiteGroup[] GROUPS = SiteGroup.values();

    static boolean ruin(GenerationContext context, ChunkPos pos, SiteGroup group, int radius) {
        var area = square(pos, radius + BASE_GAP);
        if (ground(context, area) || nearRuin(context, area, group)) return false;
        // 洞底新增建筑单向避让。不要让一处未通过水位检查的小地物否决整座树冠聚落。
        if (any(context, "canopy_hamlet", area.inflatedBy(50), p -> true)
                || any(context, "starroot_skylight", area.inflatedBy(BRANCH_RADIUS), p -> shaft(context, p)
                && (canConnect(context, p) || area.inflatedBy(11).intersects(p.getMiddleBlockX(), p.getMiddleBlockZ(),
                        p.getMiddleBlockX(), p.getMiddleBlockZ())))) return false;
        // 树心距候选区块中心至多十六格。为梯口及四个方向的井脚和附属牧场保留空间。
        return !any(context, "canopy_sites", area.inflatedBy(38), p -> {
            var tree = new ForestTerrain(context.seed()).tree(Math.floorDiv(p.getMiddleBlockX(), 32),
                    Math.floorDiv(p.getMiddleBlockZ(), 32));
            return !tree.rooted() && area.intersects(tree.x() - 21, tree.z() - 21, tree.x() + 21, tree.z() + 21);
        });
    }

    private static boolean nearRuin(GenerationContext context, BoundingBox area, SiteGroup stop) {
        for (var group : GROUPS) {
            if (group == stop) break;
            if (any(context, group.id, area.inflatedBy(group.radius + 2), p -> {
                if (group != SiteGroup.LAKE) return true;
                return new ForestTerrain(context.seed()).floorHeight(p.getMiddleBlockX(), p.getMiddleBlockZ(), 1)
                        <= ForestTerrain.WATER_LINE + 1;
            })) return true;
        }
        return false;
    }

    static boolean shaft(GenerationContext context, ChunkPos pos) {
        var area = square(pos, 11);
        var limit = area.inflatedBy(BASE_RADIUS);
        return !station(context, area) && !any(context, "mosskin_ring", area.inflatedBy(8), p -> true)
                && !settlement(context, limit)
                && !any(context, "mosslight_mine", limit, p -> Foundation.MINE.fits(context, p) && mine(context, p))
                && !ForestTerrain.nearCandidate(context, pos, ResourceLocation.withDefaultNamespace("villages"), 5);
    }

    // 井筒始终留在中心区块。支桥能延伸到第三个区块，另外检查它经过的整段空间。
    static boolean hamlet(GenerationContext context, BoundingBox area, boolean linked) {
        if (ground(context, area)) return false;
        if (!linked) return !any(context, "starroot_skylight", area.inflatedBy(7), p -> shaft(context, p));
        return !any(context, "canopy_hamlet", area.inflatedBy(HAMLET_RADIUS), p -> true)
                && !any(context, "starroot_skylight", area.inflatedBy(BRANCH_RADIUS),
                        p -> !p.equals(context.chunkPos()) && shaft(context, p));
    }

    static boolean canopy(GenerationContext context, BlockPos middle) {
        // 相对平台中心，集市升降井最远伸出十二格，额外留出树枝和通行空间。
        var area = new BoundingBox(middle).inflatedBy(18);
        if (ground(context, area) || any(context, "canopy_hamlet", area.inflatedBy(HAMLET_RADIUS), p -> true)) return false;
        return !any(context, "starroot_skylight", area.inflatedBy(BRANCH_RADIUS), p -> {
            if (!shaft(context, p)) return false;
            return area.intersects(p.getMiddleBlockX() - 7, p.getMiddleBlockZ() - 7,
                    p.getMiddleBlockX() + 7, p.getMiddleBlockZ() + 7) || canConnect(context, p);
        });
    }

    static boolean canConnect(GenerationContext context, ChunkPos pos) {
        return !any(context, "canopy_hamlet", square(pos, 48), p -> true);
    }

    private static boolean ground(GenerationContext context, BoundingBox area) {
        if (station(context, area) || any(context, "mosskin_ring", area.inflatedBy(8), p -> true)) return true;
        // 林冠会反复尝试多个朝向，按地基最大范围留空，避免为每个朝向重复采样坡度。
        var limit = area.inflatedBy(BASE_RADIUS);
        return any(context, "mosslight_village", limit, p -> clearOfStation(context, p))
                || any(context, "giant_insect_nest", limit, p -> nest(context, p))
                || any(context, "mosslight_mine", limit, p -> clearOfStation(context, p));
    }

    private static boolean station(GenerationContext context, BoundingBox area) {
        // 塔楼入口向外延伸十格，工坊在距塔心三十二格处，吊桥只沿四个正方向延伸。
        var arms = area.inflatedBy(39);
        return any(context, "lantern_waystation", arms, p -> {
            int x = p.getMiddleBlockX(), z = p.getMiddleBlockZ();
            return area.intersects(x - 39, z - 7, x + 39, z + 7)
                    || area.intersects(x - 7, z - 39, x + 7, z + 39);
        });
    }

    private static BoundingBox square(ChunkPos pos, int radius) {
        return new BoundingBox(pos.getMiddleBlockPosition(0)).inflatedBy(radius);
    }

    private static boolean any(GenerationContext context, String id, BoundingBox area, Predicate<ChunkPos> reserved) {
        var key = ResourceLocation.fromNamespaceAndPath(MOD_ID, id);
        var set = context.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(key);
        if (set == null || !(set.placement() instanceof RandomSpreadStructurePlacement placement)) return false;
        int step = placement.spacing();
        for (int i = Math.floorDiv(area.minX(), step * 16); i <= Math.floorDiv(area.maxX(), step * 16); i++) {
            for (int j = Math.floorDiv(area.minZ(), step * 16); j <= Math.floorDiv(area.maxZ(), step * 16); j++) {
                var p = placement.getPotentialStructureChunk(context.seed(), i * step, j * step);
                int x = p.getMiddleBlockX(), z = p.getMiddleBlockZ();
                if (area.intersects(x, z, x, z) && reserved.test(p)) return true;
            }
        }
        return false;
    }
}
