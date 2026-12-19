package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.HollowDepths;
import com.hp.caveexpansion.OssuarySea;
import com.mojang.logging.LogUtils;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent;
import org.slf4j.Logger;

import static com.hp.caveexpansion.Caveexpansion.*;

final class ForestFloorSpawner {
    private static final Logger LOGGER = LogUtils.getLogger();
    // 树冠与洞底有高度差，刚补出的动物可能已在原版 32 格保留范围外。
    static final int KEEP_DISTANCE_SQUARED = 64 * 64;
    private static final int TUFTAIL_LIMIT = 8;
    private static final int CRAB_LIMIT = 6;
    private static final int MOTH_LIMIT = 2;
    private static final int OWL_LIMIT = 4;
    private static final int MONKEY_LIMIT = 7;
    private static final int DEER_LIMIT = 4;
    private static final int TRAVEL_DISTANCE = 8;
    private static final int FORWARD_TRIES = 5;
    private static final Map<ServerPlayer, Survey> SURVEYS = new WeakHashMap<>();

    private record Survey(double x, double z, long tick) {}

    static void onLevelTick(TickEvent.LevelTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.level instanceof ServerLevel level)) return;
        if (!HollowDepths.supportsForest(level)) return;
        if (!level.getGameRules().getBoolean(GameRules.RULE_DOMOBSPAWNING)) return;
        if (!level.getServer().isSpawningAnimals()) return;
        tick(level);
    }

    // 地表动物经常已经占满原版名额。树冠与洞底共用已加载的列，分别补充。
    private static int tick(ServerLevel level) {
        long now = level.getGameTime();
        if (now % 5 != 0) return 0;
        int total = 0;
        for (ServerPlayer player : level.players()) {
            // 玩家错峰，每秒检查一次位移。静止时保留五秒一轮的补充间隔。
            if (player.getId() % 4 != now / 5 % 4) continue;
            if (player.isSpectator() || !player.isAlive() || player.getY() > 36) {
                SURVEYS.remove(player);
                continue;
            }
            var biome = level.getBiome(player.blockPosition());
            if (!biome.is(FOREST)) {
                SURVEYS.remove(player);
                if (biome.is(OSSUARY_SEA) && now / 20 % 4 == player.getId() / 4 % 4) {
                    total += populateShore(level, player);
                    total += Pelagic.migrate(level, player);
                }
                continue;
            }
            Survey last = SURVEYS.get(player);
            double dx = last == null ? 0 : player.getX() - last.x();
            double dz = last == null ? 0 : player.getZ() - last.z();
            double distanceSq = dx * dx + dz * dz;
            boolean moving = distanceSq >= TRAVEL_DISTANCE * TRAVEL_DISTANCE;
            if (last != null && !moving && now - last.tick() < 100) continue;
            SURVEYS.put(player, new Survey(player.getX(), player.getZ(), now));
            // 进入森林和远距离传送时按视线朝向，正常探索时按实际行进方向。
            float heading = moving && distanceSq <= 64 * 64 ? (float) Mth.atan2(dz, dx)
                    : (player.getYRot() + 90.0F) * Mth.DEG_TO_RAD;
            total += populate(level, player, last == null || moving, heading);
        }
        return total;
    }

    private static int populateShore(ServerLevel level, ServerPlayer player) {
        int slots = 16;
        Map<EntityType<?>, Integer> counts = new HashMap<>();
        for (Mob mob : level.getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(64))) {
            if (!TideLife.shoreAnimal(mob.getType())) continue;
            counts.merge(mob.getType(), 1, Integer::sum);
            --slots;
        }
        if (slots <= 0) return 0;
        int limit = slots;
        int[] born = {0};
        var cursor = new BlockPos.MutableBlockPos();
        var random = level.getRandom();
        for (int attempt = 0; attempt < 5 && born[0] == 0; attempt++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int x = Mth.floor(player.getX() + Mth.cos(angle) * 33);
            int z = Mth.floor(player.getZ() + Mth.sin(angle) * 33);
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null || !level.isAreaLoaded(cursor.set(x, -24, z), 16)) continue;
            for (int y = -8; y >= -54; y--) {
                if (!OssuarySea.isSeabed(chunk.getBlockState(cursor.set(x, y, z)))) continue;
                var feet = cursor.above();
                if (!level.getBiome(feet).is(OSSUARY_SEA)) break;
                NaturalSpawner.spawnCategoryForPosition(MobCategory.CREATURE, level, chunk, feet,
                        (type, pos, source) -> TideLife.shoreAnimal(type) && born[0] < limit
                                && counts.getOrDefault(type, 0) < 5 && level.isNaturalSpawningAllowed(pos),
                        (mob, source) -> {
                            counts.merge(mob.getType(), 1, Integer::sum);
                            born[0]++;
                        });
                break;
            }
        }
        return born[0];
    }

    private static int populate(ServerLevel level, ServerPlayer player, boolean exploring, float heading) {
        var nearby = player.getBoundingBox().inflate(72);
        // 六类动物共用一次范围查询，不为更频繁的探索检查重复遍历实体区段。
        int[] slots = {TUFTAIL_LIMIT, CRAB_LIMIT, MONKEY_LIMIT, DEER_LIMIT, OWL_LIMIT, MOTH_LIMIT};
        for (Mob mob : level.getEntitiesOfClass(Mob.class, nearby)) {
            if (mob instanceof Tuftail && !RanchGoal.livestock(mob)) slots[0]--;
            else if (mob instanceof ParasolCrab && !RanchGoal.livestock(mob)) slots[1]--;
            else if (mob instanceof BoughMonkey && !RanchGoal.livestock(mob)) slots[2]--;
            else if (mob instanceof MossAntlerDeer && !RanchGoal.livestock(mob)) slots[3]--;
            else if (mob instanceof GloamOwl owl && !owl.isTame()) slots[4]--;
            else if (mob instanceof GiantStarMoth moth && !moth.isTame()) slots[5]--;
        }
        boolean needFloor = slots[0] > 0 || slots[1] > 0 || slots[3] > 0;
        if (!needFloor && slots[2] <= 0 && slots[4] <= 0 && slots[5] <= 0) return 0;
        var random = level.getRandom();
        var cursor = new BlockPos.MutableBlockPos();
        int[] born = new int[6];
        boolean needCanopy = slots[2] > 0 || slots[4] > 0 || slots[5] > 0;
        int attempts = 0, floorSites = 0, canopySites = 0;
        while (attempts < (exploring ? 8 : 6) && (needCanopy || needFloor)) {
            boolean ahead = exploring && attempts < FORWARD_TRIES;
            attempts++;
            float angle = ahead ? heading + (random.nextFloat() - 0.5F) * 70.0F * Mth.DEG_TO_RAD
                    : random.nextFloat() * Mth.TWO_PI;
            int radius = ahead ? 32 + random.nextInt(12) : 29 + random.nextInt(19);
            int x = Mth.floor(player.getX() + Mth.cos(angle) * radius);
            int z = Mth.floor(player.getZ() + Mth.sin(angle) * radius);
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null || !level.isAreaLoaded(cursor.set(x, -24, z), 16)) continue;
            if (needCanopy) {
                var perch = findSite(level, chunk, cursor, true);
                if (perch != null) {
                    canopySites++;
                    NaturalSpawner.spawnCategoryForPosition(MobCategory.CREATURE, level, chunk, perch,
                            (type, pos, source) -> (type == ForestMobs.BOUGH_MONKEY.get() && born[2] < slots[2]
                                    || type == ForestMobs.GLOAM_OWL.get() && born[4] < slots[4]
                                    || type == ForestMobs.GIANT_STAR_MOTH.get() && born[5] < slots[5])
                                    && level.isNaturalSpawningAllowed(pos),
                            (mob, source) -> born[mob instanceof GiantStarMoth ? 5 : mob instanceof GloamOwl ? 4 : 2]++);
                    needCanopy = born[2] + born[4] + born[5] == 0;
                }
            }
            if (needFloor) {
                var feet = findSite(level, chunk, cursor, false);
                if (feet == null) continue;
                floorSites++;
                NaturalSpawner.spawnCategoryForPosition(MobCategory.CREATURE, level, chunk, feet,
                        (type, pos, source) -> (type == ForestMobs.TUFTAIL.get() && born[0] < slots[0]
                                || type == ForestMobs.PARASOL_CRAB.get() && born[1] < slots[1]
                                || type == ForestMobs.MOSS_ANTLER_DEER.get() && born[3] < slots[3])
                                && level.isNaturalSpawningAllowed(pos),
                        (mob, source) -> born[mob instanceof Tuftail ? 0 : mob instanceof ParasolCrab ? 1 : 3]++);
                needFloor = born[0] + born[1] + born[3] == 0;
            }
        }
        int total = born[0] + born[1] + born[2] + born[3] + born[4] + born[5];
        if (LOGGER.isDebugEnabled() && (total > 0 || exploring)) {
            LOGGER.debug("Forest animal replenishment near {}: exploring={}, columns={}, floorSites={}, canopySites={}, "
                            + "tuftails={}, crabs={}, monkeys={}, deer={}, owls={}, giantMoths={}",
                    player.blockPosition(), exploring, attempts, floorSites, canopySites,
                    born[0], born[1], born[2], born[3], born[4], born[5]);
        }
        return total;
    }

    private static BlockPos findSite(ServerLevel level, LevelChunk chunk, BlockPos.MutableBlockPos cursor, boolean canopy) {
        boolean under = canopy && level.getRandom().nextBoolean();
        int x = cursor.getX(), z = cursor.getZ();
        for (int i = 0; i < (canopy ? 48 : 43); i++) {
            int y = canopy ? (under ? i - 23 : 24 - i) : -6 - i;
            var support = chunk.getBlockState(cursor.set(x, y, z));
            if (canopy) {
                if (!BoughMonkey.branch(support)) continue;
            } else if (!support.is(HUMUS.get()) && !support.is(Blocks.MOSS_BLOCK)
                    && !support.is(DECAYED.get()) && !support.is(STIPE.get())) continue;
            BlockPos feet = under ? cursor.below() : cursor.above();
            if (canopy && (!chunk.getBlockState(feet).isAir()
                    || !chunk.getBlockState(under ? feet.below() : feet.above()).isAir())) continue;
            if (level.isNaturalSpawningAllowed(feet) && level.getBiome(feet).is(FOREST)) return feet;
        }
        return null;
    }
}
