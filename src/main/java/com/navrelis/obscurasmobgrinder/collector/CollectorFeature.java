package com.navrelis.obscurasmobgrinder.collector;

import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;

/** Events of this feature, registered once from the main entry. */
public final class CollectorFeature {
	private CollectorFeature() {
	}

	public static void init() {
		FluidStorage.SIDED.registerForBlockEntity((collector, side) -> collector.tank(),
				GrindworksBlockEntities.VACUUM_COLLECTOR);
	}
}
