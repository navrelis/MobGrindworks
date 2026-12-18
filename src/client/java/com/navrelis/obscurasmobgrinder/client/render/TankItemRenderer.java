package com.navrelis.obscurasmobgrinder.client.render;

import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlock;
import com.navrelis.obscurasmobgrinder.tank.TankContents;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;

public final class TankItemRenderer {
	private TankItemRenderer() {
	}

	public static void register() {
		register(GrindworksItems.SMALL_TANK, GrindworksBlocks.SMALL_TANK);
		register(GrindworksItems.LARGE_TANK, GrindworksBlocks.LARGE_TANK);
		register(GrindworksItems.XP_DRAIN_TANK, GrindworksBlocks.XP_DRAIN_TANK);
	}

	private static void register(Item item, FluidTankBlock block) {
		BuiltinItemRendererRegistry.INSTANCE.register(item, (stack, mode, pose, buffers, light, overlay) -> {
			Minecraft.getInstance().getBlockRenderer().renderSingleBlock(block.defaultBlockState(), pose, buffers, light, overlay);
			TankContents contents = stack.getOrDefault(GrindworksComponents.TANK_CONTENTS, TankContents.EMPTY);
			TankRenderer.renderFluid(block, contents.fluid(), contents.amount(), block.capacity(), true, pose, buffers, light, overlay);
		});
	}
}
