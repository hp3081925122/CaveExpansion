package com.hp.caveexpansion;

import com.mojang.serialization.MapCodec;
import com.hp.caveexpansion.entity.Tuftail;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import static com.hp.caveexpansion.Caveexpansion.*;
import static com.hp.caveexpansion.LifeEssenceItem.*;

final class LifeEssenceOre extends BaseEntityBlock {
    private static final MapCodec<LifeEssenceOre> CODEC = simpleCodec(LifeEssenceOre::new);
    static final DeferredRegister<BlockEntityType<?>> ENTITIES = DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MOD_ID);
    private static final DeferredHolder<BlockEntityType<?>, BlockEntityType<Core>> CORE =
            ENTITIES.register("life_essence_ore", () -> BlockEntityType.Builder.of(Core::new, LIFE_ORE.get()).build(null));
    private static final int RADIUS = 5;
    private static final Direction[] SIDES = Direction.values();

    LifeEssenceOre(Properties properties) {
        super(properties);
    }

    @Override protected MapCodec<LifeEssenceOre> codec() { return CODEC; }
    @Override protected RenderShape getRenderShape(BlockState state) { return RenderShape.MODEL; }
    @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new Core(pos, state); }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, CORE.get(), Core::tick);
    }

    private static boolean exposed(Level level, BlockPos pos) {
        for (Direction direction : SIDES) {
            BlockPos neighbor = pos.relative(direction);
            if (!level.isLoaded(neighbor)) continue;
            BlockState state = level.getBlockState(neighbor);
            if (state.isAir() || state.canBeReplaced() && state.getFluidState().isEmpty()) return true;
        }
        return false;
    }

    private static final class Core extends BlockEntity {
        Core(BlockPos pos, BlockState state) {
            super(CORE.get(), pos, state);
        }

        static void tick(Level level, BlockPos pos, BlockState state, Core core) {
            // 按坐标错开矿石检查。封闭或充满的矿石不扫描四周。
            if ((level.getGameTime() + pos.hashCode()) % INTERVAL != 0 || !(level instanceof ServerLevel server)) return;
            float progress = core.components().getOrDefault(VITALITY.get(), 0F);
            if (progress >= FULL || !exposed(level, pos)) return;
            Vec3 center = Vec3.atCenterOf(pos);
            float total = progress;
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, new AABB(pos).inflate(RADIUS + 2))) {
                if (target instanceof Tuftail pet && pet.distanceToSqr(center) <= 49) pet.senseOre(center);
                if (target.distanceToSqr(center) > RADIUS * RADIUS) continue;
                total = drain(target, total);
                if (total >= FULL) break;
            }
            if (total < FULL && witherLog(level, pos)) total = Math.min(FULL, total + 1);
            if (total <= progress || core.isRemoved()) return;
            // 方块实体保存组件，采矿掉落表只把生机进度复制给精华。
            core.setComponents(DataComponentMap.builder().addAll(core.components()).set(VITALITY.get(), total).build());
            core.setChanged();
            server.sendParticles(ParticleTypes.HAPPY_VILLAGER, center.x, center.y, center.z, 4, 0.42, 0.42, 0.42, 0);
        }

        private static boolean witherLog(Level level, BlockPos pos) {
            for (BlockPos wood : BlockPos.withinManhattan(pos, RADIUS, RADIUS, RADIUS)) {
                if (wood.distSqr(pos) > RADIUS * RADIUS || !level.isLoaded(wood)) continue;
                BlockState log = level.getBlockState(wood);
                if (log.is(DECAYED.get()) || log.hasBlockEntity() || !log.is(BlockTags.LOGS)) continue;
                BlockState dead = DECAYED.get().defaultBlockState();
                if (log.hasProperty(RotatedPillarBlock.AXIS)) {
                    dead = dead.setValue(RotatedPillarBlock.AXIS, log.getValue(RotatedPillarBlock.AXIS));
                }
                if (level.setBlock(wood.immutable(), dead, Block.UPDATE_ALL)) return true;
            }
            return false;
        }
    }
}
