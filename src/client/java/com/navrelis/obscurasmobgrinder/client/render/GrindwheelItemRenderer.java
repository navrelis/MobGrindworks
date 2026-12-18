package com.navrelis.obscurasmobgrinder.client.render;

import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelBlock;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;

public final class GrindwheelItemRenderer {
	private GrindwheelItemRenderer() {
	}

	public static void register() {
		BuiltinItemRendererRegistry.INSTANCE.register(GrindworksItems.MOB_GRINDWHEEL, (stack, mode, pose, buffers, light, overlay) -> {
			Minecraft client = Minecraft.getInstance();
			client.getBlockRenderer().renderSingleBlock(GrindworksBlocks.MOB_GRINDWHEEL.defaultBlockState()
					.setValue(GrindwheelBlock.FACING, Direction.UP), pose, buffers, light, overlay);
			// Baked per draw so that a resource reload leaves nothing stale.
			GrindwheelRenderer.renderParts(client.getEntityModels().bakeLayer(GrindwheelRenderer.LAYER), 0.0F, pose, buffers, light, overlay);
		});
	}
}
