package com.navrelis.obscurasmobgrinder.gametest;

import com.navrelis.obscurasmobgrinder.bottler.XpBottlerBlockEntity;
import com.navrelis.obscurasmobgrinder.bottler.XpBottlerMenu;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.registry.GrindworksFluids;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlockEntity;
import com.navrelis.obscurasmobgrinder.tank.TankContents;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import com.navrelis.obscurasmobgrinder.xp.XpTapBlock;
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
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;

public class BottlerTests implements FabricGameTest {
	private static final BlockPos POS = new BlockPos(3, 2, 3);
	private static final FluidVariant XP = FluidVariant.of(GrindworksFluids.XP_FLUID);

	@GameTest(template = EMPTY_STRUCTURE)
	public void fillsOneBottleAtATimeAtTheExactCost(GameTestHelper helper) {
		XpBottlerBlockEntity bottler = place(helper, POS);
		fill(bottler, 2 * XpConstants.BOTTLE_COST + XpConstants.MB);
		bottler.setItem(0, new ItemStack(Items.GLASS_BOTTLE, 5));

		helper.runAfterDelay(10, () -> assertState(helper, bottler, 4, 1, XpConstants.BOTTLE_COST + XpConstants.MB));
		helper.runAfterDelay(35, () -> {
			assertState(helper, bottler, 3, 2, XpConstants.MB);
			helper.assertTrue(bottler.getItem(1).is(Items.EXPERIENCE_BOTTLE), "output: " + bottler.getItem(1));
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void doesNothingWithoutXpBottlesRoomOrWhenPowered(GameTestHelper helper) {
		XpBottlerBlockEntity poor = place(helper, new BlockPos(1, 2, 1));
		fill(poor, XpConstants.BOTTLE_COST - 1);
		poor.setItem(0, new ItemStack(Items.GLASS_BOTTLE));

		XpBottlerBlockEntity bare = place(helper, new BlockPos(5, 2, 1));
		fill(bare, XpConstants.BOTTLE_COST);

		XpBottlerBlockEntity full = place(helper, new BlockPos(1, 2, 5));
		fill(full, XpConstants.BOTTLE_COST);
		full.setItem(0, new ItemStack(Items.GLASS_BOTTLE));
		full.setItem(1, new ItemStack(Items.EXPERIENCE_BOTTLE, 64));

		BlockPos at = new BlockPos(5, 2, 5);
		helper.setBlock(at.above(), Blocks.REDSTONE_BLOCK);
		tank(helper, at.east(), XP, FluidConstants.BUCKET);
		XpBottlerBlockEntity powered = place(helper, at);
		fill(powered, XpConstants.BOTTLE_COST);
		powered.setItem(0, new ItemStack(Items.GLASS_BOTTLE));

		helper.runAfterDelay(25, () -> {
			assertState(helper, poor, 1, 0, XpConstants.BOTTLE_COST - 1);
			assertState(helper, bare, 0, 0, XpConstants.BOTTLE_COST);
			assertState(helper, full, 1, 64, XpConstants.BOTTLE_COST);
			assertState(helper, powered, 1, 0, XpConstants.BOTTLE_COST);
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void pullsFromATankButNotFromABottler(GameTestHelper helper) {
		FluidTankBlockEntity tank = tank(helper, POS.west(), XP, FluidConstants.BUCKET);
		XpBottlerBlockEntity first = place(helper, POS);
		XpBottlerBlockEntity second = place(helper, POS.east());

		helper.runAfterDelay(5, () -> helper.assertTrue(first.tankAmount() == 500 * XpConstants.MB,
				"after 5 ticks: " + first.tankAmount()));
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(first.tankAmount() == FluidConstants.BUCKET, "first: " + first.tankAmount());
			helper.assertTrue(second.tankAmount() == 0, "second: " + second.tankAmount());
			helper.assertTrue(tank.storage().getAmount() == 0, "tank: " + tank.storage().getAmount());
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void refusesWater(GameTestHelper helper) {
		FluidTankBlockEntity tank = tank(helper, POS.west(), FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET);
		XpBottlerBlockEntity bottler = place(helper, POS);
		Storage<FluidVariant> fluid = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(POS), Direction.UP);

		try (Transaction transaction = Transaction.openOuter()) {
			helper.assertTrue(fluid.insert(FluidVariant.of(Fluids.WATER), FluidConstants.BUCKET, transaction) == 0,
					"took water");
		}

		helper.runAfterDelay(10, () -> {
			helper.assertTrue(bottler.tankAmount() == 0 && tank.storage().getAmount() == FluidConstants.BUCKET,
					"pulled water: " + bottler.tankAmount());
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void automationFillsTheInputAndEmptiesTheOutput(GameTestHelper helper) {
		XpBottlerBlockEntity bottler = place(helper, POS);
		BlockPos absolute = helper.absolutePos(POS);
		ItemVariant glass = ItemVariant.of(Items.GLASS_BOTTLE);
		ItemVariant filled = ItemVariant.of(Items.EXPERIENCE_BOTTLE);

		for (Direction side : Direction.values()) {
			bottler.setItem(0, ItemStack.EMPTY);
			bottler.setItem(1, new ItemStack(Items.EXPERIENCE_BOTTLE, 2));
			Storage<ItemVariant> items = ItemStorage.SIDED.find(helper.getLevel(), absolute, side);
			Storage<FluidVariant> fluid = FluidStorage.SIDED.find(helper.getLevel(), absolute, side);

			try (Transaction transaction = Transaction.openOuter()) {
				helper.assertTrue(items.insert(filled, 1, transaction) == 0, "filled bottle went in from " + side);
				helper.assertTrue(items.insert(ItemVariant.of(Items.DIRT), 1, transaction) == 0, "dirt went in " + side);
				helper.assertTrue(items.insert(glass, 3, transaction) == 3, "no glass bottles from " + side);
				helper.assertTrue(items.extract(glass, 3, transaction) == 0, "input came out " + side);
				helper.assertTrue(items.extract(filled, 5, transaction) == 2, "no output from " + side);
				helper.assertTrue(fluid.insert(XP, XpConstants.MB, transaction) == XpConstants.MB, "no XP " + side);
				helper.assertTrue(fluid.extract(XP, XpConstants.MB, transaction) == 0, "XP came out " + side);
			}
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void aTapCannotHangOnIt(GameTestHelper helper) {
		fill(place(helper, POS), FluidConstants.BUCKET);
		boolean survives = GrindworksBlocks.XP_TAP.defaultBlockState().setValue(XpTapBlock.FACING, Direction.NORTH)
				.canSurvive(helper.getLevel(), helper.absolutePos(POS.north()));
		helper.assertTrue(!survives, "the tap stays on a bottler");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void keepsItsXpWhenBrokenAndPlaced(GameTestHelper helper) {
		XpBottlerBlockEntity bottler = place(helper, POS);
		fill(bottler, FluidConstants.BUCKET);
		ItemStack drop = breakBottler(helper);

		helper.assertTrue(new TankContents(XP, FluidConstants.BUCKET)
				.equals(drop.get(GrindworksComponents.TANK_CONTENTS)), "contents: " + drop.get(GrindworksComponents.TANK_CONTENTS));

		XpBottlerBlockEntity placed = place(helper, POS);
		placed.applyComponentsFromItemStack(drop);
		helper.assertTrue(placed.tankAmount() == FluidConstants.BUCKET, "placed: " + placed.tankAmount());

		XpBottlerBlockEntity empty = place(helper, POS.east(3));
		helper.assertTrue(!empty.collectComponents().has(GrindworksComponents.TANK_CONTENTS), "empty one has a component");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void savesAndLoads(GameTestHelper helper) {
		XpBottlerBlockEntity bottler = place(helper, POS);
		fill(bottler, FluidConstants.BUCKET);
		bottler.setItem(0, new ItemStack(Items.GLASS_BOTTLE, 7));
		bottler.setItem(1, new ItemStack(Items.EXPERIENCE_BOTTLE, 3));

		XpBottlerBlockEntity loaded = new XpBottlerBlockEntity(helper.absolutePos(POS),
				GrindworksBlocks.XP_BOTTLER.defaultBlockState());
		loaded.loadWithComponents(bottler.saveWithoutMetadata(helper.getLevel().registryAccess()),
				helper.getLevel().registryAccess());

		assertState(helper, loaded, 7, 3, FluidConstants.BUCKET);
		helper.assertTrue(loaded.tankVariant().equals(XP), "variant: " + loaded.tankVariant());
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void shiftClickAndComparator(GameTestHelper helper) {
		XpBottlerBlockEntity bottler = place(helper, POS);
		bottler.setItem(1, new ItemStack(Items.EXPERIENCE_BOTTLE, 3));
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.getInventory().setItem(0, new ItemStack(Items.GLASS_BOTTLE, 8));
		player.getInventory().setItem(1, new ItemStack(Items.EXPERIENCE_BOTTLE, 5));
		XpBottlerMenu menu = new XpBottlerMenu(0, player.getInventory(), helper.absolutePos(POS));
		int hotbar = 2 + 27;

		menu.quickMoveStack(player, hotbar);
		menu.quickMoveStack(player, hotbar + 1);
		helper.assertTrue(bottler.getItem(0).getCount() == 8, "input: " + bottler.getItem(0));
		helper.assertTrue(bottler.getItem(1).getCount() == 3, "output was filled: " + bottler.getItem(1));

		menu.quickMoveStack(player, 0);
		menu.quickMoveStack(player, 1);
		helper.assertTrue(bottler.isEmpty(), "left in the machine");
		helper.assertTrue(player.getInventory().countItem(Items.GLASS_BOTTLE) == 8
				&& player.getInventory().countItem(Items.EXPERIENCE_BOTTLE) == 8, "player lost bottles");

		bottler.setItem(0, new ItemStack(Items.GLASS_BOTTLE, 64));
		helper.assertTrue(signal(helper) == 0, "input counts: " + signal(helper));
		bottler.setItem(1, new ItemStack(Items.EXPERIENCE_BOTTLE, 64));
		helper.assertTrue(signal(helper) == 15, "full output: " + signal(helper));
		helper.succeed();
	}

	private static int signal(GameTestHelper helper) {
		return helper.getBlockState(POS).getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(POS));
	}

	private static XpBottlerBlockEntity place(GameTestHelper helper, BlockPos pos) {
		helper.setBlock(pos, GrindworksBlocks.XP_BOTTLER);
		return (XpBottlerBlockEntity) helper.getBlockEntity(pos);
	}

	private static void fill(XpBottlerBlockEntity bottler, long amount) {
		bottler.tank().variant = XP;
		bottler.tank().amount = amount;
	}

	private static FluidTankBlockEntity tank(GameTestHelper helper, BlockPos pos, FluidVariant variant, long amount) {
		helper.setBlock(pos, GrindworksBlocks.SMALL_TANK);
		FluidTankBlockEntity tank = (FluidTankBlockEntity) helper.getBlockEntity(pos);

		try (Transaction transaction = Transaction.openOuter()) {
			tank.storage().insert(variant, amount, transaction);
			transaction.commit();
		}

		return tank;
	}

	private static void assertState(GameTestHelper helper, XpBottlerBlockEntity bottler, int input, int output, long xp) {
		helper.assertTrue(bottler.getItem(0).getCount() == input && bottler.getItem(1).getCount() == output
				&& bottler.tankAmount() == xp, "input " + bottler.getItem(0).getCount() + ", output "
				+ bottler.getItem(1).getCount() + ", tank " + bottler.tankAmount());
	}

	/** Breaks the bottler at {@link #POS} and takes its item out of the world. */
	private static ItemStack breakBottler(GameTestHelper helper) {
		helper.getLevel().destroyBlock(helper.absolutePos(POS), true);

		for (ItemEntity drop : helper.getLevel().getEntitiesOfClass(ItemEntity.class,
				new AABB(helper.absolutePos(POS)).inflate(2))) {
			if (drop.getItem().is(GrindworksItems.XP_BOTTLER)) {
				ItemStack stack = drop.getItem().copy();
				drop.discard();
				return stack;
			}
		}

		helper.fail("no bottler dropped");
		return ItemStack.EMPTY;
	}
}
