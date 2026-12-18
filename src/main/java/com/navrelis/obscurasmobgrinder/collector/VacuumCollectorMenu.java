package com.navrelis.obscurasmobgrinder.collector;

import com.navrelis.obscurasmobgrinder.machine.MachineMenu;
import com.navrelis.obscurasmobgrinder.registry.GrindworksMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public class VacuumCollectorMenu extends MachineMenu {
	/** Buttons 0..5 cycle the side mode, in {@code Direction.values()} order (down, up, north, south, west, east). */
	public static final int BUTTON_SIDE_DOWN = 0;
	public static final int BUTTON_SHOW_AREA = 6;
	public static final int BUTTON_Y_DOWN = 7;
	public static final int BUTTON_Y_UP = 8;
	public static final int BUTTON_Z_DOWN = 9;
	public static final int BUTTON_Z_UP = 10;
	public static final int BUTTON_X_DOWN = 11;
	public static final int BUTTON_X_UP = 12;
	public static final int BUTTON_FILTER_MODE = 13;

	/** The nine filter ghosts follow the player slots, so that the older slot indices stay. */
	private final int ghostStart;

	public VacuumCollectorMenu(int id, Inventory inventory, BlockPos pos) {
		super(GrindworksMenus.VACUUM_COLLECTOR, id, inventory, pos, VacuumCollectorBlockEntity.SLOTS, true);

		for (int i = 0; i < VacuumCollectorBlockEntity.SLOTS; i++) {
			int slot = i;
			int x = i == 0 ? 8 : 30 + (i - 1) % 4 * 18;
			int y = i == 0 ? 74 : 18 + (i - 1) / 4 * 18;
			addMachineSlot(x, y, stack -> VacuumCollectorBlockEntity.isAllowed(slot, stack),
					() -> slot == 0 ? VacuumCollectorBlockEntity.MAX_RANGE_UPGRADES : 64);
		}

		addPlayerSlots(inventory, 8, 140, 198);
		ghostStart = slots.size();

		// Like the machine slots, a plain container on the client.
		Container filter = !inventory.player.level().isClientSide
				&& inventory.player.level().getBlockEntity(pos) instanceof VacuumCollectorBlockEntity collector
				? collector.filter() : new SimpleContainer(VacuumCollectorBlockEntity.FILTER_SLOTS);

		for (int i = 0; i < VacuumCollectorBlockEntity.FILTER_SLOTS; i++) {
			addSlot(new Slot(filter, i, 183 + i % 3 * 18, 18 + i / 3 * 18) {
				@Override
				public boolean mayPlace(ItemStack stack) {
					return false;
				}

				@Override
				public boolean mayPickup(Player player) {
					return false;
				}
			});
		}
	}

	/** A ghost slot only remembers an item: nothing is ever taken from or put into the player's stacks. */
	@Override
	public void clicked(int slotId, int button, ClickType type, Player player) {
		if (slotId < ghostStart || slotId >= slots.size()) {
			super.clicked(slotId, button, type, player);
		} else if (type == ClickType.PICKUP) {
			ItemStack carried = getCarried();
			slots.get(slotId).set(carried.isEmpty() ? ItemStack.EMPTY : carried.copyWithCount(1));
		} else if (type == ClickType.QUICK_MOVE) {
			slots.get(slotId).set(ItemStack.EMPTY);
		}
	}
}
