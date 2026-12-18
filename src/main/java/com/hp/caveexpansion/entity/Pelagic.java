package com.hp.caveexpansion.entity;

import com.hp.caveexpansion.OssuarySea;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ambient.AmbientCreature;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import static com.hp.caveexpansion.Caveexpansion.OSSUARY_SEA;

abstract class Pelagic extends AmbientCreature {
    private Vec3 drift = Vec3.ZERO;
    private int turn;
    private Player lead;

    Pelagic(EntityType<? extends Pelagic> type, Level level) {
        super(type, level);
    }

    static boolean openSea(EntityType<?> type, LevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return reason != MobSpawnType.NATURAL || level instanceof ServerLevel server && server.isAreaLoaded(pos, 3)
                && server.getBiome(pos).is(OSSUARY_SEA) && level.isEmptyBlock(pos)
                && level.isEmptyBlock(pos.above()) && level.isEmptyBlock(pos.below());
    }

    // 水母常驻，鳐群和鲸灵随潮而来。三者沿用同一轮选点和原版的自然生成检查。
    static int migrate(ServerLevel level, ServerPlayer player) {
        var near = player.getBoundingBox().inflate(64);
        boolean tide = OssuarySea.highTide(level);
        int[] room = {6, tide ? 6 : 0, tide ? 1 : 0};
        for (AmbientCreature mob : level.getEntitiesOfClass(AmbientCreature.class, near)) {
            int index = group(mob.getType());
            if (index >= 0) room[index]--;
        }
        if (room[0] <= 0 && room[1] <= 0 && room[2] <= 0) return 0;
        int[] born = {0};
        var random = level.getRandom();
        for (int attempt = 0; attempt < 5 && born[0] == 0; attempt++) {
            float yaw = (player.getYRot() + 90) * Mth.DEG_TO_RAD + (random.nextFloat() - 0.5F) * (1.2F + attempt);
            int x = Mth.floor(player.getX() + Mth.cos(yaw) * 32);
            int z = Mth.floor(player.getZ() + Mth.sin(yaw) * 32);
            var chunk = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
            var pos = new BlockPos(x, Mth.floor(player.getY()) + 1 + random.nextInt(12), z);
            if (chunk == null || !level.isAreaLoaded(pos, 16) || !level.getBiome(pos).is(OSSUARY_SEA)) continue;
            NaturalSpawner.spawnCategoryForPosition(MobCategory.AMBIENT, level, chunk, pos,
                    (type, spot, source) -> group(type) >= 0 && room[group(type)] > 0 && level.isNaturalSpawningAllowed(spot),
                    (mob, source) -> {
                        int index = group(mob.getType());
                        if (index >= 0) room[index]--;
                        born[0]++;
                    });
        }
        return born[0];
    }

    private static int group(EntityType<?> type) {
        if (type == TideLife.JELLY.get()) return 0;
        if (type == ForestMobs.SKY_RAY.get()) return 1;
        return type == TideLife.WHALE.get() ? 2 : -1;
    }

    @Override public boolean isNoGravity() { return true; }
    @Override protected void checkFallDamage(double distance, boolean onGround, BlockState state, BlockPos pos) {}
    @Override public boolean removeWhenFarAway(double distance) {
        return distance > ForestFloorSpawner.KEEP_DISTANCE_SQUARED;
    }

    abstract Item lure();
    abstract double cruise();
    abstract float pulse();
    boolean resting() { return false; }

    @Override public void travel(Vec3 input) {
        if (!isControlledByLocalInstance() || isNoAi()) return;
        Vec3 heading = resting() ? Vec3.ZERO : course();
        setDeltaMovement(getDeltaMovement().lerp(heading, 0.095));
        if (heading.horizontalDistanceSqr() > 0.0001) {
            float yaw = (float)Math.toDegrees(Mth.atan2(heading.z, heading.x)) - 90;
            setYRot(Mth.approachDegrees(getYRot(), yaw, 3));
            setYHeadRot(getYRot());
            setYBodyRot(getYRot());
        }
        move(MoverType.SELF, getDeltaMovement());
    }

    private Vec3 course() {
        if ((tickCount + getId()) % 20 == 0) {
            lead = level().getNearestPlayer(getX(), getY(), getZ(), 32,
                    e -> e instanceof Player p && !p.isSpectator() && p.isHolding(lure()) && hasLineOfSight(p));
        }
        if (lead != null && lead.level() == level() && lead.isAlive() && lead.isHolding(lure()) && distanceToSqr(lead) < 1156) {
            var delta = lead.position().add(0, 0.65, 0).subtract(position());
            if (delta.lengthSqr() < 6) return Vec3.ZERO;
            return delta.normalize().scale(cruise() * 1.75 + 0.05);
        }
        if (--turn <= 0 || (horizontalCollision || verticalCollision) && turn > 16) {
            turn = 60 + random.nextInt(80);
            drift = Vec3.ZERO;
            float direction = getYRot() * Mth.DEG_TO_RAD + Mth.HALF_PI + random.nextFloat() * 1.7F - 0.85F;
            for (int i = 0; i < 5; i++, direction += 1.31F) {
                Vec3 path = new Vec3(Mth.cos(direction), random.nextDouble() * 0.6 - 0.3, Mth.sin(direction));
                BlockPos ahead = BlockPos.containing(position().add(path.scale(5)));
                if (!level().isAreaLoaded(ahead, 4) || !level().isEmptyBlock(ahead)) continue;
                if (getSpawnType() == MobSpawnType.NATURAL && !hasCustomName() && !level().getBiome(ahead).is(OSSUARY_SEA)) continue;
                if (!level().noCollision(this, getBoundingBox().move(path.scale(3)))) continue;
                drift = path.scale(cruise());
                break;
            }
            if (drift == Vec3.ZERO) turn = 14;
        }
        return drift.add(0, pulse(), 0);
    }
}
