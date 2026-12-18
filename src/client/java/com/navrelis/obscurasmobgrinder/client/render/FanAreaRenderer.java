package com.navrelis.obscurasmobgrinder.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.navrelis.obscurasmobgrinder.fan.MobFanBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;

public class FanAreaRenderer implements BlockEntityRenderer<MobFanBlockEntity> {
	public FanAreaRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(MobFanBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		if (entity.showArea()) {
			renderBox(entity.pushArea(), entity.getBlockPos(), 0.0F, 0.0F, 1.0F, pose, buffers);
		}
	}

	/** A wire outline of an area in world coordinates, drawn relative to the block entity. */
	static void renderBox(AABB area, BlockPos origin, float red, float green, float blue, PoseStack pose, MultiBufferSource buffers) {
		AABB box = area.move(-origin.getX(), -origin.getY(), -origin.getZ()).deflate(0.0005);
		LevelRenderer.renderLineBox(pose, buffers.getBuffer(RenderType.lines()), box, red, green, blue, 1.0F);
	}

	@Override
	public boolean shouldRenderOffScreen(MobFanBlockEntity entity) {
		return entity.showArea();
	}

	@Override
	public int getViewDistance() {
		return 128;
	}
}
