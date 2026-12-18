package com.navrelis.obscurasmobgrinder.grindwheel;

import net.minecraft.server.level.ServerLevel;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import com.navrelis.obscurasmobgrinder.registry.GrindworksRecipes;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ResolvableProfile;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;

public final class HeadDrops {
	private HeadDrops() {
	}

	/** Called by the loot mixin after a living entity's normal death loot. */
	public static void onDeathLoot(LivingEntity entity, ServerLevel level, DamageSource source, boolean dropsLoot) {
		if (!dropsLoot || entity.isBaby() || entity.getHealth() > 0
				|| !level.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)
				|| !(source.getEntity() instanceof GrindwheelFakePlayer killer)) {
			return;
		}

		ItemStack blade = killer.getMainHandItem();

		if (!blade.is(GrindworksItems.GRINDWHEEL_BLADE)
				|| level.random.nextInt(10) >= blade.getOrDefault(GrindworksComponents.BEHEADING_LEVEL, 0)) {
			return;
		}

		ItemStack head = headOf(entity, level);

		if (!head.isEmpty()) {
			entity.spawnAtLocation(head);
		}
	}

	/** Read from the recipes on every drop, so datapack reloads need no cache handling. */
	private static ItemStack headOf(LivingEntity entity, ServerLevel level) {
		for (RecipeHolder<HeadDropRecipe> recipe : level.getRecipeManager().getAllRecipesFor(GrindworksRecipes.HEAD_DROP)) {
			if (recipe.value().entity() == entity.getType()) {
				return recipe.value().result().copy();
			}
		}

		if (entity instanceof Player player) {
			ItemStack head = new ItemStack(Items.PLAYER_HEAD);
			head.set(DataComponents.PROFILE, new ResolvableProfile(player.getGameProfile()));
			return head;
		}

		return ItemStack.EMPTY;
	}
}
