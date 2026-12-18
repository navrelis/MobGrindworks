package com.navrelis.obscurasmobgrinder.grindwheel;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Hidden weapon of the grindwheel's fake player: +3 attack damage, -2.4 attack speed. */
public class GrindwheelBlade extends SwordItem {
	public GrindwheelBlade() {
		super(Tiers.DIAMOND, new Item.Properties().attributes(SwordItem.createAttributes(Tiers.DIAMOND, 0, -2.4F)));
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		lines.add(Component.translatable("tooltip.obscuras_mob_grinder.grindwheel_blade").withStyle(ChatFormatting.YELLOW));
	}
}
