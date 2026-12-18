package com.navrelis.obscurasmobgrinder.collector;

/** What a side of the Vacuum Collector outputs. The ids are saved; never renumber them. */
public enum SideMode {
	NONE(0),
	ITEM(1),
	FLUID(2);

	private final byte id;

	SideMode(int id) {
		this.id = (byte) id;
	}

	public byte id() {
		return id;
	}

	/** Unknown ids read as {@link #NONE}. */
	public static SideMode byId(int id) {
		return id == ITEM.id ? ITEM : id == FLUID.id ? FLUID : NONE;
	}

	public SideMode next() {
		return byId((id + 1) % 3);
	}
}
