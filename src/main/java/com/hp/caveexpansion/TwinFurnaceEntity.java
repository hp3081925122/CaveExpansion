package com.hp.caveexpansion;

import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.common.util.LazyOptional;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.wrapper.SidedInvWrapper;

final class TwinFurnaceEntity extends AbstractFurnaceBlockEntity {
    private static final int SPEED = 4;
    static final int INPUT_A = 0, FUEL = 1, OUTPUT_A = 2, INPUT_B = 3, OUTPUT_B = 4;
    static final int SIZE = 5, GAUGES = 3;
    private static final int[] TOP = {INPUT_A, INPUT_B};
    private static final int[] BOTTOM = {OUTPUT_A, OUTPUT_B, FUEL};
    private static final int[] SIDES = {FUEL};
    private final Chamber left = new Chamber(INPUT_A, OUTPUT_A);
    private final Chamber right = new Chamber(INPUT_B, OUTPUT_B);
    private final SimpleContainerData gauges = new SimpleContainerData(GAUGES);
    private int heat, capacity;
    private LazyOptional<? extends IItemHandler>[] handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);

    TwinFurnaceEntity(BlockPos pos, BlockState state) {
        super(StarvineSilver.FURNACE_ENTITY.get(), pos, state, RecipeType.SMELTING);
        items = NonNullList.withSize(SIZE, ItemStack.EMPTY);
    }

    @Override
    protected Component getDefaultName() {
        return Component.translatable("block.caveexpansion.starvine_silver_furnace");
    }

    @Override
    protected AbstractContainerMenu createMenu(int id, Inventory inventory) {
        return new TwinFurnaceMenu(id, inventory, this, gauges);
    }

    @Override
    public int[] getSlotsForFace(Direction face) {
        return face == Direction.UP ? TOP : face == Direction.DOWN ? BOTTOM : SIDES;
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        if (slot == FUEL) return super.canPlaceItem(slot, stack);
        return (slot == INPUT_A || slot == INPUT_B) && level != null && canSmelt(level, stack);
    }

    static boolean canSmelt(Level level, ItemStack stack) {
        return !stack.isEmpty() && level.getRecipeManager()
                .getRecipeFor(RecipeType.SMELTING, new SimpleContainer(stack), level).isPresent();
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        if (!ItemStack.isSameItemSameTags(items.get(slot), stack)) {
            if (slot == INPUT_A) left.reset();
            if (slot == INPUT_B) right.reset();
        }
        int limit = Math.min(getMaxStackSize(), stack.getMaxStackSize());
        if (stack.getCount() > limit) stack.setCount(limit);
        items.set(slot, stack);
        setChanged();
    }

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> capability, @Nullable Direction facing) {
        if (!this.remove && facing != null && capability == ForgeCapabilities.ITEM_HANDLER) {
            if (facing == Direction.UP) return handlers[0].cast();
            if (facing == Direction.DOWN) return handlers[1].cast();
            return handlers[2].cast();
        }
        return super.getCapability(capability, facing);
    }

    @Override
    public void invalidateCaps() {
        super.invalidateCaps();
        for (var handler : handlers) handler.invalidate();
    }

    @Override
    public void reviveCaps() {
        super.reviveCaps();
        handlers = SidedInvWrapper.create(this, Direction.UP, Direction.DOWN, Direction.NORTH);
    }

    static void tick(Level level, BlockPos pos, BlockState state, TwinFurnaceEntity furnace) {
        boolean wasLit = state.getValue(TwinFurnaceBlock.LIT);
        boolean lit = furnace.work(level);
        if (lit != wasLit) {
            level.setBlock(pos, state.setValue(TwinFurnaceBlock.LIT, lit), Block.UPDATE_ALL);
            furnace.setChanged();
        }
    }

    private boolean work(Level level) {
        boolean emptyLeft = items.get(INPUT_A).isEmpty();
        boolean emptyRight = items.get(INPUT_B).isEmpty();
        if (emptyLeft && left.progress != 0) left.reset();
        if (emptyRight && right.progress != 0) right.reset();
        if (emptyLeft && emptyRight) return false;
        if (heat == 0 && items.get(FUEL).isEmpty()) return false;
        boolean runLeft = !emptyLeft && left.ready(level);
        boolean runRight = !emptyRight && right.ready(level);
        if (!runLeft && !runRight) return false;
        if (heat == 0 && !ignite(level)) return false;

        // 燃料按原版配方的时间单位计量。两膛同享这一刻的热量，停工时不扣余热。
        int step = Math.min(SPEED, heat);
        heat -= step;
        if (runLeft) left.advance(step);
        if (runRight) right.advance(step);
        updateGauges();
        // 进度需要存盘，只有物品数或亮灭改变时才通知比较器。
        level.blockEntityChanged(worldPosition);
        return true;
    }

    private boolean ignite(Level level) {
        ItemStack fuel = items.get(FUEL);
        int duration = getBurnDuration(fuel);
        if (duration <= 0) return false;
        heat = capacity = duration;
        ItemStack remainder = fuel.getCraftingRemainingItem();
        fuel.shrink(1);
        if (fuel.isEmpty()) {
            items.set(FUEL, remainder);
        } else if (!remainder.isEmpty()) {
            Containers.dropItemStack(level, worldPosition.getX() + 0.5, worldPosition.getY() + 1,
                    worldPosition.getZ() + 0.5, remainder);
        }
        setChanged();
        return true;
    }

    private void updateGauges() {
        // 菜单只传千分比，避免模组的高热值燃料超出短整数范围。
        gauges.set(0, fraction(heat, capacity));
        gauges.set(1, fraction(left.progress, left.total));
        gauges.set(2, fraction(right.progress, right.total));
    }

    private static int fraction(int value, int max) {
        return max <= 0 ? 0 : (int) Math.min(1000L, 1000L * value / max);
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        // 复用原版炉子的物品、名称、锁和配方经验账本。
        dataAccess.set(DATA_LIT_TIME, heat);
        dataAccess.set(DATA_LIT_DURATION, capacity);
        dataAccess.set(DATA_COOKING_PROGRESS, left.progress);
        dataAccess.set(DATA_COOKING_TOTAL_TIME, left.total);
        super.saveAdditional(tag);
        tag.putInt("BurnDuration", capacity);
        tag.putInt("RightCookTime", right.progress);
        tag.putInt("RightCookTimeTotal", right.total);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        heat = Math.max(0, tag.getInt("BurnTime"));
        capacity = Math.max(heat, tag.getInt("BurnDuration"));
        left.progress = tag.getInt("CookTime");
        left.total = tag.getInt("CookTimeTotal");
        right.progress = tag.getInt("RightCookTime");
        right.total = tag.getInt("RightCookTimeTotal");
        updateGauges();
    }

    private final class Chamber {
        private final int input, output;
        private final RecipeManager.CachedCheck<Container, SmeltingRecipe> lookup =
                RecipeManager.createCheck(RecipeType.SMELTING);
        private SmeltingRecipe recipe;
        private ItemStack product = ItemStack.EMPTY;
        private int progress, total;

        Chamber(int input, int output) {
            this.input = input;
            this.output = output;
        }

        void reset() {
            gauges.set(input == INPUT_A ? 1 : 2, 0);
            progress = total = 0;
            recipe = null;
            product = ItemStack.EMPTY;
        }

        boolean ready(Level level) {
            ItemStack stack = items.get(input);
            var material = new SimpleContainer(stack);
            var selected = lookup.getRecipeFor(material, level).orElse(null);
            if (selected == null) {
                reset();
                return false;
            }
            if (selected != recipe) {
                if (recipe != null) progress = 0;
                recipe = selected;
                total = Math.max(1, recipe.getCookingTime());
                product = recipe.assemble(material, level.registryAccess());
            }
            int limit = Math.min(getMaxStackSize(), product.getMaxStackSize());
            if (product.isEmpty() || product.getCount() > limit) return false;
            ItemStack stored = items.get(output);
            return stored.isEmpty() || ItemStack.isSameItemSameTags(stored, product)
                    && stored.getCount() + product.getCount() <= Math.min(getMaxStackSize(), stored.getMaxStackSize());
        }

        void advance(int step) {
            progress += step;
            if (progress < total) return;
            ItemStack stored = items.get(output);
            if (stored.isEmpty()) items.set(output, product.copy());
            else stored.grow(product.getCount());
            ItemStack stack = items.get(input);
            if (stack.is(Blocks.WET_SPONGE.asItem()) && items.get(FUEL).is(Items.BUCKET)) {
                items.set(FUEL, new ItemStack(Items.WATER_BUCKET));
            }
            stack.shrink(1);
            setRecipeUsed(recipe);
            reset();
            setChanged();
        }
    }
}
