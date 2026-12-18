package com.navrelis.obscurasmobgrinder.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.function.IntSupplier;
import java.util.function.Predicate;

/**
 * Menu of a machine: the machine slots first, then player main inventory (27) and hotbar (9).
 * Subclasses call {@link #addMachineSlot} for every machine slot in order, then {@link #addPlayerSlots}.
 */
public abstract class MachineMenu extends AbstractContainerMenu {
	private final BlockPos pos;
	private final Container container;
	private final boolean fillPlayerFromEnd;
	private int machineSlots;
	/** Slots from here on (a subclass's own) take no part in shift-clicking. */
	private int playerSlotsEnd;

	/** @param fillPlayerFromEnd shift-click out of the machine fills the player inventory from the hotbar end */
	protected MachineMenu(MenuType<?> type, int id, Inventory inventory, BlockPos pos, int size, boolean fillPlayerFromEnd) {
		super(type, id);
		this.pos = pos;
		this.fillPlayerFromEnd = fillPlayerFromEnd;
		// Like vanilla, the client only ever fills a plain container from the server's slot updates.
		this.container = !inventory.player.level().isClientSide
				&& inventory.player.level().getBlockEntity(pos) instanceof MachineBlockEntity machine
				&& machine.getContainerSize() == size ? machine : new SimpleContainer(size);
	}

	/** Position of the machine; screens read its synced data from here every frame. */
	public BlockPos pos() {
		return pos;
	}

	protected void addMachineSlot(int x, int y, Predicate<ItemStack> accepts, IntSupplier limit) {
		addSlot(new Slot(container, machineSlots++, x, y) {
			@Override
			public boolean mayPlace(ItemStack stack) {
				return accepts.test(stack);
			}

			@Override
			public int getMaxStackSize() {
				return limit.getAsInt();
			}
		});
	}

	protected void addPlayerSlots(Inventory inventory, int x, int mainY, int hotbarY) {
		for (int row = 0; row < 3; row++) {
			for (int column = 0; column < 9; column++) {
				addSlot(new Slot(inventory, column + row * 9 + 9, x + column * 18, mainY + row * 18));
			}
		}

		for (int column = 0; column < 9; column++) {
			addSlot(new Slot(inventory, column, x + column * 18, hotbarY));
		}

		playerSlotsEnd = slots.size();
	}

	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		Slot slot = slots.get(index);

		if (index >= playerSlotsEnd || !slot.hasItem()) {
			return ItemStack.EMPTY;
		}

		ItemStack stack = slot.getItem();
		ItemStack before = stack.copy();
		boolean moved = index < machineSlots
				? moveItemStackTo(stack, machineSlots, playerSlotsEnd, fillPlayerFromEnd)
				: moveItemStackTo(stack, 0, machineSlots, false);

		if (!moved) {
			return ItemStack.EMPTY;
		}

		if (stack.isEmpty()) {
			slot.setByPlayer(ItemStack.EMPTY);
		} else {
			slot.setChanged();
		}

		return before;
	}

	@Override
	public boolean stillValid(Player player) {
		return player.level().isClientSide || container instanceof MachineBlockEntity machine && machine.stillValid(player);
	}
}
