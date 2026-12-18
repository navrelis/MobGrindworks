package com.navrelis.obscurasmobgrinder.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelBlock;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelBlockEntity;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;

/** Draws the spinning parts; bed and posts are the block model. */
public class GrindwheelRenderer implements BlockEntityRenderer<GrindwheelBlockEntity> {
	public static final ModelLayerLocation LAYER = new ModelLayerLocation(MobGrindworks.id("mob_grindwheel_wheels"), "main");
	private static final ResourceLocation TEXTURE = MobGrindworks.id("textures/tiles/mob_grindwheel_wheels.png");
	private static final String SPIN = "spin";
	private static final float DEGREES_PER_TICK = 18.0F;
	private static final int TICKS_PER_TURN = 20;

	private final ModelPart root;

	public GrindwheelRenderer(BlockEntityRendererProvider.Context context) {
		root = context.bakeLayer(LAYER);
	}

	/** Canonical pose (shaft along X), pivot on the shaft. Half the sheet size, so 2 texels per px. */
	public static LayerDefinition createLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition spin = mesh.getRoot().addOrReplaceChild(SPIN, CubeListBuilder.create()
				.texOffs(0, 16).addBox(-6.0F, -1.0F, -1.0F, 12.0F, 2.0F, 2.0F)
				.texOffs(0, 0).addBox(-5.0F, -3.5F, -3.5F, 3.5F, 7.0F, 7.0F)
				.texOffs(0, 0).addBox(1.5F, -3.5F, -3.5F, 3.5F, 7.0F, 7.0F)
				.texOffs(44, 10).addBox(-6.0F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F)
				.texOffs(44, 10).addBox(5.0F, -1.5F, -1.5F, 1.0F, 3.0F, 3.0F)
				.texOffs(44, 0).addBox(-1.0F, -2.0F, -2.0F, 2.0F, 4.0F, 4.0F), PartPose.offset(8.0F, 8.0F, 8.0F));
		spin.addOrReplaceChild("cross", CubeListBuilder.create()
				.texOffs(22, 0).addBox(-4.75F, -3.5F, -3.5F, 3.0F, 7.0F, 7.0F)
				.texOffs(22, 0).addBox(1.75F, -3.5F, -3.5F, 3.0F, 7.0F, 7.0F), PartPose.rotation((float) Math.PI / 4.0F, 0.0F, 0.0F));
		return LayerDefinition.create(mesh, 64, 32);
	}

	@Override
	public void render(GrindwheelBlockEntity entity, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		float angle = 0.0F;

		if (entity.isRunning() && entity.getLevel() != null) {
			// Reduced before the float conversion, which would stutter in old worlds.
			angle = (entity.getLevel().getGameTime() % TICKS_PER_TURN + partialTick) * DEGREES_PER_TICK;
		}

		pose.pushPose();
		turnToFacing(pose, entity.getBlockState().getValue(GrindwheelBlock.FACING));
		renderParts(root, angle, pose, buffers, light, overlay);
		pose.popPose();
	}

	static void renderParts(ModelPart root, float degrees, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
		root.getChild(SPIN).xRot = degrees * ((float) Math.PI / 180.0F);
		VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutout(TEXTURE));
		root.render(pose, consumer, light, overlay);
	}

	/** The x/y rotations of blockstates/mob_grindwheel.json, applied the way block models apply them. */
	private static void turnToFacing(PoseStack pose, Direction facing) {
		int x = switch (facing) {
			case UP -> 0;
			case DOWN -> 180;
			default -> 90;
		};
		int y = switch (facing) {
			case SOUTH -> 180;
			case EAST -> 90;
			case WEST -> 270;
			default -> 0;
		};
		pose.translate(0.5F, 0.5F, 0.5F);
		pose.mulPose(Axis.YP.rotationDegrees(-y));
		pose.mulPose(Axis.XP.rotationDegrees(-x));
		pose.translate(-0.5F, -0.5F, -0.5F);
	}
}
