package com.navrelis.obscurasmobgrinder.grindwheel;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;

/** Events of this feature, registered once from the main entry. */
public final class GrindwheelFeature {
	private GrindwheelFeature() {
	}

	public static void init() {
		ServerWorldEvents.UNLOAD.register((server, level) -> GrindwheelFakePlayer.release(level));
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> GrindwheelFakePlayer.releaseAll());
	}
}
