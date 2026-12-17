package com.hp.caveexpansion;

import com.hp.caveexpansion.entity.Tuftail;
import java.util.ArrayList;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.*;
import static com.hp.caveexpansion.LifeEssenceItem.*;

public final class LifeEssenceOre extends BaseEntityBlock {
    static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    private static final RegistryObject<BlockEntityType<Core>> CORE =
            ENTITIES.register("life_essence_ore", () -> BlockEntityType.Builder.of(Core::new, LIFE_ORE.get()).build(null));
    private static final int RADIUS = 16;
    public static final int WARNING_RADIUS = RADIUS + 2;
    private static final String WARNED = "CaveOwlWarned";
    private static final String ROOT = "CaveLifeRoot";
    private static final BlockPos[] SECTION_OFFSETS = sectionOffsets();

    LifeEssenceOre(Properties properties) {
        super(properties);
    }

    @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Core(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CORE.get(), Core::tick);
    }

    static void bindRoot(WorldGenLevel level, BlockPos pos, BlockPos root) {
        if (level.getBlockEntity(pos) instanceof Core core) {
            core.getPersistentData().putLong(ROOT, root.asLong());
            core.setChanged();
        }
    }

    private static BlockPos[] sectionOffsets() {
        int reach = (RADIUS + 15) / 16;
        var offsets = new ArrayList<BlockPos>();
        for (var offset : BlockPos.withinManhattan(BlockPos.ZERO, reach, reach, reach)) {
            offsets.add(offset.immutable());
        }
        return offsets.toArray(BlockPos[]::new);
    }

    private static final class Core extends BlockEntity {
        private int sectionCursor;
        private float vitality;

        Core(BlockPos pos, BlockState state) {
            super(CORE.get(), pos, state);
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            if (vitality > 0F) {
                tag.putFloat(VITALITY_TAG, vitality >= FULL - 0.0001F ? (float) FULL : vitality);
            }
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            vitality = Mth.clamp(tag.getFloat(VITALITY_TAG), 0F, FULL);
        }

        static void tick(Level level, BlockPos pos, BlockState state, Core core) {
            // 按坐标错开矿石检查，封在根部岩层里也会吸取生机。
            if ((level.getGameTime() + pos.hashCode()) % INTERVAL != 0 || !(level instanceof ServerLevel server)) return;
            float progress = core.vitality;
            if (progress >= FULL) {
                core.checkFracture(server, progress);
                return;
            }
            Vec3 center = Vec3.atCenterOf(pos);
            float total = progress;
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(WARNING_RADIUS))) {
                double distance = target.distanceToSqr(center);
                if (target instanceof Tuftail pet && distance <= WARNING_RADIUS * WARNING_RADIUS) pet.senseOre(center);
                if (distance > RADIUS * RADIUS) continue;
                total = drain(target, total);
                if (total >= FULL) break;
            }
            if (total < FULL && core.witherLog(server, pos)) total = Math.min(FULL, total + 1);
            core.checkFracture(server, total);
            if (total <= progress || core.isRemoved()) return;
            // 方块实体保存生机进度 NBT，采矿掉落表通过 copy_nbt 复制给生命精华。
            core.vitality = total >= FULL - 0.0001F ? (float) FULL : total;
            core.setChanged();
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, center.x, center.y, center.z, 4, 0.42, 0.42, 0.42, 0);
        }

        private void checkFracture(ServerLevel level, float total) {
            if (total < 25 || !getPersistentData().contains(ROOT)) return;
            BlockPos root = BlockPos.of(getPersistentData().getLong(ROOT));
            if (!level.isAreaLoaded(root, 16)) return;
            // 每棵树只判定一次，即使重载区块或继续吸收也不重抽。
            getPersistentData().remove(ROOT);
            setChanged();
            // 有鸮预警时延后一轮再断树，区块重载后也不重新抽取概率。
            if (getPersistentData().contains(WARNED)) {
                getPersistentData().remove(WARNED);
                FallingCrown.breakTree(level, root, null);
            } else if (level.random.nextInt(4) == 0) {
                FallingCrown.breakTree(level, root, () -> {
                    getPersistentData().putLong(ROOT, root.asLong());
                    getPersistentData().putBoolean(WARNED, true);
                    setChanged();
                });
            }
        }

        private boolean witherLog(ServerLevel level, BlockPos pos) {
            // 先腐化矿石正下方的根须，即使它恰好跨过区段边界。
            BlockPos root = pos.below();
            if (level.isLoaded(root) && liveLog(level.getBlockState(root))) return decay(level, root);
            // 仅查询已加载区块。无原木的区段由调色板排除，每个周期至多细查一个区段。
            for (int i = 0; i < SECTION_OFFSETS.length; i++) {
                BlockPos offset = SECTION_OFFSETS[sectionCursor];
                sectionCursor = (sectionCursor + 1) % SECTION_OFFSETS.length;
                int sx = (pos.getX() >> 4) + offset.getX();
                int sy = (pos.getY() >> 4) + offset.getY();
                int sz = (pos.getZ() >> 4) + offset.getZ();
                if (sy < level.getMinSection() || sy >= level.getMaxSection()) continue;
                int dx = (sx << 4) - pos.getX(), dy = (sy << 4) - pos.getY(), dz = (sz << 4) - pos.getZ();
                if (gapSquared(dx) + gapSquared(dy) + gapSquared(dz) > RADIUS * RADIUS) continue;
                var chunk = level.getChunkSource().getChunkNow(sx, sz);
                if (chunk == null) continue;
                var section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                if (section.hasOnlyAir() || !section.maybeHas(Core::liveLog)) continue;
                BlockPos wood = nearestLog(section, pos, dx, dy, dz);
                return wood != null && decay(level, wood);
            }
            return false;
        }

        private static int gapSquared(int start) {
            int gap = Math.max(0, Math.max(start, -start - 15));
            return gap * gap;
        }

        private static boolean liveLog(BlockState state) {
            return !state.isAir() && !state.is(DECAYED.get()) && !state.hasBlockEntity() && state.is(BlockTags.LOGS);
        }

        private static BlockPos nearestLog(LevelChunkSection section, BlockPos pos, int dx, int dy, int dz) {
            int best = RADIUS * RADIUS + 1;
            BlockPos wood = null;
            for (int y = 0; y < 16; y++) {
                int yy = (dy + y) * (dy + y);
                if (yy >= best) continue;
                for (int z = 0; z < 16; z++) {
                    int yz = yy + (dz + z) * (dz + z);
                    if (yz >= best) continue;
                    for (int x = 0; x < 16; x++) {
                        int distance = yz + (dx + x) * (dx + x);
                        if (distance >= best || !liveLog(section.getBlockState(x, y, z))) continue;
                        best = distance;
                        wood = pos.offset(dx + x, dy + y, dz + z);
                    }
                }
            }
            return wood;
        }

        private static boolean decay(ServerLevel level, BlockPos wood) {
            BlockState log = level.getBlockState(wood);
            BlockState dead = DECAYED.get().defaultBlockState();
            if (log.hasProperty(RotatedPillarBlock.AXIS)) {
                dead = dead.setValue(RotatedPillarBlock.AXIS, log.getValue(RotatedPillarBlock.AXIS));
            }
            return level.setBlock(wood, dead, Block.UPDATE_ALL);
        }
    }
}
