package com.navrelis.obscurasmobgrinder.xp;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;

public final class XpConstants {
	private XpConstants() {
	}

	public static final long MB = FluidConstants.BUCKET / 1000L;

	public static final long DROPLETS_PER_XP = 20L * MB;

	public static final long BOTTLE_COST = 200L * MB;

	public static final long TANK_CAPACITY = 32L * FluidConstants.BUCKET;

	public static final long LARGE_TANK_CAPACITY = 1024L * FluidConstants.BUCKET;

	public static long toMillibuckets(long droplets) {
		return droplets / MB;
	}
}
