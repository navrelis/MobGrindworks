package com.navrelis.obscurasmobgrinder.registry;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.xp.XpFluid;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributeHandler;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariantAttributes;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FlowingFluid;

import java.util.Optional;

/** Must be initialised before {@link GrindworksBlocks}: the fluid block asks its fluid for states. */
public final class GrindworksFluids {
	private GrindworksFluids() {
	}

	public static final FlowingFluid XP_FLUID = register("xp_fluid", new XpFluid.Source());
	public static final FlowingFluid FLOWING_XP_FLUID = register("flowing_xp_fluid", new XpFluid.Flowing());

	private static final FluidVariantAttributeHandler ATTRIBUTES = new FluidVariantAttributeHandler() {
		@Override
		public Component getName(FluidVariant variant) {
			return Component.translatable("obscuras_mob_grinder.xp_fluid");
		}

		@Override
		public Optional<SoundEvent> getFillSound(FluidVariant variant) {
			return Optional.of(SoundEvents.PLAYER_LEVELUP);
		}

		@Override
		public Optional<SoundEvent> getEmptySound(FluidVariant variant) {
			return Optional.of(SoundEvents.EXPERIENCE_ORB_PICKUP);
		}

		@Override
		public int getLuminance(FluidVariant variant) {
			return 10;
		}

		@Override
		public int getTemperature(FluidVariant variant) {
			return 300;
		}

		@Override
		public int getViscosity(FluidVariant variant, Level level) {
			return 1500;
		}
	};

	private static FlowingFluid register(String name, FlowingFluid fluid) {
		return Registry.register(BuiltInRegistries.FLUID, MobGrindworks.id(name), fluid);
	}

	public static void init() {
		FluidVariantAttributes.register(XP_FLUID, ATTRIBUTES);
		FluidVariantAttributes.register(FLOWING_XP_FLUID, ATTRIBUTES);
	}
}
