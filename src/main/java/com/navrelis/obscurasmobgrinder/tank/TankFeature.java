package com.navrelis.obscurasmobgrinder.tank;

import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;

/** Events of this feature, registered once from the main entry. */
public final class TankFeature {
	private TankFeature() {
	}

	public static void init() {
		FluidStorage.SIDED.registerForBlockEntities((tank, side) -> ((FluidTankBlockEntity) tank).storage(),
				GrindworksBlockEntities.SMALL_TANK, GrindworksBlockEntities.LARGE_TANK, GrindworksBlockEntities.XP_DRAIN_TANK);
	}
}
