package com.navrelis.obscurasmobgrinder.client.compat;

import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableStatic;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

public class GrindworksJeiPlugin implements IModPlugin {
	private static final RecipeType<HeadDropEntry> TYPE =
			new RecipeType<>(HeadDropEntry.CATEGORY, HeadDropEntry.class);

	@Override
	public ResourceLocation getPluginUid() {
		return HeadDropEntry.CATEGORY;
	}

	@Override
	public void registerCategories(IRecipeCategoryRegistration registration) {
		registration.addRecipeCategories(new Category(registration.getJeiHelpers().getGuiHelper()));
	}

	@Override
	public void registerRecipes(IRecipeRegistration registration) {
		registration.addRecipes(TYPE, HeadDropEntry.all(Minecraft.getInstance().level.getRecipeManager()));
	}

	@Override
	public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
		registration.addRecipeCatalyst(new ItemStack(GrindworksItems.MOB_GRINDWHEEL), TYPE);
	}

	private static class Category implements IRecipeCategory<HeadDropEntry> {
		private final IDrawable icon;
		private final IDrawableStatic arrow;

		Category(IGuiHelper gui) {
			icon = gui.createDrawableItemStack(new ItemStack(GrindworksItems.MOB_GRINDWHEEL));
			arrow = gui.getRecipeArrow();
		}

		@Override
		public RecipeType<HeadDropEntry> getRecipeType() {
			return TYPE;
		}

		@Override
		public Component getTitle() {
			return HeadDropEntry.TITLE;
		}

		@Override
		public IDrawable getIcon() {
			return icon;
		}

		@Override
		public int getWidth() {
			return HeadDropEntry.WIDTH;
		}

		@Override
		public int getHeight() {
			return HeadDropEntry.HEIGHT;
		}

		@Override
		public ResourceLocation getRegistryName(HeadDropEntry entry) {
			return entry.id();
		}

		@Override
		public void setRecipe(IRecipeLayoutBuilder builder, HeadDropEntry entry, IFocusGroup focuses) {
			if (!entry.egg().isEmpty()) {
				builder.addSlot(RecipeIngredientRole.INPUT, HeadDropEntry.EGG_X, HeadDropEntry.SLOT_Y)
						.setStandardSlotBackground().addItemStack(entry.egg());
			}

			builder.addSlot(RecipeIngredientRole.CATALYST, HeadDropEntry.UPGRADE_X, HeadDropEntry.SLOT_Y)
					.setStandardSlotBackground().addItemStack(entry.upgrade());
			builder.addSlot(RecipeIngredientRole.OUTPUT, HeadDropEntry.HEAD_X, HeadDropEntry.SLOT_Y)
					.setStandardSlotBackground().addItemStack(entry.head());
		}

		@Override
		public void draw(HeadDropEntry entry, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
			var font = Minecraft.getInstance().font;

			if (entry.egg().isEmpty()) {
				graphics.drawString(font, entry.mobName(), HeadDropEntry.EGG_X, HeadDropEntry.NAME_Y,
						HeadDropEntry.TEXT_COLOR, false);
			}

			arrow.draw(graphics, HeadDropEntry.ARROW_X, HeadDropEntry.SLOT_Y);
			graphics.drawString(font, HeadDropEntry.CHANCE, HeadDropEntry.EGG_X, HeadDropEntry.CHANCE_Y,
					HeadDropEntry.TEXT_COLOR, false);
		}
	}
}
