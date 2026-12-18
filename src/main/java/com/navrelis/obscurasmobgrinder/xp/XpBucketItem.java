package com.navrelis.obscurasmobgrinder.xp;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.material.Fluid;

import java.util.List;

/** The XP Fluid Bucket: a vanilla bucket that says what it is for. */
public class XpBucketItem extends BucketItem {
	public XpBucketItem(Fluid fluid, Properties properties) {
		super(fluid, properties);
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
		for (int n = 1; n <= 3; n++) {
			// Only the first line has a placeholder.
			lines.add(Component.translatable("tooltip.obscuras_mob_grinder.xp_fluid_bucket_" + n,
					FluidConstants.BUCKET / XpConstants.DROPLETS_PER_XP).withStyle(ChatFormatting.GRAY));
		}
	}
}
