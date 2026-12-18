package com.navrelis.obscurasmobgrinder.tank;

import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.block.Block;

import java.util.List;

public class TankItem extends BlockItem {
	public TankItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		TankContents contents = stack.get(GrindworksComponents.TANK_CONTENTS);
		long capacity = ((FluidTankBlock) getBlock()).capacity();

		if (contents == null) {
			lines.add(Component.translatable("tooltip.obscuras_mob_grinder.tank_capacity",
					XpConstants.toMillibuckets(capacity), capacity / FluidConstants.BUCKET).withStyle(ChatFormatting.BLUE));
		} else if (!contents.isEmpty()) {
			appendContents(lines, contents, capacity);
		}
	}

	/** The stored fluid and its amount, for items that carry {@link TankContents}. */
	public static void appendContents(List<Component> lines, TankContents contents, long capacity) {
		lines.add(Component.translatable("tooltip.obscuras_mob_grinder.tank_contains",
				FluidVariantAttributes.getName(contents.fluid())).withStyle(ChatFormatting.GREEN));
		lines.add(Component.translatable("tooltip.obscuras_mob_grinder.tank_amount",
				XpConstants.toMillibuckets(contents.amount()), XpConstants.toMillibuckets(capacity)).withStyle(ChatFormatting.BLUE));
	}
}
