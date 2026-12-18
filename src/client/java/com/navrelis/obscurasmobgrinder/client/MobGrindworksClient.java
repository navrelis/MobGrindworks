package com.navrelis.obscurasmobgrinder.client;

import com.navrelis.obscurasmobgrinder.client.particle.XpSparkleParticle;
import com.navrelis.obscurasmobgrinder.client.render.CollectorRenderer;
import com.navrelis.obscurasmobgrinder.client.render.FanAreaRenderer;
import com.navrelis.obscurasmobgrinder.client.render.GrindwheelItemRenderer;
import com.navrelis.obscurasmobgrinder.client.render.GrindwheelRenderer;
import com.navrelis.obscurasmobgrinder.client.render.TankItemRenderer;
import com.navrelis.obscurasmobgrinder.client.render.TankRenderer;
import com.navrelis.obscurasmobgrinder.client.screen.BottlerScreen;
import com.navrelis.obscurasmobgrinder.client.screen.CollectorScreen;
import com.navrelis.obscurasmobgrinder.client.screen.FanScreen;
import com.navrelis.obscurasmobgrinder.client.screen.GrindwheelScreen;
import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import com.navrelis.obscurasmobgrinder.network.ConfigSyncPayload;
import com.navrelis.obscurasmobgrinder.network.SparklePayload;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksEffects;
import com.navrelis.obscurasmobgrinder.registry.GrindworksFluids;
import com.navrelis.obscurasmobgrinder.registry.GrindworksMenus;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.blockrenderlayer.v1.BlockRenderLayerMap;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.particle.v1.ParticleFactoryRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.FluidRenderHandlerRegistry;
import net.fabricmc.fabric.api.client.render.fluid.v1.SimpleFluidRenderHandler;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.minecraft.core.BlockPos;

public class MobGrindworksClient implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		BlockEntityRenderers.register(GrindworksBlockEntities.MOB_GRINDWHEEL, GrindwheelRenderer::new);
		BlockEntityRenderers.register(GrindworksBlockEntities.MOB_FAN, FanAreaRenderer::new);
		BlockEntityRenderers.register(GrindworksBlockEntities.VACUUM_COLLECTOR, CollectorRenderer::new);
		BlockEntityRenderers.register(GrindworksBlockEntities.SMALL_TANK, TankRenderer::new);
		BlockEntityRenderers.register(GrindworksBlockEntities.LARGE_TANK, TankRenderer::new);
		BlockEntityRenderers.register(GrindworksBlockEntities.XP_DRAIN_TANK, TankRenderer::new);
		EntityModelLayerRegistry.registerModelLayer(GrindwheelRenderer.LAYER, GrindwheelRenderer::createLayer);
		EntityModelLayerRegistry.registerModelLayer(CollectorRenderer.ITEM_LAYER, CollectorRenderer::createItemLayer);
		EntityModelLayerRegistry.registerModelLayer(CollectorRenderer.FLUID_LAYER, CollectorRenderer::createFluidLayer);
		GrindwheelItemRenderer.register();
		TankItemRenderer.register();

		MenuScreens.register(GrindworksMenus.MOB_GRINDWHEEL, GrindwheelScreen::new);
		MenuScreens.register(GrindworksMenus.MOB_FAN, FanScreen::new);
		MenuScreens.register(GrindworksMenus.VACUUM_COLLECTOR, CollectorScreen::new);
		MenuScreens.register(GrindworksMenus.XP_BOTTLER, BottlerScreen::new);

		var texture = MobGrindworks.id("block/xp_fluid");
		FluidRenderHandlerRegistry.INSTANCE.register(GrindworksFluids.XP_FLUID, GrindworksFluids.FLOWING_XP_FLUID,
				new SimpleFluidRenderHandler(texture, texture));
		BlockRenderLayerMap.INSTANCE.putFluids(RenderType.translucent(),
				GrindworksFluids.XP_FLUID, GrindworksFluids.FLOWING_XP_FLUID);
		BlockRenderLayerMap.INSTANCE.putBlock(GrindworksBlocks.XP_FLUID, RenderType.translucent());
		BlockRenderLayerMap.INSTANCE.putBlocks(RenderType.cutout(), GrindworksBlocks.IRON_SPIKES, GrindworksBlocks.XP_TAP,
				GrindworksBlocks.XP_BOTTLER,
				GrindworksBlocks.VACUUM_COLLECTOR, GrindworksBlocks.SMALL_TANK, GrindworksBlocks.LARGE_TANK,
				GrindworksBlocks.XP_DRAIN_TANK, GrindworksBlocks.MOB_FAN, GrindworksBlocks.ENTITY_CONVEYOR_BELT);

		ParticleFactoryRegistry.getInstance().register(GrindworksEffects.XP_SPARKLE, XpSparkleParticle.Provider::new);

		ClientPlayNetworking.registerGlobalReceiver(SparklePayload.TYPE, (payload, context) -> {
			BlockPos pos = payload.pos();
			context.player().level().addParticle(GrindworksEffects.XP_SPARKLE,
					pos.getX() + 0.5, pos.getY() + 0.125, pos.getZ() + 0.5, 0.0, 0.0, 0.0);
		});
		ClientPlayNetworking.registerGlobalReceiver(ConfigSyncPayload.TYPE, (payload, context) ->
				ServerConfig.applyRemote(payload.grindwheelMaxUpgrades(), payload.fanBlowsThroughOpenBlocks()));
		ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> ServerConfig.clearRemote());
	}
}
