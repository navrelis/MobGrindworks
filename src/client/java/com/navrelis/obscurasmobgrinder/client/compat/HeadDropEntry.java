package com.navrelis.obscurasmobgrinder.client.compat;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.grindwheel.HeadDropRecipe;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import com.navrelis.obscurasmobgrinder.registry.GrindworksRecipes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.List;

/** What JEI, EMI and REI show for one head_drop recipe. */
record HeadDropEntry(ResourceLocation id, Component mobName, ItemStack egg, ItemStack upgrade, ItemStack head) {
	static final ResourceLocation CATEGORY = MobGrindworks.id("head_drop");
	static final Component TITLE = Component.translatable("compat.obscuras_mob_grinder.head_drop");
	/** One random int of 10 against the number of upgrades, see HeadDrops. */
	static final Component CHANCE = Component.translatable("compat.obscuras_mob_grinder.head_drop.chance");

	// Layout shared by the three viewers.
	static final int WIDTH = 150;
	static final int HEIGHT = 30;
	static final int EGG_X = 1;
	static final int UPGRADE_X = 76;
	static final int ARROW_X = 97;
	static final int HEAD_X = 129;
	static final int SLOT_Y = 1;
	static final int NAME_Y = 5;
	static final int CHANCE_Y = 21;
	static final int TEXT_COLOR = 0xFF404040;

	static List<HeadDropEntry> all(RecipeManager recipes) {
		return recipes.getAllRecipesFor(GrindworksRecipes.HEAD_DROP).stream().map(HeadDropEntry::of).toList();
	}

	private static HeadDropEntry of(RecipeHolder<HeadDropRecipe> holder) {
		SpawnEggItem egg = SpawnEggItem.byId(holder.value().entity());
		return new HeadDropEntry(holder.id(), holder.value().entity().getDescription(),
				egg == null ? ItemStack.EMPTY : new ItemStack(egg),
				new ItemStack(GrindworksItems.GRINDWHEEL_BEHEADING_UPGRADE), holder.value().result().copy());
	}
}
