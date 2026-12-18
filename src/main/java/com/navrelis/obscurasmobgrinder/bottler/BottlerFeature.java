package com.navrelis.obscurasmobgrinder.bottler;

import com.navrelis.obscurasmobgrinder.registry.GrindworksBlockEntities;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.storage.base.FilteringStorage;

/** Events of this feature, registered once from the main entry. */
public final class BottlerFeature {
	private BottlerFeature() {
	}

	public static void init() {
		// Insert only, so that no tap or other bottler can drain it.
		FluidStorage.SIDED.registerForBlockEntity((bottler, side) -> FilteringStorage.insertOnlyOf(bottler.tank()),
				GrindworksBlockEntities.XP_BOTTLER);
	}
}
