package com.hp.caveexpansion.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.level.ModifyCustomSpawnersEvent;

import static com.hp.caveexpansion.Caveexpansion.*;

final class ForestFloorSpawner implements CustomSpawner {
    private static final int TUFTAIL_LIMIT = 5;
    private static final int CRAB_LIMIT = 4;
    private static final int MONKEY_LIMIT = 4;
    private static final int DEER_LIMIT = 6;

    static void attach(ModifyCustomSpawnersEvent event) {
        if (event.getLevel().dimension() == Level.OVERWORLD) event.addCustomSpawner(new ForestFloorSpawner());
    }

    // 地表动物经常已经占满原版名额。树冠与洞底共用每位玩家的五次选点机会。
    // 游戏规则由区块管理器在调用自定义生成器前检查，组内选点、权重、碰撞和事件仍走原版流程。
    @Override
    public int tick(ServerLevel level, boolean hostile, boolean friendly) {
        if (!friendly) return 0;
        long now = level.getGameTime();
        if (now % 10 != 0) return 0;
        int total = 0;
        for (ServerPlayer player : level.players()) {
            if (player.getId() % 10 != now / 10 % 10 || player.isSpectator() || !player.isAlive()
                    || player.getY() > 36 || !level.getBiome(player.blockPosition()).is(FOREST)) continue;
            total += populate(level, player);
        }
        return total;
    }

    private int populate(ServerLevel level, ServerPlayer player) {
        var nearby = player.getBoundingBox().inflate(72);
        int tuftails = TUFTAIL_LIMIT - level.getEntitiesOfClass(Tuftail.class, nearby, mob -> !RanchGoal.livestock(mob)).size();
        int crabs = CRAB_LIMIT - level.getEntitiesOfClass(ParasolCrab.class, nearby, mob -> !RanchGoal.livestock(mob)).size();
        int monkeys = MONKEY_LIMIT - level.getEntitiesOfClass(BoughMonkey.class, nearby, mob -> !RanchGoal.livestock(mob)).size();
        int deer = DEER_LIMIT - level.getEntitiesOfClass(MossAntlerDeer.class, nearby, mob -> !RanchGoal.livestock(mob)).size();
        boolean needFloor = tuftails > 0 || crabs > 0 || deer > 0;
        if (!needFloor && monkeys <= 0) return 0;
        var random = level.getRandom();
        var cursor = new BlockPos.MutableBlockPos();
        int[] born = new int[4];
        for (int attempt = 0; attempt < 5; attempt++) {
            float angle = random.nextFloat() * Mth.TWO_PI;
            int radius = 29 + random.nextInt(19);
            int x = Mth.floor(player.getX() + Mth.cos(angle) * radius);
            int z = Mth.floor(player.getZ() + Mth.sin(angle) * radius);
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            if (chunk == null || !level.isAreaLoaded(cursor.set(x, -24, z), 16)) continue;
            boolean canopy = monkeys > 0 && (!needFloor || random.nextInt(3) == 0);
            boolean under = canopy && random.nextBoolean();
            for (int i = 0; i < (canopy ? 48 : 43); i++) {
                int y = canopy ? (under ? i - 23 : 24 - i) : -6 - i;
                var floor = chunk.getBlockState(cursor.set(x, y, z));
                if (canopy) {
                    if (!BoughMonkey.branch(floor)) continue;
                } else if (!floor.is(HUMUS.get()) && !floor.is(Blocks.MOSS_BLOCK)
                        && !floor.is(DECAYED.get()) && !floor.is(STIPE.get())) continue;
                BlockPos feet = under ? cursor.below() : cursor.above();
                if (canopy && !chunk.getBlockState(feet).isAir()) continue;
                if (!level.isNaturalSpawningAllowed(feet) || !level.getBiome(feet).is(FOREST)) continue;
                NaturalSpawner.spawnCategoryForPosition(MobCategory.CREATURE, level, chunk, feet,
                        (type, pos, source) -> (canopy
                                ? type == ForestMobs.BOUGH_MONKEY.get() && born[2] < monkeys
                                : type == ForestMobs.TUFTAIL.get() && born[0] < tuftails
                                || type == ForestMobs.PARASOL_CRAB.get() && born[1] < crabs
                                || type == ForestMobs.MOSS_ANTLER_DEER.get() && born[3] < deer)
                                && level.isNaturalSpawningAllowed(pos),
                        (mob, source) -> born[canopy ? 2 : mob instanceof Tuftail ? 0 : mob instanceof ParasolCrab ? 1 : 3]++);
                int total = born[0] + born[1] + born[2] + born[3];
                if (total > 0) return total;
                break;
            }
        }
        return 0;
    }
}
