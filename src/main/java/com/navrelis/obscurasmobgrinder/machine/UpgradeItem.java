package com.navrelis.obscurasmobgrinder.machine;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;
import java.util.function.IntSupplier;

/** An upgrade with one tooltip line; the slot maximum is its {@code %s} argument. */
public class UpgradeItem extends Item {
	private final String tooltipKey;
	private final IntSupplier max;

	public UpgradeItem(Properties properties, String tooltipKey, IntSupplier max) {
		super(properties);
		this.tooltipKey = tooltipKey;
		this.max = max;
	}

	public int max() {
		return max.getAsInt();
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable(tooltipKey, max()).withStyle(ChatFormatting.YELLOW));
	}
}
