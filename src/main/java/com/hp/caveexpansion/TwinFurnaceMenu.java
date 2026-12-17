package com.hp.caveexpansion;

import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.FurnaceResultSlot;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import static com.hp.caveexpansion.TwinFurnaceEntity.*;

public final class TwinFurnaceMenu extends AbstractContainerMenu {
    private final Container furnace;
    private final ContainerData gauges;
    private final Level level;

    public TwinFurnaceMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(SIZE), new SimpleContainerData(GAUGES));
    }

    TwinFurnaceMenu(int id, Inventory inventory, Container furnace, ContainerData gauges) {
        super(StarvineSilver.FURNACE_MENU.get(), id);
        checkContainerSize(furnace, SIZE);
        checkContainerDataCount(gauges, GAUGES);
        this.furnace = furnace;
        this.gauges = gauges;
        level = inventory.player.level();
        furnace.startOpen(inventory.player);

        addSlot(input(INPUT_A, 30));
        addSlot(new Slot(furnace, FUEL, 80, 50) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.BUCKET) || stack.getBurnTime(RecipeType.SMELTING, level.fuelValues()) > 0;
            }

            @Override
            public int getMaxStackSize(ItemStack stack) {
                return stack.is(Items.BUCKET) ? 1 : super.getMaxStackSize(stack);
            }
        });
        addSlot(new FurnaceResultSlot(inventory.player, furnace, OUTPUT_A, 30, 54));
        addSlot(input(INPUT_B, 130));
        addSlot(new FurnaceResultSlot(inventory.player, furnace, OUTPUT_B, 130, 54));

        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, 9 + row * 9 + col, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        addDataSlots(gauges);
    }

    private Slot input(int index, int x) {
        return new Slot(furnace, index, x, 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return canSmelt(level, stack);
            }
        };
    }

    public int heat() {
        return gauges.get(0);
    }

    public int progress(boolean right) {
        return gauges.get(right ? 2 : 1);
    }

    @Override
    public boolean stillValid(Player player) {
        return furnace.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        furnace.stopOpen(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean result = index == OUTPUT_A || index == OUTPUT_B;
        if (index < SIZE) {
            if (!moveItemStackTo(stack, SIZE, SIZE + 36, result)) return ItemStack.EMPTY;
            if (result) slot.onQuickCraft(stack, original);
        } else if (canSmelt(level, stack)) {
            // 优先补充同种材料，再用另一个空膛，给第二种材料保留位置。
            boolean matchRight = ItemStack.isSameItemSameComponents(furnace.getItem(INPUT_B), stack);
            int first = matchRight ? INPUT_B : INPUT_A;
            int second = matchRight ? INPUT_A : INPUT_B;
            moveItemStackTo(stack, first, first + 1, false);
            if (!stack.isEmpty()) moveItemStackTo(stack, second, second + 1, false);
        } else if (stack.getBurnTime(RecipeType.SMELTING, level.fuelValues()) > 0) {
            if (!moveItemStackTo(stack, FUEL, FUEL + 1, false)) return ItemStack.EMPTY;
        } else if (index < SIZE + 27) {
            if (!moveItemStackTo(stack, SIZE + 27, SIZE + 36, false)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, SIZE, SIZE + 27, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.getCount() == original.getCount()) return ItemStack.EMPTY;
        if (stack.isEmpty()) slot.setByPlayer(ItemStack.EMPTY);
        else slot.setChanged();
        slot.onTake(player, stack);
        return original;
    }
}
