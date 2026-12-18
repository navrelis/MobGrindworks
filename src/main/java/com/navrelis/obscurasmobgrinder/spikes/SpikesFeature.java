package com.navrelis.obscurasmobgrinder.spikes;

/** Events of this feature, registered once from the main entry. */
public final class SpikesFeature {
	private SpikesFeature() {
	}

	public static void init() {
		SpikesXpDropHandler.register();
	}
}
