package com.navrelis.obscurasmobgrinder.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlockEntity;
import net.fabricmc.fabric.api.transfer.v1.client.fluid.FluidVariantRendering;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.Block;

/** Draws the fluid; frame and glass are the block model. */
public class TankRenderer implements BlockEntityRenderer<FluidTankBlockEntity> {
	public TankRenderer(BlockEntityRendererProvider.Context context) {
	}

	@Override
	public void render(FluidTankBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		renderFluid(entity.getBlockState().getBlock(), entity.variant(), entity.amount(), entity.capacity(), false,
				pose, buffers, light, overlay);
	}

	static void renderFluid(Block block, FluidVariant variant, long amount, long capacity, boolean withBottom,
			PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		if (variant.isBlank() || amount <= 0L) {
			return;
		}

		TextureAtlasSprite sprite = FluidVariantRendering.getSprite(variant);

		if (sprite == null) {
			return;
		}

		// Inner footprint, floor and ceiling in px.
		boolean large = block == GrindworksBlocks.LARGE_TANK;
		float min = (large ? 1.75F : 2.25F) / 16.0F;
		float max = 1.0F - min;
		float floor = (large ? 3.0F : 2.0F) / 16.0F;
		float ceiling = (large ? 12.9F : 13.9F) / 16.0F;
		float top = floor + (ceiling - floor) * Math.min(1.0F, (float) amount / capacity);

		VertexConsumer consumer = buffers.getBuffer(RenderType.entityTranslucentCull(InventoryMenu.BLOCK_ATLAS));
		Quads quads = new Quads(consumer, pose.last(), sprite, FluidVariantRendering.getColor(variant) | 0xFF000000, light, overlay);

		// Corners are counter-clockwise seen from outside.
		quads.side(Direction.NORTH, max, min, min, min, floor, top);
		quads.side(Direction.SOUTH, min, max, max, max, floor, top);
		quads.side(Direction.WEST, min, min, min, max, floor, top);
		quads.side(Direction.EAST, max, max, max, min, floor, top);
		quads.flat(Direction.UP, min, max, top, min, max);

		if (withBottom) {
			quads.flat(Direction.DOWN, min, max, floor, max, min);
		}
	}

	private record Quads(VertexConsumer consumer, PoseStack.Pose pose, TextureAtlasSprite sprite, int color, int light, int overlay) {
		void side(Direction face, float leftX, float leftZ, float rightX, float rightZ, float bottom, float top) {
			float width = Math.abs(rightX - leftX + rightZ - leftZ);
			float left = (1.0F - width) / 2.0F;
			vertex(face, leftX, top, leftZ, left, 1.0F - top);
			vertex(face, leftX, bottom, leftZ, left, 1.0F - bottom);
			vertex(face, rightX, bottom, rightZ, left + width, 1.0F - bottom);
			vertex(face, rightX, top, rightZ, left + width, 1.0F - top);
		}

		void flat(Direction face, float min, float max, float y, float farZ, float nearZ) {
			vertex(face, min, y, farZ, min, min);
			vertex(face, min, y, nearZ, min, max);
			vertex(face, max, y, nearZ, max, max);
			vertex(face, max, y, farZ, max, min);
		}

		private void vertex(Direction face, float x, float y, float z, float u, float v) {
			consumer.addVertex(pose, x, y, z)
					.setColor(color)
					.setUv(sprite.getU(u), sprite.getV(v))
					.setOverlay(overlay)
					.setLight(light)
					.setNormal(pose, face.getStepX(), face.getStepY(), face.getStepZ());
		}
	}
}
