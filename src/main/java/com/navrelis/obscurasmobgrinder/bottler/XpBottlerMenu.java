package com.navrelis.obscurasmobgrinder.bottler;

import com.navrelis.obscurasmobgrinder.machine.MachineMenu;
import com.navrelis.obscurasmobgrinder.registry.GrindworksMenus;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class XpBottlerMenu extends MachineMenu {
	public XpBottlerMenu(int id, Inventory inventory, BlockPos pos) {
		super(GrindworksMenus.XP_BOTTLER, id, inventory, pos, XpBottlerBlockEntity.SLOTS, true);
		addMachineSlot(62, 35, stack -> XpBottlerBlockEntity.isAllowed(XpBottlerBlockEntity.INPUT, stack), () -> 64);
		addMachineSlot(116, 35, stack -> false, () -> 64);
		addPlayerSlots(inventory, 8, 84, 142);
	}

	/** Vanilla merges onto equal stacks without asking the slot, which would fill the output. */
	@Override
	public ItemStack quickMoveStack(Player player, int index) {
		if (index >= XpBottlerBlockEntity.SLOTS && !slots.get(index).getItem().is(Items.GLASS_BOTTLE)) {
			return ItemStack.EMPTY;
		}

		return super.quickMoveStack(player, index);
	}
}
