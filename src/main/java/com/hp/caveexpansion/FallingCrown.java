package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.GloamOwl;
import com.mojang.logging.LogUtils;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;

import static com.hp.caveexpansion.Caveexpansion.*;

/** 一棵树只同步一个实体。断口为原点，树干、七根分枝、树叶和果串共用下落距离。 */
public final class FallingCrown extends Entity implements IEntityWithComplexSpawn {
    private static final int LIMIT = 8192;
    private static final int LOG_ID = 0, DEAD_ID = 1, LEAF_ID = 2, FRUIT_ID = 3, RARE_ID = 4;
    private int[] blocks = new int[0];
    private int landingY;
    private double speed;

    public FallingCrown(EntityType<? extends FallingCrown> type, Level level) {
        super(type, level);
        noPhysics = true;
        setNoGravity(true);
        setInvulnerable(true);
    }

    static void breakTree(ServerLevel level, BlockPos root, Runnable postpone) {
        var terrain = new ForestTerrain(level.getSeed());
        var tree = terrain.tree(root.getX() >> 5, root.getZ() >> 5);
        if (tree.rooted() || tree.x() != root.getX() || tree.z() != root.getZ()) return;
        int y = (root.getY() + tree.base()) >> 1;
        BlockPos cut = root.atY(y);
        if (y < tree.base() + 11 || protectedSite(level, cut, tree.base())) return;
        // 先确认原树仍和树根相连，不能挖掉树干后再让悬空树叶触发坠落。
        for (int h = tree.base(); h < root.getY(); h++) {
            if (wood(level.getBlockState(root.atY(h))) < 0) return;
        }
        Map<BlockPos, Integer> parts = new HashMap<>();
        int radius = tree.radius();
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            if (dx * dx + dz * dz > radius * radius) continue;
            for (int h = tree.base(); h <= y; h++) parts.put(cut.offset(dx, h - y, dz), LOG_ID);
        }
        tree.crown((cx, cy, cz, r, height, leaves) -> {
            for (int x = cx - r; x <= cx + r; x++) for (int z = cz - r; z <= cz + r; z++) {
                int dy = terrain.thickness(x - cx, z - cz, x, z, r, height, leaves);
                for (int h = cy - dy; h <= Math.min(y, cy + dy); h++) {
                    BlockPos p = new BlockPos(x, h, z);
                    if (leaves) parts.putIfAbsent(p, LEAF_ID);
                    else parts.put(p, LOG_ID);
                }
            }
        });
        // 只带走原树形内实际存在的同类方块，不套用模板补回玩家已经砍掉的部分。
        Map<BlockPos, Integer> moving = new HashMap<>();
        Map<Integer, BlockPos> bottom = new HashMap<>();
        for (var entry : parts.entrySet()) {
            BlockPos p = entry.getKey();
            BlockState state = level.getBlockState(p);
            if (state.hasBlockEntity() || !level.getWorldBorder().isWithinBounds(p)) return;
            int kind = entry.getValue() == LEAF_ID ? (state.is(LEAVES.get()) ? LEAF_ID : -1) : wood(state);
            if (kind < 0) {
                if (!state.isAir() && !StarfruitBlock.isFruit(state)) return;
                continue;
            }
            moving.put(p, kind);
            if (kind == LEAF_ID) {
                for (int i = 1; i <= 10; i++) {
                    BlockPos fruit = p.below(i);
                    var hanging = level.getBlockState(fruit);
                    if (!StarfruitBlock.isFruit(hanging)) break;
                    moving.put(fruit, hanging.is(FRUIT.get()) ? FRUIT_ID : RARE_ID);
                }
            }
            int column = (p.getX() - tree.x() + 15) | ((p.getZ() - tree.z() + 15) << 5);
            bottom.merge(column, p, (a, b) -> a.getY() < b.getY() ? a : b);
        }
        int drop = 80;
        for (BlockPos p : bottom.values()) {
            // 果串柔软，不能让整棵树悬在果尖上。
            int distance = 0;
            while (distance < drop && p.getY() - distance > level.getMinY()) {
                BlockPos below = p.below(distance + 1);
                if (!level.isEmptyBlock(below) && !moving.containsKey(below)) break;
                distance++;
            }
            drop = Math.min(drop, distance);
            if (drop < 4) return;
        }
        if (moving.isEmpty() || moving.size() > LIMIT || drop == 80) return;
        if (postpone != null) {
            boolean warned = false;
            var canopy = new AABB(cut).inflate(17, y - tree.base() + 12, 17);
            for (var owl : level.getEntitiesOfClass(GloamOwl.class, canopy)) {
                if (owl.isAlive() && moving.containsKey(owl.blockPosition().below())) {
                    owl.warnOfCollapse(cut);
                    warned = true;
                }
            }
            if (warned) {
                postpone.run();
                return;
            }
        }
        var crown = new FallingCrown(ForestMobs.FALLING_CROWN.get(), level);
        crown.setPos(Vec3.atBottomCenterOf(cut));
        crown.landingY = y - drop;
        crown.blocks = new int[moving.size()];
        int index = 0;
        for (var entry : moving.entrySet()) {
            var p = entry.getKey();
            // 低三位是树体方块种类，横向各五位。深度放在高位，排序后可以自上而下恢复果串。
            crown.blocks[index++] = entry.getValue() | ((p.getX() - tree.x() + 15) << 3)
                    | ((p.getZ() - tree.z() + 15) << 8) | ((y - p.getY()) << 13);
        }
        if (!level.addFreshEntity(crown)) return;
        // 果串与支撑同时迁移，禁止相邻更新提前把果实变成掉落物。
        for (BlockPos p : moving.keySet()) {
            level.setBlock(p, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        decayUpperTree(level, terrain, tree, y);
        crown.playSound(SoundEvents.WOOD_BREAK, 5, 0.55F);
        crown.debris(level, cut);
        LogUtils.getLogger().debug("Inverted tree snapped at {}, blocks={}, fall={}", cut, moving.size(), drop);
    }

    private static int wood(BlockState state) {
        if (state == LOG.get().defaultBlockState()) return LOG_ID;
        if (state == DECAYED.get().defaultBlockState()) return DEAD_ID;
        return -1;
    }

    // 断落下去的下半截树冠保持原样，留在断口上方的树干与洞顶盘根原木全部被生命矿石吸干转化为腐朽原木。
    private static void decayUpperTree(ServerLevel level, ForestTerrain terrain, ForestTerrain.Tree tree, int cutY) {
        int radius = tree.radius();
        double phase = tree.phase();
        Set<BlockPos> candidates = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        for (int dx = -16; dx <= 16; dx++) {
            for (int dz = -16; dz <= 16; dz++) {
                double r = Math.sqrt(dx * dx + dz * dz);
                if (r > 16) continue;
                double spur = Math.pow(Math.max(0, Math.cos(5 * Math.atan2(dz, dx) + phase)), 3);
                boolean trunk = r <= radius;
                if (!trunk && (int) ((radius + 1 + spur * 8 - r) * 0.8) <= 0) continue;
                int bx = tree.x() + dx, bz = tree.z() + dz;
                if (level.getChunkSource().getChunkNow(bx >> 4, bz >> 4) == null) continue;
                for (int h = cutY + 1; h <= ForestTerrain.MAX_ROOF; h++) {
                    BlockPos p = new BlockPos(bx, h, bz);
                    BlockState state = level.getBlockState(p);
                    if (state.is(LOG.get()) || state.is(DECAYED.get())) {
                        candidates.add(p);
                        if (trunk) queue.add(p);
                    }
                }
            }
        }
        tree.crown((cx, cy, cz, r, height, leaves) -> {
            if (leaves || cy + height <= cutY) return;
            for (int x = cx - r; x <= cx + r; x++) {
                for (int z = cz - r; z <= cz + r; z++) {
                    if (level.getChunkSource().getChunkNow(x >> 4, z >> 4) == null) continue;
                    int dy = terrain.thickness(x - cx, z - cz, x, z, r, height, false);
                    for (int h = Math.max(cutY + 1, cy - dy); h <= Math.min(ForestTerrain.MAX_ROOF, cy + dy); h++) {
                        BlockPos p = new BlockPos(x, h, z);
                        BlockState state = level.getBlockState(p);
                        if (state.is(LOG.get()) || state.is(DECAYED.get())) candidates.add(p);
                    }
                }
            }
        });
        Set<BlockPos> visited = new HashSet<>(queue);
        while (!queue.isEmpty()) {
            BlockPos cur = queue.poll();
            BlockState state = level.getBlockState(cur);
            if (state.is(LOG.get())) {
                BlockState dead = DECAYED.get().defaultBlockState();
                if (state.hasProperty(RotatedPillarBlock.AXIS)) {
                    dead = dead.setValue(RotatedPillarBlock.AXIS, state.getValue(RotatedPillarBlock.AXIS));
                }
                level.setBlock(cur, dead, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    for (int dy = -2; dy <= 2; dy++) {
                        if (dx == 0 && dy == 0 && dz == 0) continue;
                        BlockPos next = cur.offset(dx, dy, dz);
                        if (candidates.contains(next) && visited.add(next)) queue.add(next);
                    }
                }
            }
        }
    }

    private static boolean protectedSite(ServerLevel level, BlockPos cut, int base) {
        var box = new BoundingBox(cut.getX() - 15, base - 16, cut.getZ() - 15,
                cut.getX() + 15, cut.getY(), cut.getZ() + 15);
        var chunks = level.getChunkSource();
        for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
            for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
                var chunk = chunks.getChunkNow(x, z);
                if (chunk == null) return true;
                for (var ref : chunk.getAllReferences().entrySet()) {
                    for (long key : ref.getValue()) {
                        var owner = chunks.getChunkNow(ChunkPos.getX(key), ChunkPos.getZ(key));
                        if (owner == null) return true;
                        var start = owner.getStartForStructure(ref.getKey());
                        if (start == null || !start.isValid()) continue;
                        for (var piece : start.getPieces()) if (piece.getBoundingBox().intersects(box)) return true;
                    }
                }
            }
        }
        return false;
    }

    private void debris(ServerLevel level, BlockPos pos) {
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, LOG.get().defaultBlockState()),
                pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 56, 2.2, 0.6, 2.2, 0.12);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel server)) return;
        if (blocks.length == 0) { discard(); return; }
        if (!server.isAreaLoaded(blockPosition(), 16)) return;
        speed = Math.min(3, (speed + 0.08) * 0.98);
        setPos(getX(), Math.max(landingY, getY() - speed), getZ());
        if (getY() > landingY) return;
        settle(server);
        discard();
    }

    private void settle(ServerLevel level) {
        BlockPos origin = blockPosition();
        var living = level.getEntitiesOfClass(LivingEntity.class, new AABB(origin).inflate(16, 64, 16));
        int placed = 0;
        BlockPos lowest = origin;
        // 先放木头与叶子，再按从上往下的顺序检查果串支撑。避开下落期间新放的方块及生物。
        var occupied = living.stream().map(Entity::getBoundingBox).toList();
        java.util.Arrays.sort(blocks);
        for (int value : blocks) {
            var state = state(value);
            if (StarfruitBlock.isFruit(state)) continue;
            BlockPos target = origin.offset(offset(value));
            if (!level.isEmptyBlock(target)) continue;
            var space = new AABB(target);
            if (occupied.stream().anyMatch(space::intersects)) continue;
            if (level.setBlock(target, state, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE)) {
                placed++;
                if (target.getY() < lowest.getY()) lowest = target;
            }
        }
        // 两种果实可能交替出现，不能按果实种类分开挂回。
        for (int value : blocks) {
            var state = state(value);
            if (!StarfruitBlock.isFruit(state)) continue;
            BlockPos target = origin.offset(offset(value));
            if (level.isEmptyBlock(target) && state.canSurvive(level, target)) level.setBlock(target, state, Block.UPDATE_CLIENTS);
        }
        debris(level, lowest);
        playSound(SoundEvents.GENERIC_BIG_FALL, 5, 0.6F);
        LogUtils.getLogger().debug("Inverted tree landed at {}, solid blocks={}", lowest, placed);
    }

    public int[] blocks() { return blocks; }

    public static BlockPos offset(int value) {
        return new BlockPos(((value >> 3) & 31) - 15, -((value >> 13) & 63), ((value >> 8) & 31) - 15);
    }

    public static BlockState state(int value) {
        return switch (value & 7) {
            case DEAD_ID -> DECAYED.get().defaultBlockState();
            case LEAF_ID -> LEAVES.get().defaultBlockState();
            case FRUIT_ID -> FRUIT.get().defaultBlockState();
            case RARE_ID -> ENCHANTED_FRUIT.get().defaultBlockState();
            default -> LOG.get().defaultBlockState();
        };
    }

    public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(16, 48, 16); }
    @Override public boolean hurtServer(ServerLevel level, DamageSource source, float amount) { return false; }
    @Override protected void defineSynchedData(SynchedEntityData.Builder data) {}
    @Override public void writeSpawnData(RegistryFriendlyByteBuf data) { data.writeVarIntArray(blocks); }
    @Override public void readSpawnData(RegistryFriendlyByteBuf data) { blocks = data.readVarIntArray(LIMIT); }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putIntArray("Crown", blocks);
        output.putInt("LandingY", landingY);
        output.putDouble("FallSpeed", speed);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        blocks = input.getIntArray("Crown").orElse(new int[0]);
        landingY = input.getIntOr("LandingY", 0);
        speed = input.getDoubleOr("FallSpeed", 0);
    }
}
