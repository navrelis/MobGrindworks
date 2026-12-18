package com.navrelis.obscurasmobgrinder.machine;

import net.minecraft.ChatFormatting;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

/** Block item with the lang lines {@code <block key>.tooltip_1} up to {@code _6}, stopping at the first gap. */
public class TooltipBlockItem extends BlockItem {
	public TooltipBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		for (int n = 1; n <= 6; n++) {
			String key = getDescriptionId() + ".tooltip_" + n;

			if (!Language.getInstance().has(key)) {
				break;
			}

			lines.add(Component.translatable(key).withStyle(ChatFormatting.YELLOW));
		}
	}
}
