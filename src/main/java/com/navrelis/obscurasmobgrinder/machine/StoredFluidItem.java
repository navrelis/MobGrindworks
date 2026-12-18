package com.navrelis.obscurasmobgrinder.machine;

import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.tank.TankContents;
import com.navrelis.obscurasmobgrinder.tank.TankItem;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Item of a machine with a tank: its usual lines, then the fluid it kept when broken. */
public class StoredFluidItem extends TooltipBlockItem {
	private final long capacity;

	public StoredFluidItem(Block block, Properties properties, long capacity) {
		super(block, properties);
		this.capacity = capacity;
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		super.appendHoverText(stack, context, lines, flag);
		TankContents contents = stack.get(GrindworksComponents.TANK_CONTENTS);

		if (contents != null && !contents.isEmpty()) {
			TankItem.appendContents(lines, contents, capacity);
		}
	}
}
