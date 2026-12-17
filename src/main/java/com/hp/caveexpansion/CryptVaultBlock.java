package com.hp.caveexpansion;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.CRYPT_VAULT;
import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

/**
 * 地下墓园主棺宝库（等价还原 1.21 原版 Vault 机关）：
 * 每位玩家持 3 枚「归魂陶片」（CaveGraveSeal:1b）右键解锁一次，按节拍弹出对应战利品表物品。
 */
public final class CryptVaultBlock extends BaseEntityBlock {
    public static final DirectionProperty FACING = HorizontalDirectionalBlock.FACING;
    public static final BooleanProperty ACTIVE = BooleanProperty.create("active");
    static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    static final RegistryObject<BlockEntityType<VaultEntity>> ENTITY =
            ENTITIES.register("crypt_vault", () -> BlockEntityType.Builder.of(VaultEntity::new, CRYPT_VAULT.get()).build(null));

    CryptVaultBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(ACTIVE, true));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, ACTIVE);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    public BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new VaultEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ENTITY.get(), VaultEntity::tick);
    }

    /** 判定物品是否为地下墓园考古产出的归魂陶片。 */
    public static boolean isGraveSeal(ItemStack stack) {
        if (!stack.is(Items.MOURNER_POTTERY_SHERD)) return false;
        CompoundTag tag = stack.getTag();
        return tag != null && tag.getBoolean("CaveGraveSeal");
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        ItemStack held = player.getItemInHand(hand);
        if (!(level instanceof ServerLevel server) || !(level.getBlockEntity(pos) instanceof VaultEntity vault)) {
            return isGraveSeal(held) ? InteractionResult.SUCCESS : InteractionResult.PASS;
        }
        if (vault.isEjecting()) {
            return InteractionResult.CONSUME;
        }
        if (!isGraveSeal(held)) {
            server.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.7F, 0.65F);
            return InteractionResult.CONSUME;
        }
        if (vault.hasRewarded(player.getUUID())) {
            server.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.8F, 0.7F);
            server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 6, 0.25, 0.2, 0.25, 0.02);
            return InteractionResult.CONSUME;
        }
        int required = vault.requiredKeys();
        if (held.getCount() < required) {
            server.playSound(null, pos, SoundEvents.CHEST_LOCKED, SoundSource.BLOCKS, 0.8F, 1.15F);
            server.sendParticles(ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 0.8, pos.getZ() + 0.5, 5, 0.2, 0.15, 0.2, 0.02);
            return InteractionResult.CONSUME;
        }
        if (!player.getAbilities().instabuild) {
            held.shrink(required);
        }
        vault.unlockFor(server, player);
        return InteractionResult.CONSUME;
    }

    public static final class VaultEntity extends BlockEntity {
        private static final ResourceLocation DEFAULT_LOOT = new ResourceLocation(MOD_ID, "chests/crypt_reliquary");
        private ResourceLocation lootTable = DEFAULT_LOOT;
        private int requiredKeys = 3;
        private final Set<UUID> rewarded = new HashSet<>();
        private final Deque<ItemStack> pending = new ArrayDeque<>();
        private int ejectCooldown;

        VaultEntity(BlockPos pos, BlockState state) {
            super(ENTITY.get(), pos, state);
        }

        boolean isEjecting() {
            return !pending.isEmpty();
        }

        boolean hasRewarded(UUID id) {
            return rewarded.contains(id);
        }

        int requiredKeys() {
            return Math.max(1, requiredKeys);
        }

        void unlockFor(ServerLevel level, Player player) {
            rewarded.add(player.getUUID());
            var table = level.getServer().getLootData().getLootTable(lootTable);
            LootParams params = new LootParams.Builder(level)
                    .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                    .withLuck(player.getLuck())
                    .withParameter(LootContextParams.THIS_ENTITY, player)
                    .create(LootContextParamSets.CHEST);
            for (ItemStack item : table.getRandomItems(params)) {
                if (!item.isEmpty()) pending.addLast(item);
            }
            ejectCooldown = 10;
            level.playSound(null, worldPosition, SoundEvents.RESPAWN_ANCHOR_CHARGE, SoundSource.BLOCKS, 1.0F, 1.15F);
            level.playSound(null, worldPosition, SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 0.7F, 1.35F);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    worldPosition.getX() + 0.5, worldPosition.getY() + 0.85, worldPosition.getZ() + 0.5,
                    18, 0.35, 0.25, 0.35, 0.04);
            setChanged();
        }

        static void tick(Level level, BlockPos pos, BlockState state, VaultEntity vault) {
            if (!(level instanceof ServerLevel server)) return;
            // 有未领取玩家靠近时保持亮灯与微弱魂火粒子，否则熄灭表示已开启完毕。
            if (level.getGameTime() % 10 == 0) {
                boolean hasUnrewarded = false;
                for (Player p : server.players()) {
                    if (!p.isSpectator() && p.distanceToSqr(Vec3.atCenterOf(pos)) <= 12.0 * 12.0
                            && !vault.rewarded.contains(p.getUUID())) {
                        hasUnrewarded = true;
                        break;
                    }
                }
                boolean shouldBeActive = hasUnrewarded || !vault.pending.isEmpty();
                if (state.getValue(ACTIVE) != shouldBeActive) {
                    server.setBlock(pos, state.setValue(ACTIVE, shouldBeActive), Block.UPDATE_ALL);
                }
                if (shouldBeActive && vault.pending.isEmpty() && server.random.nextInt(3) == 0) {
                    server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                            pos.getX() + 0.5, pos.getY() + 0.65, pos.getZ() + 0.5,
                            1, 0.25, 0.15, 0.25, 0.01);
                }
            }
            if (vault.pending.isEmpty()) return;
            if (--vault.ejectCooldown > 0) return;
            ItemStack next = vault.pending.pollFirst();
            if (next != null && !next.isEmpty()) {
                double x = pos.getX() + 0.5;
                double y = pos.getY() + 1.08;
                double z = pos.getZ() + 0.5;
                ItemEntity drop = new ItemEntity(server, x, y, z, next);
                drop.setDeltaMovement(
                        (server.random.nextDouble() - 0.5) * 0.12,
                        0.28 + server.random.nextDouble() * 0.08,
                        (server.random.nextDouble() - 0.5) * 0.12
                );
                server.addFreshEntity(drop);
                server.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.85F, 0.85F + server.random.nextFloat() * 0.25F);
                server.sendParticles(ParticleTypes.SOUL, x, y, z, 4, 0.15, 0.1, 0.15, 0.02);
            }
            vault.ejectCooldown = 10;
            vault.setChanged();
        }

        @Override
        protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            tag.putString("LootTable", lootTable.toString());
            tag.putInt("RequiredKeys", requiredKeys);
            ListTag players = new ListTag();
            for (UUID id : rewarded) {
                players.add(NbtUtils.createUUID(id));
            }
            tag.put("RewardedPlayers", players);
            ListTag queue = new ListTag();
            for (ItemStack item : pending) {
                queue.add(item.save(new CompoundTag()));
            }
            tag.put("PendingLoot", queue);
        }

        @Override
        public void load(CompoundTag tag) {
            super.load(tag);
            if (tag.contains("LootTable", Tag.TAG_STRING)) {
                ResourceLocation parsed = ResourceLocation.tryParse(tag.getString("LootTable"));
                if (parsed != null) lootTable = parsed;
            }
            if (tag.contains("RequiredKeys", Tag.TAG_INT)) {
                requiredKeys = Math.max(1, tag.getInt("RequiredKeys"));
            }
            rewarded.clear();
            if (tag.contains("RewardedPlayers", Tag.TAG_LIST)) {
                for (Tag entry : tag.getList("RewardedPlayers", Tag.TAG_INT_ARRAY)) {
                    rewarded.add(NbtUtils.loadUUID(entry));
                }
            }
            pending.clear();
            if (tag.contains("PendingLoot", Tag.TAG_LIST)) {
                ListTag queue = tag.getList("PendingLoot", Tag.TAG_COMPOUND);
                for (int i = 0; i < queue.size(); i++) {
                    ItemStack stack = ItemStack.of(queue.getCompound(i));
                    if (!stack.isEmpty()) pending.addLast(stack);
                }
            }
        }
    }
}
