package com.navrelis.obscurasmobgrinder.registry;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.belt.ElevatorBeltBlock;
import com.navrelis.obscurasmobgrinder.belt.EntityConveyorBeltBlock;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorBlock;
import com.navrelis.obscurasmobgrinder.fan.MobFanBlock;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelBlock;
import com.navrelis.obscurasmobgrinder.spikes.IronSpikesBlock;
import com.navrelis.obscurasmobgrinder.tank.DrainTankBlock;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlock;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import com.navrelis.obscurasmobgrinder.xp.XpFluidBlock;
import com.navrelis.obscurasmobgrinder.bottler.XpBottlerBlock;
import com.navrelis.obscurasmobgrinder.xp.XpTapBlock;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;

public final class GrindworksBlocks {
	private GrindworksBlocks() {
	}

	public static final Block MOB_GRINDWHEEL = register("mob_grindwheel", new GrindwheelBlock(machine(10.0F).noOcclusion()));
	public static final Block MOB_FAN = register("mob_fan", new MobFanBlock(machine(10.0F)));
	public static final Block VACUUM_COLLECTOR = register("vacuum_collector", new VacuumCollectorBlock(
			machine(10.0F).mapColor(MapColor.COLOR_BLACK).forceSolidOn().noOcclusion()));
	public static final Block IRON_SPIKES = register("iron_spikes", new IronSpikesBlock(machine(5.0F).noOcclusion()));
	public static final Block ENTITY_CONVEYOR_BELT = register("entity_conveyor_belt", new EntityConveyorBeltBlock(
			machine(0.5F).sound(SoundType.STONE).isValidSpawn((state, level, pos, type) -> true)));
	public static final Block ELEVATOR_BELT = register("elevator_belt", new ElevatorBeltBlock(
			machine(0.5F).sound(SoundType.STONE).isValidSpawn((state, level, pos, type) -> true)));
	public static final FluidTankBlock SMALL_TANK = register("small_tank",
			new FluidTankBlock(tank(SoundType.GLASS), XpConstants.TANK_CAPACITY));
	public static final FluidTankBlock LARGE_TANK = register("large_tank",
			new FluidTankBlock(tank(SoundType.METAL), XpConstants.LARGE_TANK_CAPACITY));
	public static final FluidTankBlock XP_DRAIN_TANK = register("xp_drain_tank",
			new DrainTankBlock(tank(SoundType.GLASS), XpConstants.TANK_CAPACITY));
	public static final Block XP_TAP = register("xp_tap", new XpTapBlock(
			BlockBehaviour.Properties.of().strength(1.0F, 2000.0F).sound(SoundType.METAL).forceSolidOn().noOcclusion()));
	public static final Block XP_BOTTLER = register("xp_bottler", new XpBottlerBlock(tank(SoundType.METAL)));
	public static final Block XP_FLUID = register("xp_fluid", new XpFluidBlock(GrindworksFluids.XP_FLUID,
			BlockBehaviour.Properties.of().replaceable().noCollission().strength(100.0F).pushReaction(PushReaction.DESTROY)
					.noLootTable().liquid().sound(SoundType.EMPTY)));

	private static BlockBehaviour.Properties machine(float hardness) {
		return BlockBehaviour.Properties.of().strength(hardness, 2000.0F).sound(SoundType.METAL).mapColor(MapColor.COLOR_GRAY);
	}

	private static BlockBehaviour.Properties tank(SoundType sound) {
		return machine(1.0F).sound(sound).noOcclusion();
	}

	private static <T extends Block> T register(String name, T block) {
		return Registry.register(BuiltInRegistries.BLOCK, MobGrindworks.id(name), block);
	}

	public static void init() {
	}
}
