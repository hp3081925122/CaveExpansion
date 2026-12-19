package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DecoratedPotBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.InvWrapper;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

// 旧版饰纹陶罐没有物品槽。只给神龛模板里的供罐补上储物、比较器和破罐掉落。
public final class OfferingPot extends DecoratedPotBlock {
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, MOD_ID);
    public static final RegistryObject<BlockEntityType<Contents>> TYPE = ENTITIES.register("moon_offering_pot",
            () -> BlockEntityType.Builder.of(Contents::new, SeaRelics.OFFERING_POT.get()).build(null));

    static void register(IEventBus bus) { ENTITIES.register(bus); }

    OfferingPot() { super(Properties.copy(Blocks.DECORATED_POT)); }

    @Override public Item asItem() { return Items.DECORATED_POT; }
    @Override public Contents newBlockEntity(BlockPos pos, BlockState state) { return new Contents(pos, state); }
    @Override public BlockState rotate(BlockState state, Rotation turn) {
        return state.setValue(BlockStateProperties.HORIZONTAL_FACING, turn.rotate(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }
    @Override public BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(BlockStateProperties.HORIZONTAL_FACING)));
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof Contents pot)) return InteractionResult.PASS;
        if (!level.mayInteract(player, pos)) return InteractionResult.FAIL;
        if (level instanceof ServerLevel server) {
            ItemStack held = player.getItemInHand(hand);
            ItemStack stored = pot.getItem(0);
            boolean accepts = !held.isEmpty() && (stored.isEmpty() ||
                    ItemStack.isSameItemSameTags(stored, held) && stored.getCount() < stored.getMaxStackSize());
            if (accepts) {
                player.awardStat(Stats.ITEM_USED.get(held.getItem()));
                ItemStack filled = held.copyWithCount(stored.getCount() + 1);
                pot.setItem(0, filled);
                if (!player.isCreative()) held.shrink(1);
                float pitch = 0.7F + 0.5F * filled.getCount() / filled.getMaxStackSize();
                level.playSound(null, pos, SoundEvents.DECORATED_POT_PLACE, SoundSource.BLOCKS, 1, pitch);
                server.sendParticles(ParticleTypes.POOF, pos.getX() + 0.5, pos.getY() + 1.2, pos.getZ() + 0.5, 7, 0, 0, 0, 0);
            } else {
                level.playSound(null, pos, SoundEvents.DECORATED_POT_HIT, SoundSource.BLOCKS, 1, 1);
            }
            level.blockEvent(pos, this, 1, accepts ? 0 : 1);
            level.gameEvent(player, GameEvent.BLOCK_CHANGE, pos);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    public void onRemove(BlockState old, Level level, BlockPos pos, BlockState next, boolean moving) {
        if (!next.is(this) && !level.isClientSide && level.getBlockEntity(pos) instanceof Contents pot) {
            Containers.dropContents(level, pos, pot);
            level.updateNeighbourForOutputSignal(pos, this);
        }
        super.onRemove(old, level, pos, next, moving);
    }

    @Override
    public void onProjectileHit(Level level, BlockState state, BlockHitResult hit, Projectile projectile) {
        BlockPos pos = hit.getBlockPos();
        if (!level.isClientSide && projectile.getType().is(EntityTypeTags.IMPACT_PROJECTILES)
                && projectile.mayInteract(level, pos)) {
            level.setBlock(pos, state.setValue(BlockStateProperties.CRACKED, true), UPDATE_INVISIBLE);
            level.destroyBlock(pos, true, projectile);
        }
    }

    @Override public boolean hasAnalogOutputSignal(BlockState state) { return true; }
    @Override public int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos) {
        return AbstractContainerMenu.getRedstoneSignalFromBlockEntity(level.getBlockEntity(pos));
    }

    public static final class Contents extends DecoratedPotBlockEntity implements Container {
        private ItemStack item = ItemStack.EMPTY;
        private ResourceLocation loot;
        private long seed;
        private LazyOptional<IItemHandler> handler = LazyOptional.of(() -> new InvWrapper(this));
        public long wobbleStart = -1;
        public boolean accepted;

        Contents(BlockPos pos, BlockState state) { super(pos, state); }

        @Override public BlockEntityType<?> getType() { return TYPE.get(); }
        @Override public int getContainerSize() { return 1; }
        @Override public boolean stillValid(Player player) { return Container.stillValidBlockEntity(this, player); }
        @Override public boolean isEmpty() { return getItem(0).isEmpty(); }
        @Override public void clearContent() { setItem(0, ItemStack.EMPTY); }

        @Override public ItemStack getItem(int slot) {
            if (slot != 0) return ItemStack.EMPTY;
            if (loot != null && level instanceof ServerLevel server) {
                var table = server.getServer().getLootData().getLootTable(loot);
                // 填充过程会再次查询物品槽，须先清掉待生成标志。
                loot = null;
                var params = new LootParams.Builder(server)
                        .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(worldPosition))
                        .create(LootContextParamSets.CHEST);
                table.fill(this, params, seed);
                setChanged();
            }
            return item;
        }

        @Override public void setItem(int slot, ItemStack stack) {
            if (slot != 0) return;
            loot = null;
            item = stack;
            setChanged();
        }

        @Override public ItemStack removeItem(int slot, int amount) {
            ItemStack taken = getItem(slot).split(amount);
            if (!taken.isEmpty()) setChanged();
            return taken;
        }

        @Override public ItemStack removeItemNoUpdate(int slot) {
            ItemStack taken = getItem(slot);
            if (slot == 0) item = ItemStack.EMPTY;
            return taken;
        }

        @Override public void load(CompoundTag tag) {
            super.load(tag);
            loot = tag.contains("LootTable") ? ResourceLocation.tryParse(tag.getString("LootTable")) : null;
            seed = tag.getLong("LootTableSeed");
            item = tag.contains("item") ? ItemStack.of(tag.getCompound("item")) : ItemStack.EMPTY;
        }

        @Override protected void saveAdditional(CompoundTag tag) {
            super.saveAdditional(tag);
            if (loot != null) {
                tag.putString("LootTable", loot.toString());
                if (seed != 0) tag.putLong("LootTableSeed", seed);
            } else if (!item.isEmpty()) tag.put("item", item.save(new CompoundTag()));
        }

        @Override public boolean triggerEvent(int id, int data) {
            if (id != 1 || level == null) return super.triggerEvent(id, data);
            wobbleStart = level.getGameTime();
            accepted = data == 0;
            return true;
        }

        @Override public <T> LazyOptional<T> getCapability(Capability<T> capability, Direction side) {
            return capability == ForgeCapabilities.ITEM_HANDLER ? handler.cast() : super.getCapability(capability, side);
        }
        @Override public void invalidateCaps() {
            super.invalidateCaps();
            handler.invalidate();
        }
        @Override public void reviveCaps() {
            super.reviveCaps();
            handler = LazyOptional.of(() -> new InvWrapper(this));
        }
    }
}
