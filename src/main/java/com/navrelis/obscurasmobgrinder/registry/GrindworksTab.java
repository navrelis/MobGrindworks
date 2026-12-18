package com.navrelis.obscurasmobgrinder.registry;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;

import static com.navrelis.obscurasmobgrinder.registry.GrindworksItems.*;

public final class GrindworksTab {
	private GrindworksTab() {
	}

	/** Everything but the hidden Grindwheel Blade, in display order. */
	private static final List<Item> ENTRIES = List.of(
			MOB_FAN, MOB_GRINDWHEEL, IRON_SPIKES, VACUUM_COLLECTOR, SMALL_TANK, XP_DRAIN_TANK, LARGE_TANK, XP_TAP, XP_BOTTLER,
			ENTITY_CONVEYOR_BELT, ELEVATOR_BELT, FAN_HEIGHT_UPGRADE, FAN_WIDTH_UPGRADE, FAN_RANGE_UPGRADE,
			GRINDWHEEL_FIRE_ASPECT_UPGRADE, GRINDWHEEL_SMITE_UPGRADE, GRINDWHEEL_ARTHROPODS_UPGRADE,
			GRINDWHEEL_BEHEADING_UPGRADE, GRINDWHEEL_LOOTING_UPGRADE, GRINDWHEEL_SHARPNESS_UPGRADE,
			COLLECTOR_RANGE_UPGRADE, XP_FLUID_BUCKET);

	public static final CreativeModeTab TAB = Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB,
			MobGrindworks.id("tab"), FabricItemGroup.builder()
					.title(Component.translatable("itemGroup.obscuras_mob_grinder"))
					.icon(() -> new ItemStack(MOB_GRINDWHEEL))
					.displayItems((parameters, output) -> ENTRIES.forEach(output::accept))
					.build());

	public static void init() {
	}
}
