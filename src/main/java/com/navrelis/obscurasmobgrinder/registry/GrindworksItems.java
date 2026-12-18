package com.navrelis.obscurasmobgrinder.registry;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.bottler.XpBottlerBlockEntity;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorBlockEntity;
import com.navrelis.obscurasmobgrinder.machine.StoredFluidItem;
import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelBlade;
import com.navrelis.obscurasmobgrinder.machine.TooltipBlockItem;
import com.navrelis.obscurasmobgrinder.machine.UpgradeItem;
import com.navrelis.obscurasmobgrinder.tank.TankItem;
import com.navrelis.obscurasmobgrinder.xp.XpBucketItem;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.function.IntSupplier;

public final class GrindworksItems {
	private GrindworksItems() {
	}

	public static final Item MOB_GRINDWHEEL = block("mob_grindwheel", GrindworksBlocks.MOB_GRINDWHEEL);
	public static final Item MOB_FAN = block("mob_fan", GrindworksBlocks.MOB_FAN);
	public static final Item VACUUM_COLLECTOR = register("vacuum_collector",
			new StoredFluidItem(GrindworksBlocks.VACUUM_COLLECTOR, new Item.Properties(),
					VacuumCollectorBlockEntity.TANK_CAPACITY));
	public static final Item IRON_SPIKES = block("iron_spikes", GrindworksBlocks.IRON_SPIKES);
	public static final Item ENTITY_CONVEYOR_BELT = block("entity_conveyor_belt", GrindworksBlocks.ENTITY_CONVEYOR_BELT);
	public static final Item ELEVATOR_BELT = block("elevator_belt", GrindworksBlocks.ELEVATOR_BELT);
	public static final Item XP_TAP = block("xp_tap", GrindworksBlocks.XP_TAP);
	public static final Item XP_BOTTLER = register("xp_bottler",
			new StoredFluidItem(GrindworksBlocks.XP_BOTTLER, new Item.Properties(), XpBottlerBlockEntity.TANK_CAPACITY));

	public static final Item SMALL_TANK = register("small_tank", new TankItem(GrindworksBlocks.SMALL_TANK, new Item.Properties()));
	public static final Item LARGE_TANK = register("large_tank", new TankItem(GrindworksBlocks.LARGE_TANK, new Item.Properties()));
	public static final Item XP_DRAIN_TANK = register("xp_drain_tank", new TankItem(GrindworksBlocks.XP_DRAIN_TANK, new Item.Properties()));

	public static final Item GRINDWHEEL_SHARPNESS_UPGRADE = grindwheel("grindwheel_sharpness_upgrade");
	public static final Item GRINDWHEEL_LOOTING_UPGRADE = grindwheel("grindwheel_looting_upgrade");
	public static final Item GRINDWHEEL_FIRE_ASPECT_UPGRADE = grindwheel("grindwheel_fire_aspect_upgrade");
	public static final Item GRINDWHEEL_SMITE_UPGRADE = grindwheel("grindwheel_smite_upgrade");
	public static final Item GRINDWHEEL_ARTHROPODS_UPGRADE = grindwheel("grindwheel_arthropods_upgrade");
	public static final Item GRINDWHEEL_BEHEADING_UPGRADE = grindwheel("grindwheel_beheading_upgrade");

	public static final Item FAN_RANGE_UPGRADE = upgrade("fan_range_upgrade", () -> 10);
	public static final Item FAN_WIDTH_UPGRADE = upgrade("fan_width_upgrade", () -> 3);
	public static final Item FAN_HEIGHT_UPGRADE = upgrade("fan_height_upgrade", () -> 3);
	public static final Item COLLECTOR_RANGE_UPGRADE = upgrade("collector_range_upgrade", () -> 6);

	public static final Item GRINDWHEEL_BLADE = register("grindwheel_blade", new GrindwheelBlade());

	public static final Item XP_FLUID_BUCKET = register("xp_fluid_bucket",
			new XpBucketItem(GrindworksFluids.XP_FLUID, new Item.Properties().stacksTo(1).craftRemainder(Items.BUCKET)));

	private static Item block(String name, Block block) {
		return register(name, new TooltipBlockItem(block, new Item.Properties()));
	}

	private static Item grindwheel(String name) {
		return upgrade(name, ServerConfig::grindwheelMaxUpgrades);
	}

	private static Item upgrade(String name, IntSupplier max) {
		return register(name, new UpgradeItem(new Item.Properties(), "tooltip.obscuras_mob_grinder." + name, max));
	}

	private static Item register(String name, Item item) {
		return Registry.register(BuiltInRegistries.ITEM, MobGrindworks.id(name), item);
	}

	public static void init() {
	}
}
