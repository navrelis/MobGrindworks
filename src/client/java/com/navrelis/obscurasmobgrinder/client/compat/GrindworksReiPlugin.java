package com.navrelis.obscurasmobgrinder.client.compat;

import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import me.shedaniel.math.Point;
import me.shedaniel.math.Rectangle;
import me.shedaniel.rei.api.client.gui.Renderer;
import me.shedaniel.rei.api.client.gui.widgets.Widget;
import me.shedaniel.rei.api.client.gui.widgets.Widgets;
import me.shedaniel.rei.api.client.plugins.REIClientPlugin;
import me.shedaniel.rei.api.client.registry.category.CategoryRegistry;
import me.shedaniel.rei.api.client.registry.display.DisplayCategory;
import me.shedaniel.rei.api.client.registry.display.DisplayRegistry;
import me.shedaniel.rei.api.client.registry.entry.EntryRegistry;
import me.shedaniel.rei.api.common.category.CategoryIdentifier;
import me.shedaniel.rei.api.common.display.Display;
import me.shedaniel.rei.api.common.entry.EntryIngredient;
import me.shedaniel.rei.api.common.util.EntryIngredients;
import me.shedaniel.rei.api.common.util.EntryStacks;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class GrindworksReiPlugin implements REIClientPlugin {
	private static final CategoryIdentifier<HeadDrop> HEAD_DROPS = CategoryIdentifier.of(HeadDropEntry.CATEGORY);
	private static final int PADDING = 5;

	@Override
	public void registerCategories(CategoryRegistry registry) {
		registry.add(new Category());
		registry.addWorkstations(HEAD_DROPS, EntryStacks.of(GrindworksItems.MOB_GRINDWHEEL));
	}

	@Override
	public void registerDisplays(DisplayRegistry registry) {
		HeadDropEntry.all(registry.getRecipeManager()).forEach(entry -> registry.add(new HeadDrop(entry)));
	}

	/** REI does not read the c:hidden_from_recipe_viewers tag that hides the blade in JEI and EMI. */
	@Override
	public void registerEntries(EntryRegistry registry) {
		registry.removeEntryIf(stack -> stack.getValue() instanceof ItemStack item
				&& item.is(GrindworksItems.GRINDWHEEL_BLADE));
	}

	private record HeadDrop(HeadDropEntry entry) implements Display {
		/** The upgrade counts as an input, so that looking up its uses finds the category. */
		@Override
		public List<EntryIngredient> getInputEntries() {
			List<EntryIngredient> inputs = new ArrayList<>();

			if (!entry.egg().isEmpty()) {
				inputs.add(EntryIngredients.of(entry.egg()));
			}

			inputs.add(EntryIngredients.of(entry.upgrade()));
			return inputs;
		}

		@Override
		public List<EntryIngredient> getOutputEntries() {
			return List.of(EntryIngredients.of(entry.head()));
		}

		@Override
		public CategoryIdentifier<?> getCategoryIdentifier() {
			return HEAD_DROPS;
		}

		@Override
		public Optional<ResourceLocation> getDisplayLocation() {
			return Optional.of(entry.id());
		}
	}

	private static class Category implements DisplayCategory<HeadDrop> {
		@Override
		public CategoryIdentifier<? extends HeadDrop> getCategoryIdentifier() {
			return HEAD_DROPS;
		}

		@Override
		public Component getTitle() {
			return HeadDropEntry.TITLE;
		}

		@Override
		public Renderer getIcon() {
			return EntryStacks.of(GrindworksItems.MOB_GRINDWHEEL);
		}

		@Override
		public int getDisplayWidth(HeadDrop display) {
			return HeadDropEntry.WIDTH + 2 * PADDING;
		}

		@Override
		public int getDisplayHeight() {
			return HeadDropEntry.HEIGHT + 2 * PADDING;
		}

		@Override
		public List<Widget> setupDisplay(HeadDrop display, Rectangle bounds) {
			HeadDropEntry entry = display.entry();
			int x = bounds.x + PADDING;
			int y = bounds.y + PADDING;
			List<Widget> widgets = new ArrayList<>();
			widgets.add(Widgets.createRecipeBase(bounds));

			if (entry.egg().isEmpty()) {
				widgets.add(text(entry.mobName(), x + HeadDropEntry.EGG_X, y + HeadDropEntry.NAME_Y));
			} else {
				widgets.add(Widgets.createSlot(new Point(x + HeadDropEntry.EGG_X, y + HeadDropEntry.SLOT_Y))
						.entries(EntryIngredients.of(entry.egg())).markInput());
			}

			widgets.add(Widgets.createSlot(new Point(x + HeadDropEntry.UPGRADE_X, y + HeadDropEntry.SLOT_Y))
					.entries(EntryIngredients.of(entry.upgrade())).markInput());
			widgets.add(Widgets.createArrow(new Point(x + HeadDropEntry.ARROW_X, y + HeadDropEntry.SLOT_Y - 1)));
			widgets.add(Widgets.createSlot(new Point(x + HeadDropEntry.HEAD_X, y + HeadDropEntry.SLOT_Y))
					.entries(EntryIngredients.of(entry.head())).markOutput());
			widgets.add(text(HeadDropEntry.CHANCE, x + HeadDropEntry.EGG_X, y + HeadDropEntry.CHANCE_Y));
			return widgets;
		}

		private static Widget text(Component text, int x, int y) {
			return Widgets.createLabel(new Point(x, y), text).leftAligned().noShadow()
					.color(HeadDropEntry.TEXT_COLOR, 0xFFBBBBBB);
		}
	}
}
