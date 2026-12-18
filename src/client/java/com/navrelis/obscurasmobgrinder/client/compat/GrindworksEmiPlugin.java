package com.navrelis.obscurasmobgrinder.client.compat;

import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

import java.util.List;

@EmiEntrypoint
public class GrindworksEmiPlugin implements EmiPlugin {
	private static final EmiRecipeCategory HEAD_DROPS =
			new EmiRecipeCategory(HeadDropEntry.CATEGORY, EmiStack.of(GrindworksItems.MOB_GRINDWHEEL)) {
				@Override
				public Component getName() {
					return HeadDropEntry.TITLE;
				}
			};

	@Override
	public void register(EmiRegistry registry) {
		registry.addCategory(HEAD_DROPS);
		registry.addWorkstation(HEAD_DROPS, EmiStack.of(GrindworksItems.MOB_GRINDWHEEL));
		HeadDropEntry.all(registry.getRecipeManager()).forEach(entry -> registry.addRecipe(new Recipe(entry)));
	}

	private record Recipe(HeadDropEntry entry) implements EmiRecipe {
		@Override
		public EmiRecipeCategory getCategory() {
			return HEAD_DROPS;
		}

		@Override
		public ResourceLocation getId() {
			return entry.id();
		}

		@Override
		public List<EmiIngredient> getInputs() {
			return entry.egg().isEmpty() ? List.of() : List.of(EmiStack.of(entry.egg()));
		}

		@Override
		public List<EmiIngredient> getCatalysts() {
			return List.of(EmiStack.of(entry.upgrade()));
		}

		@Override
		public List<EmiStack> getOutputs() {
			return List.of(EmiStack.of(entry.head()));
		}

		@Override
		public boolean supportsRecipeTree() {
			return false;
		}

		@Override
		public int getDisplayWidth() {
			return HeadDropEntry.WIDTH;
		}

		@Override
		public int getDisplayHeight() {
			return HeadDropEntry.HEIGHT;
		}

		// EMI slots are positioned by their 18x18 frame, one pixel outside the item.
		@Override
		public void addWidgets(WidgetHolder widgets) {
			if (entry.egg().isEmpty()) {
				widgets.addText(entry.mobName(), HeadDropEntry.EGG_X, HeadDropEntry.NAME_Y,
						HeadDropEntry.TEXT_COLOR, false);
			} else {
				widgets.addSlot(EmiStack.of(entry.egg()), HeadDropEntry.EGG_X - 1, HeadDropEntry.SLOT_Y - 1);
			}

			widgets.addSlot(EmiStack.of(entry.upgrade()), HeadDropEntry.UPGRADE_X - 1, HeadDropEntry.SLOT_Y - 1)
					.catalyst(true);
			widgets.addTexture(EmiTexture.EMPTY_ARROW, HeadDropEntry.ARROW_X, HeadDropEntry.SLOT_Y);
			widgets.addSlot(EmiStack.of(entry.head()), HeadDropEntry.HEAD_X - 1, HeadDropEntry.SLOT_Y - 1)
					.recipeContext(this);
			widgets.addText(HeadDropEntry.CHANCE, HeadDropEntry.EGG_X, HeadDropEntry.CHANCE_Y,
					HeadDropEntry.TEXT_COLOR, false);
		}
	}
}
