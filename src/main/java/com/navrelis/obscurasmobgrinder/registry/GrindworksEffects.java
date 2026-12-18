package com.navrelis.obscurasmobgrinder.registry;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Sounds and particles. */
public final class GrindworksEffects {
	private GrindworksEffects() {
	}

	public static final SoundEvent XP_TAP_SOUND = Registry.register(BuiltInRegistries.SOUND_EVENT,
			MobGrindworks.id("xp_tap"), SoundEvent.createVariableRangeEvent(MobGrindworks.id("xp_tap")));

	public static final SimpleParticleType XP_SPARKLE = Registry.register(BuiltInRegistries.PARTICLE_TYPE,
			MobGrindworks.id("xp_fluid"), FabricParticleTypes.simple(true));

	public static void init() {
	}
}
