package com.navrelis.obscurasmobgrinder.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.collector.SideMode;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Draws the side connectors and the area box; core and cage are the block model. */
public class CollectorRenderer implements BlockEntityRenderer<VacuumCollectorBlockEntity> {
	public static final ModelLayerLocation ITEM_LAYER = layer("vacuum_collector_item_connector");
	public static final ModelLayerLocation FLUID_LAYER = layer("vacuum_collector_fluid_connector");
	private static final ResourceLocation ITEM_TEXTURE = MobGrindworks.id("textures/tiles/vacuum_collector_item_connector.png");
	private static final ResourceLocation FLUID_TEXTURE = MobGrindworks.id("textures/tiles/vacuum_collector_fluid_connector.png");

	private final ModelPart item;
	private final ModelPart fluid;

	public CollectorRenderer(BlockEntityRendererProvider.Context context) {
		item = context.bakeLayer(ITEM_LAYER);
		fluid = context.bakeLayer(FLUID_LAYER);
	}

	private static ModelLayerLocation layer(String name) {
		return new ModelLayerLocation(MobGrindworks.id(name), "main");
	}

	/** Canonical pose points down. Half the sheet size, so 2 texels per px. */
	public static LayerDefinition createItemLayer() {
		return createLayer(duct().texOffs(0, 8).addBox(5.0F, 0.0F, 5.0F, 6.0F, 1.0F, 6.0F));
	}

	public static LayerDefinition createFluidLayer() {
		return createLayer(duct()
				.texOffs(0, 8).addBox(5.0F, 0.0F, 6.0F, 6.0F, 1.0F, 4.0F)
				.texOffs(12, 0).addBox(6.0F, 0.0F, 5.0F, 4.0F, 1.0F, 1.0F)
				.texOffs(12, 0).addBox(6.0F, 0.0F, 10.0F, 4.0F, 1.0F, 1.0F));
	}

	private static CubeListBuilder duct() {
		return CubeListBuilder.create().texOffs(0, 0).addBox(6.5F, 1.0F, 6.5F, 3.0F, 5.0F, 3.0F);
	}

	private static LayerDefinition createLayer(CubeListBuilder cubes) {
		MeshDefinition mesh = new MeshDefinition();
		mesh.getRoot().addOrReplaceChild("connector", cubes, PartPose.ZERO);
		return LayerDefinition.create(mesh, 32, 16);
	}

	@Override
	public void render(VacuumCollectorBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		for (Direction side : Direction.values()) {
			SideMode mode = entity.sideMode(side);

			if (mode != SideMode.ITEM && mode != SideMode.FLUID) {
				continue;
			}

			boolean isItem = mode == SideMode.ITEM;
			VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(isItem ? ITEM_TEXTURE : FLUID_TEXTURE));
			pose.pushPose();
			pose.translate(0.5F, 0.5F, 0.5F);
			// getRotation() turns up onto the side; the half turn first brings down to up.
			pose.mulPose(side.getRotation());
			pose.mulPose(Axis.XP.rotationDegrees(180.0F));
			pose.translate(-0.5F, -0.5F, -0.5F);
			(isItem ? item : fluid).render(pose, consumer, light, overlay);
			pose.popPose();
		}

		if (entity.showArea()) {
			FanAreaRenderer.renderBox(entity.collectionArea(), entity.getBlockPos(), 1.0F, 1.0F, 0.0F, pose, buffers);
		}
	}

	@Override
	public boolean shouldRenderOffScreen(VacuumCollectorBlockEntity entity) {
		return entity.showArea();
	}
}
