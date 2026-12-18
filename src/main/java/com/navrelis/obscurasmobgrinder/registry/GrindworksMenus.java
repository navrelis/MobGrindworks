package com.navrelis.obscurasmobgrinder.registry;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.bottler.XpBottlerMenu;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorMenu;
import com.navrelis.obscurasmobgrinder.fan.MobFanMenu;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelMenu;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;

public final class GrindworksMenus {
	private GrindworksMenus() {
	}

	public static final MenuType<GrindwheelMenu> MOB_GRINDWHEEL =
			register("mob_grindwheel", new ExtendedScreenHandlerType<>(GrindwheelMenu::new, BlockPos.STREAM_CODEC));
	public static final MenuType<MobFanMenu> MOB_FAN =
			register("mob_fan", new ExtendedScreenHandlerType<>(MobFanMenu::new, BlockPos.STREAM_CODEC));
	public static final MenuType<VacuumCollectorMenu> VACUUM_COLLECTOR =
			register("vacuum_collector", new ExtendedScreenHandlerType<>(VacuumCollectorMenu::new, BlockPos.STREAM_CODEC));

	public static final MenuType<XpBottlerMenu> XP_BOTTLER =
			register("xp_bottler", new ExtendedScreenHandlerType<>(XpBottlerMenu::new, BlockPos.STREAM_CODEC));

	private static <T extends AbstractContainerMenu> MenuType<T> register(String name, MenuType<T> type) {
		return Registry.register(BuiltInRegistries.MENU, MobGrindworks.id(name), type);
	}

	public static void init() {
	}
}
