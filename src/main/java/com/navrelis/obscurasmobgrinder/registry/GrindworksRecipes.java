package com.navrelis.obscurasmobgrinder.registry;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.grindwheel.HeadDropRecipe;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

public final class GrindworksRecipes {
	private GrindworksRecipes() {
	}

	public static final RecipeType<HeadDropRecipe> HEAD_DROP = Registry.register(BuiltInRegistries.RECIPE_TYPE,
			MobGrindworks.id("head_drop"), new RecipeType<HeadDropRecipe>() {
				@Override
				public String toString() {
					return MobGrindworks.MOD_ID + ":head_drop";
				}
			});

	public static final RecipeSerializer<HeadDropRecipe> HEAD_DROP_SERIALIZER = Registry.register(
			BuiltInRegistries.RECIPE_SERIALIZER, MobGrindworks.id("head_drop"), new HeadDropRecipe.Serializer());

	public static void init() {
	}
}
