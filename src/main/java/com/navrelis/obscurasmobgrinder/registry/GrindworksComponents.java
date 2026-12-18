package com.navrelis.obscurasmobgrinder.registry;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.tank.TankContents;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.util.ExtraCodecs;

public final class GrindworksComponents {
	private GrindworksComponents() {
	}

	public static final DataComponentType<TankContents> TANK_CONTENTS = register("tank_contents",
			DataComponentType.<TankContents>builder().persistent(TankContents.CODEC).networkSynchronized(TankContents.STREAM_CODEC).build());

	public static final DataComponentType<Integer> BEHEADING_LEVEL = register("beheading_level",
			DataComponentType.<Integer>builder().persistent(ExtraCodecs.NON_NEGATIVE_INT).networkSynchronized(ByteBufCodecs.VAR_INT).build());

	private static <T> DataComponentType<T> register(String name, DataComponentType<T> type) {
		return Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, MobGrindworks.id(name), type);
	}

	public static void init() {
	}
}
