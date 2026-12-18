package com.navrelis.obscurasmobgrinder.gametest;

import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.bottler.XpBottlerMenu;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorMenu;
import com.navrelis.obscurasmobgrinder.fan.MobFanMenu;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelMenu;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;

public class RegistryTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void entryCounts(GameTestHelper helper) {
		count(helper, BuiltInRegistries.BLOCK, 12);
		count(helper, BuiltInRegistries.ITEM, 23);
		count(helper, BuiltInRegistries.FLUID, 2);
		count(helper, BuiltInRegistries.BLOCK_ENTITY_TYPE, 8);
		count(helper, BuiltInRegistries.MENU, 4);
		count(helper, BuiltInRegistries.PARTICLE_TYPE, 1);
		count(helper, BuiltInRegistries.SOUND_EVENT, 1);
		count(helper, BuiltInRegistries.RECIPE_TYPE, 1);
		count(helper, BuiltInRegistries.RECIPE_SERIALIZER, 1);
		count(helper, BuiltInRegistries.DATA_COMPONENT_TYPE, 2);
		count(helper, BuiltInRegistries.CREATIVE_MODE_TAB, 1);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void menuSlotParity(GameTestHelper helper) {
		parity(helper, GrindworksBlocks.MOB_GRINDWHEEL, GrindwheelMenu::new, 6 + 36);
		parity(helper, GrindworksBlocks.MOB_FAN, MobFanMenu::new, 3 + 36);
		parity(helper, GrindworksBlocks.VACUUM_COLLECTOR, VacuumCollectorMenu::new, 17 + 36 + 9);
		parity(helper, GrindworksBlocks.XP_BOTTLER, XpBottlerMenu::new, 2 + 36);
		helper.succeed();
	}

	private interface MenuFactory {
		AbstractContainerMenu create(int id, Inventory inventory, BlockPos pos);
	}

	private static void parity(GameTestHelper helper, Block block, MenuFactory factory, int slots) {
		BlockPos pos = new BlockPos(1, 2, 1);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		helper.setBlock(pos, block);
		int with = factory.create(0, player.getInventory(), helper.absolutePos(pos)).slots.size();
		helper.destroyBlock(pos);
		int without = factory.create(0, player.getInventory(), helper.absolutePos(pos)).slots.size();

		helper.assertTrue(with == slots && without == slots, block + " menu slots: " + with + " / " + without);
	}

	private static void count(GameTestHelper helper, Registry<?> registry, int expected) {
		long actual = registry.keySet().stream().filter(id -> id.getNamespace().equals(MobGrindworks.MOD_ID)).count();
		helper.assertTrue(actual == expected, registry.key().location() + ": " + actual + " entries, expected " + expected);
	}
}
