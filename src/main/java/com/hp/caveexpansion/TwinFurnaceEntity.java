package com.hp.caveexpansion;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.NonNullList;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Containers;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipePropertySet;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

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
    // 传输事务提交后统一重置受影响的炉膛进度，避免回滚时误清状态。
    private int pendingReset;
    private final SnapshotJournal<Integer> resetJournal = new SnapshotJournal<>() {
        @Override
        protected Integer createSnapshot() {
            return pendingReset;
        }

        @Override
        protected void revertToSnapshot(Integer snapshot) {
            pendingReset = snapshot;
        }

        @Override
        protected void onRootCommit(Integer originalState) {
            if ((pendingReset & 1) != 0) left.reset();
            if ((pendingReset & 2) != 0) right.reset();
            pendingReset = 0;
        }
    };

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
        if (stack.isEmpty()) return false;
        if (level instanceof ServerLevel server) {
            return server.recipeAccess().getRecipeFor(RecipeType.SMELTING, new SingleRecipeInput(stack), server).isPresent();
        }
        return level.recipeAccess().propertySet(RecipePropertySet.FURNACE_INPUT).test(stack);
    }

    @Override
    public void setItem(int slot, ItemStack stack, boolean insideTransaction) {
        if (!insideTransaction && !ItemStack.isSameItemSameComponents(items.get(slot), stack)) {
            if (slot == INPUT_A) left.reset();
            if (slot == INPUT_B) right.reset();
        }
        stack.limitSize(getMaxStackSize(stack));
        items.set(slot, stack);
        if (!insideTransaction) setChanged();
    }

    @Override
    public void onTransfer(int slot, int amountChange, TransactionContext transaction) {
        if (slot == INPUT_A || slot == INPUT_B) {
            int count = getItem(slot).getCount();
            if (count == 0 || count == amountChange) {
                resetJournal.updateSnapshots(transaction);
                pendingReset |= slot == INPUT_A ? 1 : 2;
            }
        }
    }

    static void tick(ServerLevel level, BlockPos pos, BlockState state, TwinFurnaceEntity furnace) {
        boolean wasLit = state.getValue(TwinFurnaceBlock.LIT);
        boolean lit = furnace.work(level);
        if (lit != wasLit) {
            level.setBlock(pos, state.setValue(TwinFurnaceBlock.LIT, lit), Block.UPDATE_ALL);
            furnace.setChanged();
        }
    }

    private boolean work(ServerLevel level) {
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

    private boolean ignite(ServerLevel level) {
        ItemStack fuel = items.get(FUEL);
        int duration = getBurnDuration(level.fuelValues(), fuel);
        if (duration <= 0) return false;
        heat = capacity = duration;
        ItemStackTemplate remainderTemplate = fuel.getCraftingRemainder();
        ItemStack remainder = remainderTemplate != null ? remainderTemplate.create() : ItemStack.EMPTY;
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
    protected void saveAdditional(ValueOutput output) {
        // 复用原版炉子的物品、名称、锁和配方经验账本。
        dataAccess.set(DATA_LIT_TIME, heat);
        dataAccess.set(DATA_LIT_DURATION, capacity);
        dataAccess.set(DATA_COOKING_PROGRESS, left.progress);
        dataAccess.set(DATA_COOKING_TOTAL_TIME, left.total);
        super.saveAdditional(output);
        output.putInt("BurnDuration", capacity);
        output.putInt("RightCookTime", right.progress);
        output.putInt("RightCookTimeTotal", right.total);
    }

    @Override
    protected void loadAdditional(ValueInput input) {
        super.loadAdditional(input);
        heat = Math.max(0, input.getIntOr("lit_time_remaining", 0));
        capacity = Math.max(heat, input.getIntOr("BurnDuration", input.getIntOr("lit_total_time", 0)));
        left.progress = input.getIntOr("cooking_time_spent", 0);
        left.total = input.getIntOr("cooking_total_time", 0);
        right.progress = input.getIntOr("RightCookTime", 0);
        right.total = input.getIntOr("RightCookTimeTotal", 0);
        updateGauges();
    }

    private final class Chamber {
        private final int input, output;
        private final RecipeManager.CachedCheck<SingleRecipeInput, SmeltingRecipe> lookup =
                RecipeManager.createCheck(RecipeType.SMELTING);
        private RecipeHolder<SmeltingRecipe> recipe;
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

        boolean ready(ServerLevel level) {
            ItemStack stack = items.get(input);
            var material = new SingleRecipeInput(stack);
            var selected = lookup.getRecipeFor(material, level).orElse(null);
            if (selected == null) {
                reset();
                return false;
            }
            if (selected != recipe) {
                if (recipe != null) progress = 0;
                recipe = selected;
                total = Math.max(1, recipe.value().cookingTime());
                product = recipe.value().assemble(material);
            }
            if (product.isEmpty() || product.getCount() > getMaxStackSize(product)) return false;
            ItemStack stored = items.get(output);
            return stored.isEmpty() || ItemStack.isSameItemSameComponents(stored, product)
                    && stored.getCount() + product.getCount() <= getMaxStackSize(stored);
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
