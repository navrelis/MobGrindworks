package com.navrelis.obscurasmobgrinder.fan;

import com.navrelis.obscurasmobgrinder.machine.MachineMenu;
import com.navrelis.obscurasmobgrinder.registry.GrindworksMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;

public class MobFanMenu extends MachineMenu {
	public static final int BUTTON_SHOW_AREA = 0;

	public MobFanMenu(int id, Inventory inventory, BlockPos pos) {
		super(GrindworksMenus.MOB_FAN, id, inventory, pos, MobFanBlockEntity.SLOTS, false);

		for (int i = 0; i < MobFanBlockEntity.SLOTS; i++) {
			int slot = i;
			addMachineSlot(44, 18 + i * 18,
					stack -> MobFanBlockEntity.isUpgradeFor(slot, stack), () -> MobFanBlockEntity.upgradeLimit(slot));
		}

		addPlayerSlots(inventory, 8, 84, 142);
	}
}
