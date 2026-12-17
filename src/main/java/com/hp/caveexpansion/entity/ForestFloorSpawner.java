package com.hp.caveexpansion.entity;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.LevelChunk;
import net.neoforged.neoforge.event.level.ModifyCustomSpawnersEvent;
import org.slf4j.Logger;

import static com.hp.caveexpansion.Caveexpansion.*;

final class ForestFloorSpawner implements CustomSpawner {
    private static final Logger LOGGER = LogUtils.getLogger();
    // 树冠与洞底有高度差，刚补出的动物可能已在原版 32 格保留范围外。
    static final int KEEP_DISTANCE_SQUARED = 64 * 64;
    private static final int TUFTAIL_LIMIT = 8;
    private static final int CRAB_LIMIT = 6;
    private static final int OWL_LIMIT = 4;
    private static final int MONKEY_LIMIT = 7;
    private static final int DEER_LIMIT = 4;

    static void attach(ModifyCustomSpawnersEvent event) {
        if (event.getLevel().dimension() == Level.OVERWORLD) event.addCustomSpawner(new ForestFloorSpawner());
    }

    // 地表动物经常已经占满原版名额。树冠与洞底共用已加载的列，分别补充。
    // 游戏规则由区块管理器在调用自定义生成器前检查，组内选点、权重、碰撞和事件仍走原版流程。
    @Override
    public void tick(ServerLevel level, boolean spawnEnemies) {
        long now = level.getGameTime();
        if (now % 10 != 0) return;
        for (ServerPlayer player : level.players()) {
            if (player.getId() % 10 != now / 10 % 10 || player.isSpectator() || !player.isAlive()
                    || player.getY() > 36 || !level.getBiome(player.blockPosition()).is(FOREST)) continue;
            populate(level, player);
        }
    }

    private int populate(ServerLevel level, ServerPlayer player) {
        var nearby = player.getBoundingBox().inflate(72);
        int tuftails = TUFTAIL_LIMIT - level.getEntitiesOfClass(Tuftail.class, nearby, mob -> !RanchGoal.livestock(mob)).size();
        int crabs = CRAB_LIMIT - level.getEntitiesOfClass(ParasolCrab.class, nearby, mob -> !RanchGoal.livestock(mob)).size();
        int owls = OWL_LIMIT - level.getEntitiesOfClass(GloamOwl.class, nearby, owl -> !owl.isTame()).size();
        int monkeys = MONKEY_LIMIT - level.getEntitiesOfClass(BoughMonkey.class, nearby, mob -> !RanchGoal.livestock(mob)).size();
        int deer = DEER_LIMIT - level.getEntitiesOfClass(MossAntlerDeer.class, nearby, mob -> !RanchGoal.livestock(mob)).size();
        boolean needFloor = tuftails > 0 || crabs > 0 || deer > 0;
        if (!needFloor && monkeys <= 0 && owls <= 0) return 0;
        var random = level.getRandom();
        var cursor = new BlockPos.MutableBlockPos();
        int[] born = new int[5];
        boolean needCanopy = monkeys > 0 || owls > 0;
        for (int attempt = 0; attempt < 6 && (needCanopy || needFloor); attempt++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int radius = 29 + random.nextInt(19);
            int x = Mth.floor(player.getX() + Mth.cos(angle) * radius);
            int z = Mth.floor(player.getZ() + Mth.sin(angle) * radius);
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null || !level.isAreaLoaded(cursor.set(x, -24, z), 16)) continue;
            if (needCanopy) {
                var perch = findSite(level, chunk, cursor, true);
                if (perch != null) {
                    NaturalSpawner.spawnCategoryForPosition(MobCategory.CREATURE, level, chunk, perch,
                            (type, pos, source) -> (type == ForestMobs.BOUGH_MONKEY.get() && born[2] < monkeys
                                    || type == ForestMobs.GLOAM_OWL.get() && born[4] < owls)
                                    && canSpawnAt(level, pos),
                            (mob, source) -> born[mob instanceof GloamOwl ? 4 : 2]++);
                    needCanopy = born[2] + born[4] == 0;
                }
            }
            if (needFloor) {
                var feet = findSite(level, chunk, cursor, false);
                if (feet == null) continue;
                NaturalSpawner.spawnCategoryForPosition(MobCategory.CREATURE, level, chunk, feet,
                        (type, pos, source) -> (type == ForestMobs.TUFTAIL.get() && born[0] < tuftails
                                || type == ForestMobs.PARASOL_CRAB.get() && born[1] < crabs
                                || type == ForestMobs.MOSS_ANTLER_DEER.get() && born[3] < deer)
                                && canSpawnAt(level, pos),
                        (mob, source) -> born[mob instanceof Tuftail ? 0 : mob instanceof ParasolCrab ? 1 : 3]++);
                needFloor = born[0] + born[1] + born[3] == 0;
            }
        }
        int total = born[0] + born[1] + born[2] + born[3] + born[4];
        if (total > 0) {
            LOGGER.debug("Forest animal replenishment near {}: tuftails={}, crabs={}, monkeys={}, deer={}, owls={}",
                    player.blockPosition(), born[0], born[1], born[2], born[3], born[4]);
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
            if (canSpawnAt(level, feet) && level.getBiome(feet).is(FOREST)) return feet;
        }
        return null;
    }

    private static boolean canSpawnAt(ServerLevel level, BlockPos pos) {
        return level.canSpawnEntitiesInChunk(ChunkPos.containing(pos)) && level.getWorldBorder().isWithinBounds(pos);
    }
}
