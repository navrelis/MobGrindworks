package com.navrelis.obscurasmobgrinder.registry;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorBlockEntity;
import com.navrelis.obscurasmobgrinder.fan.MobFanBlockEntity;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelBlockEntity;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlockEntity;
import com.navrelis.obscurasmobgrinder.bottler.XpBottlerBlockEntity;
import com.navrelis.obscurasmobgrinder.xp.XpTapBlockEntity;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

public final class GrindworksBlockEntities {
	private GrindworksBlockEntities() {
	}

	public static final BlockEntityType<GrindwheelBlockEntity> MOB_GRINDWHEEL =
			register("mob_grindwheel", GrindwheelBlockEntity::new, GrindworksBlocks.MOB_GRINDWHEEL);
	public static final BlockEntityType<MobFanBlockEntity> MOB_FAN =
			register("mob_fan", MobFanBlockEntity::new, GrindworksBlocks.MOB_FAN);
	public static final BlockEntityType<VacuumCollectorBlockEntity> VACUUM_COLLECTOR =
			register("vacuum_collector", VacuumCollectorBlockEntity::new, GrindworksBlocks.VACUUM_COLLECTOR);
	public static final BlockEntityType<FluidTankBlockEntity> SMALL_TANK =
			register("small_tank", FluidTankBlockEntity::small, GrindworksBlocks.SMALL_TANK);
	public static final BlockEntityType<FluidTankBlockEntity> XP_DRAIN_TANK =
			register("xp_drain_tank", FluidTankBlockEntity::drain, GrindworksBlocks.XP_DRAIN_TANK);
	public static final BlockEntityType<FluidTankBlockEntity> LARGE_TANK =
			register("large_tank", FluidTankBlockEntity::large, GrindworksBlocks.LARGE_TANK);
	public static final BlockEntityType<XpTapBlockEntity> XP_TAP =
			register("xp_tap", XpTapBlockEntity::new, GrindworksBlocks.XP_TAP);
	public static final BlockEntityType<XpBottlerBlockEntity> XP_BOTTLER =
			register("xp_bottler", XpBottlerBlockEntity::new, GrindworksBlocks.XP_BOTTLER);

	private static <T extends BlockEntity> BlockEntityType<T> register(String name,
			BlockEntityType.BlockEntitySupplier<T> factory, Block block) {
		return Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, MobGrindworks.id(name),
				BlockEntityType.Builder.of(factory, block).build(null));
	}

	public static void init() {
	}
}
