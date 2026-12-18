package com.navrelis.obscurasmobgrinder.grindwheel;

import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import com.navrelis.obscurasmobgrinder.machine.MachineMenu;
import com.navrelis.obscurasmobgrinder.registry.GrindworksMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;

public class GrindwheelMenu extends MachineMenu {
	public static final int BUTTON_TARGETS = 0;

	public GrindwheelMenu(int id, Inventory inventory, BlockPos pos) {
		super(GrindworksMenus.MOB_GRINDWHEEL, id, inventory, pos, GrindwheelBlockEntity.SLOTS, true);

		for (int i = 0; i < GrindwheelBlockEntity.SLOTS; i++) {
			int slot = i;
			addMachineSlot(62 + i % 3 * 18, 26 + i / 3 * 18,
					stack -> GrindwheelBlockEntity.isUpgradeFor(slot, stack), ServerConfig::grindwheelMaxUpgrades);
		}

		addPlayerSlots(inventory, 8, 84, 142);
	}
}
