package com.navrelis.obscurasmobgrinder;

import com.navrelis.obscurasmobgrinder.belt.BeltFeature;
import com.navrelis.obscurasmobgrinder.bottler.BottlerFeature;
import com.navrelis.obscurasmobgrinder.collector.CollectorFeature;
import com.navrelis.obscurasmobgrinder.fan.FanFeature;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelFeature;
import com.navrelis.obscurasmobgrinder.network.GrindworksNetwork;
import com.navrelis.obscurasmobgrinder.registry.*;
import com.navrelis.obscurasmobgrinder.spikes.SpikesFeature;
import com.navrelis.obscurasmobgrinder.tank.TankFeature;
import com.navrelis.obscurasmobgrinder.xp.XpFeature;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MobGrindworks implements ModInitializer {
	public static final String MOD_ID = "obscuras_mob_grinder";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static ResourceLocation id(String path) {
		return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		// Fluids before blocks (the fluid block needs them), blocks before items.
		GrindworksComponents.init();
		GrindworksFluids.init();
		GrindworksBlocks.init();
		GrindworksItems.init();
		GrindworksBlockEntities.init();
		GrindworksMenus.init();
		GrindworksEffects.init();
		GrindworksRecipes.init();
		GrindworksTab.init();
		GrindworksNetwork.init();

		GrindwheelFeature.init();
		FanFeature.init();
		CollectorFeature.init();
		BeltFeature.init();
		SpikesFeature.init();
		TankFeature.init();
		XpFeature.init();
		BottlerFeature.init();
	}
}
