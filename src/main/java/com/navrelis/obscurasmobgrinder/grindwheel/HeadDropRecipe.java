package com.navrelis.obscurasmobgrinder.grindwheel;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.navrelis.obscurasmobgrinder.registry.GrindworksRecipes;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Which head an entity type gives. Not craftable. */
public record HeadDropRecipe(EntityType<?> entity, ItemStack result) implements Recipe<SingleRecipeInput> {
	@Override
	public boolean matches(SingleRecipeInput input, Level level) {
		return false;
	}

	@Override
	public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
		return result.copy();
	}

	@Override
	public boolean canCraftInDimensions(int width, int height) {
		return false;
	}

	@Override
	public ItemStack getResultItem(HolderLookup.Provider registries) {
		return result;
	}

	/** Keeps the recipe book from complaining about an unknown category. */
	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public RecipeSerializer<HeadDropRecipe> getSerializer() {
		return GrindworksRecipes.HEAD_DROP_SERIALIZER;
	}

	@Override
	public RecipeType<HeadDropRecipe> getType() {
		return GrindworksRecipes.HEAD_DROP;
	}

	public static final class Serializer implements RecipeSerializer<HeadDropRecipe> {
		private static final MapCodec<HeadDropRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
				BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("entity").forGetter(HeadDropRecipe::entity),
				ItemStack.STRICT_CODEC.fieldOf("result").forGetter(HeadDropRecipe::result)
		).apply(instance, HeadDropRecipe::new));

		private static final StreamCodec<RegistryFriendlyByteBuf, HeadDropRecipe> STREAM_CODEC = StreamCodec.composite(
				ByteBufCodecs.registry(Registries.ENTITY_TYPE), HeadDropRecipe::entity,
				ItemStack.STREAM_CODEC, HeadDropRecipe::result,
				HeadDropRecipe::new
		);

		@Override
		public MapCodec<HeadDropRecipe> codec() {
			return CODEC;
		}

		@Override
		public StreamCodec<RegistryFriendlyByteBuf, HeadDropRecipe> streamCodec() {
			return STREAM_CODEC;
		}
	}
}
