package com.navrelis.obscurasmobgrinder.gametest;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.registry.GrindworksFluids;
import com.navrelis.obscurasmobgrinder.tank.TankContents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;

import java.util.List;

public class RecipeTests implements FabricGameTest {
	private static final List<String> SHAPED = List.of("mob_fan", "mob_grindwheel", "iron_spikes", "entity_conveyor_belt",
			"vacuum_collector", "small_tank", "xp_drain_tank", "large_tank", "xp_tap", "xp_bottler", "fan_width_upgrade",
			"fan_height_upgrade", "fan_range_upgrade", "collector_range_upgrade", "grindwheel_sharpness_upgrade",
			"grindwheel_looting_upgrade", "grindwheel_fire_aspect_upgrade", "grindwheel_smite_upgrade",
			"grindwheel_arthropods_upgrade", "grindwheel_beheading_upgrade");
	/** Recipe, its only ingredient and its result. */
	private static final String[][] CONVERSIONS = {
			{"elevator_belt", "entity_conveyor_belt", "elevator_belt"},
			{"entity_conveyor_belt_from_elevator_belt", "elevator_belt", "entity_conveyor_belt"}};
	private static final List<String> RESETS = List.of("small_tank", "large_tank", "xp_drain_tank");

	/** The grid of each shaped recipe matches that recipe alone, among vanilla's and ours. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void shapedRecipesCraftTheirResult(GameTestHelper helper) {
		for (String name : SHAPED) {
			ShapedRecipe recipe = (ShapedRecipe) recipe(helper, name).value();
			List<ItemStack> grid = recipe.getIngredients().stream()
					.map(ingredient -> ingredient.isEmpty() ? ItemStack.EMPTY : ingredient.getItems()[0].copy())
					.toList();
			ItemStack result = onlyResult(helper, name, CraftingInput.of(recipe.getWidth(), recipe.getHeight(), grid));
			int count = name.equals("entity_conveyor_belt") ? 6 : 1;

			helper.assertTrue(BuiltInRegistries.ITEM.getKey(result.getItem()).equals(MobGrindworks.id(name))
					&& result.getCount() == count, name + " crafts " + result);
			helper.assertTrue(helper.getLevel().getServer().getAdvancements()
					.get(MobGrindworks.id("recipe/" + name)) != null, name + " has no unlock advancement");
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void beltsConvertIntoEachOther(GameTestHelper helper) {
		for (String[] conversion : CONVERSIONS) {
			String name = conversion[0];
			recipe(helper, name);
			ItemStack input = new ItemStack(BuiltInRegistries.ITEM.get(MobGrindworks.id(conversion[1])));
			ItemStack result = onlyResult(helper, name, CraftingInput.of(1, 1, List.of(input)));

			helper.assertTrue(BuiltInRegistries.ITEM.getKey(result.getItem()).equals(MobGrindworks.id(conversion[2]))
					&& result.getCount() == 1, name + " crafts " + result);
			helper.assertTrue(helper.getLevel().getServer().getAdvancements()
					.get(MobGrindworks.id("recipe/" + name)) != null, name + " has no unlock advancement");
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void resetEmptiesAFilledTank(GameTestHelper helper) {
		for (String name : RESETS) {
			ItemStack filled = new ItemStack(BuiltInRegistries.ITEM.get(MobGrindworks.id(name)));
			filled.set(GrindworksComponents.TANK_CONTENTS,
					new TankContents(FluidVariant.of(GrindworksFluids.XP_FLUID), 81000));
			recipe(helper, name + "_reset");
			ItemStack result = onlyResult(helper, name, CraftingInput.of(1, 1, List.of(filled)));

			helper.assertTrue(result.is(filled.getItem()) && result.getCount() == 1
					&& !result.has(GrindworksComponents.TANK_CONTENTS), name + " reset gives " + result);
			helper.assertTrue(helper.getLevel().getServer().getAdvancements()
					.get(MobGrindworks.id("recipe/" + name + "_reset")) != null, name + " reset has no advancement");
		}

		helper.succeed();
	}

	private static RecipeHolder<?> recipe(GameTestHelper helper, String name) {
		var recipe = helper.getLevel().getRecipeManager().byKey(MobGrindworks.id(name));
		helper.assertTrue(recipe.isPresent(), "recipe not loaded: " + name);
		return recipe.orElseThrow();
	}

	private static ItemStack onlyResult(GameTestHelper helper, String name, CraftingInput input) {
		List<RecipeHolder<CraftingRecipe>> matches =
				helper.getLevel().getRecipeManager().getRecipesFor(RecipeType.CRAFTING, input, helper.getLevel());
		helper.assertTrue(matches.size() == 1,
				name + " grid matches " + matches.stream().map(RecipeHolder::id).toList());
		return matches.getFirst().value().assemble(input, helper.getLevel().registryAccess());
	}
}
