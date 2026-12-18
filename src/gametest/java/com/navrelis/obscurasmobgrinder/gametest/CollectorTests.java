package com.navrelis.obscurasmobgrinder.gametest;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.ComparatorBlock;
import com.navrelis.obscurasmobgrinder.collector.SideMode;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorBlockEntity;
import com.navrelis.obscurasmobgrinder.collector.VacuumCollectorMenu;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.registry.GrindworksFluids;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import com.navrelis.obscurasmobgrinder.tank.TankContents;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Own batch: collectors reach far enough to take other tests' items and orbs. */
public class CollectorTests implements FabricGameTest {
	private static final String BATCH = "collector";
	/** With no upgrades the area of a collector here stays inside the test structure. */
	private static final BlockPos POS = new BlockPos(3, 4, 3);
	private static final FluidVariant XP = FluidVariant.of(GrindworksFluids.XP_FLUID);

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void comparatorReadsTheXpTank(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		signal(helper, 0);
		TankTests.insert(collector.tank(), GrindworksFluids.XP_FLUID, 1);
		signal(helper, 1);
		TankTests.insert(collector.tank(), GrindworksFluids.XP_FLUID, VacuumCollectorBlockEntity.TANK_CAPACITY - 2);
		signal(helper, 14);
		TankTests.insert(collector.tank(), GrindworksFluids.XP_FLUID, 1);
		signal(helper, 15);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void comparatorReadsTheBufferOnly(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.setItem(0, new ItemStack(GrindworksItems.COLLECTOR_RANGE_UPGRADE, 6));
		signal(helper, 0);
		collector.setItem(1, new ItemStack(Items.STONE));
		signal(helper, 1);

		for (int slot = 1; slot <= 8; slot++) {
			collector.setItem(slot, new ItemStack(Items.ENDER_PEARL, 16));
		}

		signal(helper, 8);
		// The higher of the two levels counts.
		TankTests.insert(collector.tank(), GrindworksFluids.XP_FLUID, VacuumCollectorBlockEntity.TANK_CAPACITY / 4);
		signal(helper, 8);
		TankTests.insert(collector.tank(), GrindworksFluids.XP_FLUID, VacuumCollectorBlockEntity.TANK_CAPACITY / 2);
		signal(helper, 11);

		for (int slot = 9; slot < 17; slot++) {
			collector.setItem(slot, new ItemStack(Items.STONE, 64));
		}

		signal(helper, 15);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void comparatorFollowsTheBuffer(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		BlockPos comparator = POS.east();
		helper.setBlock(comparator.below(), Blocks.STONE);
		// A comparator faces its input.
		helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));

		helper.runAfterDelay(4, () -> {
			collector.setItem(1, new ItemStack(Items.STONE, 64));
			helper.succeedWhen(() -> helper.assertValueEqual(
					((ComparatorBlockEntity) helper.getBlockEntity(comparator)).getOutputSignal(), 1, "output"));
		});
	}

	private static void signal(GameTestHelper helper, int expected) {
		BlockState state = helper.getBlockState(POS);
		helper.assertTrue(state.hasAnalogOutputSignal(), "no analog output");
		helper.assertValueEqual(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(POS)), expected, "signal");
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void itemsGoToTheBuffer(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		ItemEntity item = item(helper, GrindworksItems.COLLECTOR_RANGE_UPGRADE, 3, POS.east(2));

		helper.runAfterDelay(8, () -> {
			helper.assertTrue(item.isRemoved(), "item entity still there");
			helper.assertTrue(collector.getItem(0).isEmpty(), "upgrade slot was filled");
			helper.assertTrue(collector.getItem(1).getCount() == 3, "slot 1: " + collector.getItem(1));
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void partialPickupKeepsTheRest(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);

		for (int slot = 1; slot < 17; slot++) {
			collector.setItem(slot, new ItemStack(Items.STONE, slot == 16 ? 60 : 64));
		}

		ItemEntity item = item(helper, Items.STONE, 10, POS.east(2));

		helper.runAfterDelay(8, () -> {
			helper.assertTrue(collector.getItem(16).getCount() == 64, "slot 16: " + collector.getItem(16));
			helper.assertTrue(item.isAlive() && item.getItem().getCount() == 6, "left over: " + item.getItem());
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void mergedOrbIsAbsorbedExactly(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		ExperienceOrb orb = orb(helper, 7, 3, POS.east(2));

		helper.runAfterDelay(8, () -> {
			helper.assertTrue(orb.isRemoved(), "orb still there");
			helper.assertTrue(collector.tankAmount() == 21 * XpConstants.DROPLETS_PER_XP, "tank: " + collector.tankAmount());
			helper.assertTrue(collector.tankVariant().equals(XP), "variant: " + collector.tankVariant());
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void nearlyFullTankTakesWholeUnitsOnly(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		long space = 25 * XpConstants.DROPLETS_PER_XP;
		collector.tank().variant = XP;
		collector.tank().amount = VacuumCollectorBlockEntity.TANK_CAPACITY - space;
		ExperienceOrb big = orb(helper, 10, 5, POS.east(2));
		ExperienceOrb small = orb(helper, 1, 3, POS.west(2));

		helper.runAfterDelay(8, () -> {
			helper.assertTrue(big.isAlive() && big.count == 3, "units left: " + big.count);
			helper.assertTrue(small.isRemoved(), "smaller orb was not taken");
			helper.assertTrue(collector.tankAmount()
					== VacuumCollectorBlockEntity.TANK_CAPACITY - 2 * XpConstants.DROPLETS_PER_XP,
					"tank: " + collector.tankAmount());
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void redstoneStopsCollectingButNotOutput(GameTestHelper helper) {
		helper.setBlock(POS.above(), Blocks.REDSTONE_BLOCK);
		helper.setBlock(POS.north(), Blocks.CHEST);
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.pressButton(Direction.NORTH.ordinal());
		collector.setItem(1, new ItemStack(Items.DIRT, 2));
		ItemEntity item = item(helper, Items.STONE, 1, POS.east(2));
		ExperienceOrb orb = orb(helper, 5, 1, POS.west(2));

		helper.runAfterDelay(24, () -> {
			helper.assertTrue(item.isAlive() && orb.isAlive() && collector.tankAmount() == 0, "collected while powered");
			helper.assertTrue(collector.getItem(1).isEmpty(), "no output: " + collector.getItem(1));
			helper.assertTrue(chest(helper, POS.north()).countItem(Items.DIRT) == 2, "dirt not in chest");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void itemOutputConservesAndAFullChestBlocksNothingElse(GameTestHelper helper) {
		helper.setBlock(POS.north(), Blocks.CHEST);
		helper.setBlock(POS.south(), Blocks.CHEST);
		ChestBlockEntity full = chest(helper, POS.north());

		for (int slot = 0; slot < full.getContainerSize(); slot++) {
			// Room for one dirt, none for cobblestone.
			full.setItem(slot, slot == 0 ? new ItemStack(Items.DIRT, 63) : new ItemStack(Items.STONE, 64));
		}

		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.pressButton(Direction.NORTH.ordinal());
		collector.pressButton(Direction.SOUTH.ordinal());
		collector.setItem(1, new ItemStack(Items.DIRT, 3));
		collector.setItem(2, new ItemStack(Items.COBBLESTONE, 2));

		helper.runAfterDelay(40, () -> {
			ChestBlockEntity empty = chest(helper, POS.south());
			helper.assertTrue(full.countItem(Items.DIRT) + empty.countItem(Items.DIRT) == 63 + 3, "dirt lost or doubled");
			helper.assertTrue(full.countItem(Items.DIRT) == 64, "the full chest still had room for one dirt");
			helper.assertTrue(empty.countItem(Items.COBBLESTONE) == 2, "cobblestone did not reach the other chest");
			helper.assertTrue(collector.isEmpty(), "items left in the buffer");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void fluidOutputConserves(GameTestHelper helper) {
		VacuumCollectorBlockEntity source = place(helper, POS);
		VacuumCollectorBlockEntity target = place(helper, POS.east());
		source.tank().variant = XP;
		source.tank().amount = FluidConstants.BUCKET;
		source.pressButton(Direction.EAST.ordinal());
		source.pressButton(Direction.EAST.ordinal());

		helper.runAfterDelay(3, () -> {
			long moved = target.tankAmount();
			helper.assertTrue(moved > 0 && moved <= 4 * 100 * XpConstants.MB, "moved: " + moved);
			helper.assertTrue(source.tankAmount() + moved == FluidConstants.BUCKET, "not conserved");
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(source.tankAmount() == 0 && target.tankAmount() == FluidConstants.BUCKET, "not all moved");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void areaGrowsMovesAndShrinks(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 4, 1);
		VacuumCollectorBlockEntity collector = place(helper, pos);
		AABB cube = new AABB(helper.absolutePos(pos));
		helper.assertTrue(collector.collectionArea().equals(cube.inflate(3)), "area without upgrades");

		collector.setItem(0, new ItemStack(GrindworksItems.COLLECTOR_RANGE_UPGRADE, 2));
		helper.assertTrue(collector.collectionArea().equals(cube.inflate(5)), "area with 2 upgrades");

		for (int i = 0; i < 20; i++) {
			collector.pressButton(VacuumCollectorMenu.BUTTON_X_UP);
			collector.pressButton(VacuumCollectorMenu.BUTTON_Y_DOWN);
		}

		helper.assertTrue(collector.offset().equals(new Vec3i(6, -6, 0)), "limit with 2: " + collector.offset());
		helper.assertTrue(collector.collectionArea().equals(cube.inflate(5).move(6, -6, 0)), "moved area");

		collector.setItem(0, ItemStack.EMPTY);
		helper.assertTrue(collector.offset().equals(new Vec3i(4, -4, 0)), "limit without: " + collector.offset());
		// A step starts at the limited value, not at the stored one.
		collector.pressButton(VacuumCollectorMenu.BUTTON_X_DOWN);
		helper.assertTrue(collector.offset().getX() == 3, "x after -1: " + collector.offset());
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void upgradeAndOffsetChangeWhatIsCollected(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 4, 1);
		VacuumCollectorBlockEntity collector = place(helper, pos);
		ItemEntity item = item(helper, Items.STONE, 1, pos.east(5));

		helper.runAfterDelay(8, () -> {
			helper.assertTrue(item.isAlive(), "collected from outside the area");
			collector.pressButton(VacuumCollectorMenu.BUTTON_X_UP);
			collector.pressButton(VacuumCollectorMenu.BUTTON_X_UP);
		});
		helper.runAfterDelay(16, () -> {
			helper.assertTrue(item.isRemoved(), "not collected after moving the area");
			collector.pressButton(VacuumCollectorMenu.BUTTON_X_DOWN);
			collector.pressButton(VacuumCollectorMenu.BUTTON_X_DOWN);
			ItemEntity second = item(helper, Items.STONE, 1, pos.east(5));
			collector.setItem(0, new ItemStack(GrindworksItems.COLLECTOR_RANGE_UPGRADE, 2));
			helper.runAfterDelay(8, () -> {
				helper.assertTrue(second.isRemoved(), "not collected with upgrades");
				helper.succeed();
			});
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void everyButton(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);

		for (Direction side : Direction.values()) {
			collector.pressButton(side.ordinal());
			helper.assertTrue(collector.sideMode(side) == SideMode.ITEM, side + " item");
			collector.pressButton(side.ordinal());
			helper.assertTrue(collector.sideMode(side) == SideMode.FLUID, side + " fluid");
			collector.pressButton(side.ordinal());
			helper.assertTrue(collector.sideMode(side) == SideMode.NONE, side + " none");
		}

		collector.pressButton(VacuumCollectorMenu.BUTTON_SHOW_AREA);
		helper.assertTrue(collector.showArea(), "show area on");
		collector.pressButton(VacuumCollectorMenu.BUTTON_SHOW_AREA);
		helper.assertTrue(!collector.showArea(), "show area off");

		int[][] steps = {
				{VacuumCollectorMenu.BUTTON_Y_DOWN, 0, -1, 0}, {VacuumCollectorMenu.BUTTON_Y_UP, 0, 0, 0},
				{VacuumCollectorMenu.BUTTON_Z_DOWN, 0, 0, -1}, {VacuumCollectorMenu.BUTTON_Z_UP, 0, 0, 0},
				{VacuumCollectorMenu.BUTTON_X_DOWN, -1, 0, 0}, {VacuumCollectorMenu.BUTTON_X_UP, 0, 0, 0}};

		for (int[] step : steps) {
			collector.pressButton(step[0]);
			helper.assertTrue(collector.offset().equals(new Vec3i(step[1], step[2], step[3])),
					"button " + step[0] + ": " + collector.offset());
		}

		CompoundTag before = collector.saveWithoutMetadata(helper.getLevel().registryAccess());
		collector.pressButton(-1);
		collector.pressButton(14);
		helper.assertTrue(collector.saveWithoutMetadata(helper.getLevel().registryAccess()).equals(before),
				"unknown button changed something");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void sneakUseCyclesTheClickedSide(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setShiftKeyDown(true);
		BlockPos absolute = helper.absolutePos(POS);

		helper.useBlock(POS, player, new BlockHitResult(Vec3.atCenterOf(absolute), Direction.UP, absolute, false));

		helper.assertTrue(collector.sideMode(Direction.UP) == SideMode.ITEM, "up: " + collector.sideMode(Direction.UP));
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void shiftClickFillsTheUpgradeSlotFirst(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(GrindworksItems.COLLECTOR_RANGE_UPGRADE, 8));
		VacuumCollectorMenu menu = new VacuumCollectorMenu(0, player.getInventory(), helper.absolutePos(POS));

		menu.quickMoveStack(player, 17 + 27);

		helper.assertTrue(collector.getItem(0).getCount() == 6, "slot 0: " + collector.getItem(0));
		helper.assertTrue(collector.upgradeCount() == 6, "count: " + collector.upgradeCount());
		helper.assertTrue(player.getInventory().getItem(0).getCount() == 2, "player keeps the rest");
		helper.assertTrue(collector.getUpdateTag(helper.getLevel().registryAccess()).getInt("upgrades") == 6, "client tag");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void automationSeesOnlyTheBufferAndXpFluid(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.setItem(0, new ItemStack(GrindworksItems.COLLECTOR_RANGE_UPGRADE, 2));
		BlockPos absolute = helper.absolutePos(POS);
		Storage<ItemVariant> items = ItemStorage.SIDED.find(helper.getLevel(), absolute, Direction.UP);
		Storage<FluidVariant> fluid = FluidStorage.SIDED.find(helper.getLevel(), absolute, Direction.UP);
		ItemVariant upgrade = ItemVariant.of(GrindworksItems.COLLECTOR_RANGE_UPGRADE);

		try (Transaction transaction = Transaction.openOuter()) {
			helper.assertTrue(items.extract(upgrade, 1, transaction) == 0, "upgrade slot was extractable");
			helper.assertTrue(items.insert(ItemVariant.of(Items.STONE), 2000, transaction) == 16 * 64, "buffer size");
			helper.assertTrue(fluid.insert(FluidVariant.of(Fluids.WATER), 81000, transaction) == 0, "water accepted");
			helper.assertTrue(fluid.insert(XP, 20 * FluidConstants.BUCKET, transaction)
					== 16 * FluidConstants.BUCKET, "XP capacity");
			// Not committed: nothing may stay.
		}

		helper.assertTrue(collector.getItem(0).getCount() == 2 && collector.getItem(1).isEmpty(), "items after abort");
		helper.assertTrue(collector.tankAmount() == 0 && collector.tankVariant().isBlank(), "fluid after abort");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void foreignFluidIsKeptAndStopsXp(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		load(helper, collector, "{tank:{variant:{fluid:\"minecraft:water\"},amount:81000L}}");
		ExperienceOrb orb = orb(helper, 5, 2, POS.east(2));

		helper.runAfterDelay(8, () -> {
			helper.assertTrue(orb.isAlive() && orb.count == 2, "XP taken into water");
			helper.assertTrue(collector.tankAmount() == 81000, "water gone");

			try (Transaction transaction = Transaction.openOuter()) {
				long taken = collector.tank().extract(FluidVariant.of(Fluids.WATER), 81000, transaction);
				helper.assertTrue(taken == 81000, "water not extractable");
			}

			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void removalDropsTheContents(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		// Powered, so that it does not take anything back while the test looks.
		collector.setItem(0, new ItemStack(GrindworksItems.COLLECTOR_RANGE_UPGRADE, 2));
		collector.setItem(16, new ItemStack(Items.DIRT, 5));
		helper.setBlock(POS, Blocks.AIR);

		int dirt = 0;
		int upgrades = 0;

		for (ItemEntity drop : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
				new AABB(helper.absolutePos(POS)).inflate(2))) {
			dirt += drop.getItem().is(Items.DIRT) ? drop.getItem().getCount() : 0;
			upgrades += drop.getItem().is(GrindworksItems.COLLECTOR_RANGE_UPGRADE) ? drop.getItem().getCount() : 0;
		}

		helper.assertTrue(dirt == 5 && upgrades == 2, "dropped " + dirt + " dirt, " + upgrades + " upgrades");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void brokenCollectorKeepsItsXp(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.tank().variant = XP;
		collector.tank().amount = 1620;

		ItemStack drop = breakCollector(helper);
		TankContents kept = drop.get(GrindworksComponents.TANK_CONTENTS);
		helper.assertTrue(kept != null && kept.fluid().equals(XP) && kept.amount() == 1620, "component: " + kept);

		VacuumCollectorBlockEntity again = place(helper, POS);
		again.applyComponentsFromItemStack(drop);
		helper.assertTrue(again.tankVariant().equals(XP) && again.tankAmount() == 1620, "tank: " + again.tankAmount());
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void emptyCollectorDropsWithoutTheComponent(GameTestHelper helper) {
		place(helper, POS);
		ItemStack drop = breakCollector(helper);
		helper.assertTrue(!drop.has(GrindworksComponents.TANK_CONTENTS), "component on an empty one");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void blockFilterSkipsListedItems(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.filter().setItem(8, new ItemStack(Items.DIRT));
		ItemEntity dirt = item(helper, Items.DIRT, 4, POS.east(2));
		dirt.getItem().set(DataComponents.CUSTOM_NAME, Component.literal("named"));
		ItemEntity stone = item(helper, Items.STONE, 4, POS.west(2));

		helper.runAfterDelay(8, () -> {
			helper.assertTrue(dirt.isAlive() && dirt.getItem().getCount() == 4, "listed item was taken");
			helper.assertTrue(stone.isRemoved(), "unlisted item was left");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void allowFilterTakesOnlyListedItems(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.filter().setItem(0, new ItemStack(Items.DIRT));
		collector.pressButton(VacuumCollectorMenu.BUTTON_FILTER_MODE);
		ItemEntity dirt = item(helper, Items.DIRT, 4, POS.east(2));
		ItemEntity stone = item(helper, Items.STONE, 4, POS.west(2));

		helper.runAfterDelay(8, () -> {
			helper.assertTrue(dirt.isRemoved(), "listed item was left");
			helper.assertTrue(stone.isAlive() && stone.getItem().getCount() == 4, "unlisted item was taken");
			helper.succeed();
		});
	}

	/** Block mode with an empty filter is what every other pickup test runs with. */
	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void emptyAllowFilterTakesEverything(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.pressButton(VacuumCollectorMenu.BUTTON_FILTER_MODE);
		ItemEntity stone = item(helper, Items.STONE, 4, POS.east(2));

		helper.runAfterDelay(8, () -> {
			helper.assertTrue(collector.filterAllow() && stone.isRemoved(), "item was left");
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void filterSurvivesSaveAndLoad(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.filter().setItem(5, new ItemStack(Items.DIRT));
		collector.pressButton(VacuumCollectorMenu.BUTTON_FILTER_MODE);

		VacuumCollectorBlockEntity loaded = fresh(helper);
		loaded.loadWithComponents(collector.saveWithoutMetadata(helper.getLevel().registryAccess()),
				helper.getLevel().registryAccess());

		helper.assertTrue(loaded.filterAllow(), "mode");
		helper.assertTrue(loaded.filter().getItem(5).is(Items.DIRT) && loaded.filter().getItem(0).isEmpty(), "entries");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void ghostClicksKeepTheCarriedStack(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		VacuumCollectorMenu menu = new VacuumCollectorMenu(0, player.getInventory(), helper.absolutePos(POS));
		int ghost = 17 + 36;
		menu.setCarried(new ItemStack(Items.DIRT, 7));

		menu.clicked(ghost, 0, ClickType.PICKUP, player);
		helper.assertTrue(menu.getCarried().getCount() == 7, "carried: " + menu.getCarried());
		helper.assertTrue(collector.filter().getItem(0).is(Items.DIRT)
				&& collector.filter().getItem(0).getCount() == 1, "ghost: " + collector.filter().getItem(0));

		menu.clicked(ghost, 0, ClickType.THROW, player);
		menu.clicked(ghost, 2, ClickType.CLONE, player);
		helper.assertTrue(!collector.filter().getItem(0).isEmpty(), "another click type changed the ghost");

		menu.clicked(ghost, 0, ClickType.QUICK_MOVE, player);
		helper.assertTrue(collector.filter().isEmpty() && menu.getCarried().getCount() == 7, "shift did not clear");

		menu.clicked(ghost, 0, ClickType.PICKUP, player);
		menu.setCarried(ItemStack.EMPTY);
		menu.clicked(ghost, 0, ClickType.PICKUP, player);
		helper.assertTrue(collector.filter().isEmpty() && menu.getCarried().isEmpty(), "empty hand did not clear");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void shiftClickNeverMergesIntoAGhost(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.setItem(1, new ItemStack(Items.DIRT, 10));
		collector.filter().setItem(0, new ItemStack(Items.DIRT));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		VacuumCollectorMenu menu = new VacuumCollectorMenu(0, player.getInventory(), helper.absolutePos(POS));

		menu.quickMoveStack(player, 1);
		menu.quickMoveStack(player, 17 + 36);

		int held = player.getInventory().countItem(Items.DIRT);
		helper.assertTrue(held == 10 && collector.getItem(1).isEmpty(), "player holds " + held);
		helper.assertTrue(collector.filter().getItem(0).getCount() == 1, "ghost: " + collector.filter().getItem(0));
		helper.succeed();
	}

	/** Breaks the collector at {@link #POS} and takes its item out of the world. */
	private static ItemStack breakCollector(GameTestHelper helper) {
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);

		for (ItemEntity drop : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
				new AABB(helper.absolutePos(POS)).inflate(2))) {
			if (drop.getItem().is(GrindworksItems.VACUUM_COLLECTOR)) {
				drop.discard();
				return drop.getItem();
			}
		}

		throw new IllegalStateException("no collector item dropped");
	}

	@GameTest(template = EMPTY_STRUCTURE, batch = BATCH)
	public void clientTagIsLeanAndSavingIsComplete(GameTestHelper helper) {
		VacuumCollectorBlockEntity collector = place(helper, POS);
		collector.setItem(0, new ItemStack(GrindworksItems.COLLECTOR_RANGE_UPGRADE, 3));
		collector.setItem(16, new ItemStack(Items.DIRT, 5));
		collector.pressButton(Direction.WEST.ordinal());
		collector.pressButton(VacuumCollectorMenu.BUTTON_SHOW_AREA);
		collector.pressButton(VacuumCollectorMenu.BUTTON_Z_UP);
		collector.tank().variant = XP;
		collector.tank().amount = 1620;

		CompoundTag client = collector.getUpdateTag(helper.getLevel().registryAccess());
		helper.assertTrue(client.getAllKeys().equals(java.util.Set.of("side_modes", "show_area", "offset", "tank",
				"upgrades", "filter_allow")), "client keys: " + client.getAllKeys());

		VacuumCollectorBlockEntity onClient = fresh(helper);
		onClient.loadWithComponents(client, helper.getLevel().registryAccess());
		assertSettings(helper, onClient);

		collector.loadWithComponents(client, helper.getLevel().registryAccess());
		helper.assertTrue(collector.getItem(16).getCount() == 5 && collector.getItem(0).getCount() == 3,
				"client data cleared the inventory");

		VacuumCollectorBlockEntity loaded = fresh(helper);
		loaded.loadWithComponents(collector.saveWithoutMetadata(helper.getLevel().registryAccess()),
				helper.getLevel().registryAccess());
		assertSettings(helper, loaded);
		helper.assertTrue(loaded.getItem(16).getCount() == 5 && loaded.getItem(0).getCount() == 3, "items not saved");
		helper.succeed();
	}

	private static void assertSettings(GameTestHelper helper, VacuumCollectorBlockEntity collector) {
		helper.assertTrue(collector.sideMode(Direction.WEST) == SideMode.ITEM
				&& collector.sideMode(Direction.EAST) == SideMode.NONE, "modes");
		helper.assertTrue(collector.showArea(), "show area");
		helper.assertTrue(collector.offset().equals(new Vec3i(0, 0, 1)), "offset: " + collector.offset());
		helper.assertTrue(collector.upgradeCount() == 3, "upgrades: " + collector.upgradeCount());
		helper.assertTrue(collector.tankVariant().equals(XP) && collector.tankAmount() == 1620, "tank");
	}

	private static VacuumCollectorBlockEntity place(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, GrindworksBlocks.VACUUM_COLLECTOR);
		return helper.getBlockEntity(pos);
	}

	/** A collector that is in no level. */
	private static VacuumCollectorBlockEntity fresh(GameTestHelper helper) {
		return new VacuumCollectorBlockEntity(helper.absolutePos(POS), GrindworksBlocks.VACUUM_COLLECTOR.defaultBlockState());
	}

	private static void load(GameTestHelper helper, VacuumCollectorBlockEntity collector, String snbt) {
		try {
			collector.loadWithComponents(TagParser.parseTag(snbt), helper.getLevel().registryAccess());
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw new IllegalStateException(e);
		}
	}

	private static ChestBlockEntity chest(GameTestHelper helper, BlockPos pos) {
		return helper.getBlockEntity(pos);
	}

	private static ItemEntity item(GameTestHelper helper, Item item, int count, BlockPos pos) {
		Vec3 at = Vec3.atCenterOf(helper.absolutePos(pos));
		ItemEntity entity = new ItemEntity(helper.getLevel(), at.x, at.y, at.z, new ItemStack(item, count), 0, 0, 0);
		entity.setNoGravity(true);
		helper.getLevel().addFreshEntity(entity);
		return entity;
	}

	private static ExperienceOrb orb(GameTestHelper helper, int value, int count, BlockPos pos) {
		Vec3 at = Vec3.atCenterOf(helper.absolutePos(pos));
		ExperienceOrb orb = new ExperienceOrb(helper.getLevel(), at.x, at.y, at.z, value);
		orb.count = count;
		orb.setNoGravity(true);
		orb.setDeltaMovement(Vec3.ZERO);
		helper.getLevel().addFreshEntity(orb);
		return orb;
	}
}
