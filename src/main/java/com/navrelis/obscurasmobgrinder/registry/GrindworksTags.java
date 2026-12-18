package com.navrelis.obscurasmobgrinder.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.material.Fluid;

public final class GrindworksTags {
	private GrindworksTags() {
	}

	public static final TagKey<Fluid> EXPERIENCE = common("experience");
	public static final TagKey<Fluid> XPJUICE = common("xpjuice");

	private static TagKey<Fluid> common(String path) {
		return TagKey.create(Registries.FLUID, ResourceLocation.fromNamespaceAndPath("c", path));
	}
}
