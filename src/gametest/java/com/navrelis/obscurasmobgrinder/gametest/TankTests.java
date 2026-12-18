package com.navrelis.obscurasmobgrinder.gametest;

import net.minecraft.world.level.block.entity.ComparatorBlockEntity;
import net.minecraft.world.level.block.ComparatorBlock;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksComponents;
import com.navrelis.obscurasmobgrinder.registry.GrindworksFluids;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlock;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlockEntity;
import com.navrelis.obscurasmobgrinder.tank.TankContents;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidConstants;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

public class TankTests implements FabricGameTest {
	private static final BlockPos POS = new BlockPos(1, 2, 1);
	private static final long BUCKET = FluidConstants.BUCKET;

	@GameTest(template = EMPTY_STRUCTURE)
	public void capacities(GameTestHelper helper) {
		capacity(helper, GrindworksBlocks.SMALL_TANK, 32 * BUCKET);
		capacity(helper, GrindworksBlocks.XP_DRAIN_TANK, 32 * BUCKET);
		capacity(helper, GrindworksBlocks.LARGE_TANK, 1024 * BUCKET);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void comparatorSignal(GameTestHelper helper) {
		for (FluidTankBlock block : new FluidTankBlock[] {GrindworksBlocks.SMALL_TANK, GrindworksBlocks.LARGE_TANK}) {
			helper.setBlock(POS, block);
			Storage<FluidVariant> storage = tank(helper, POS).storage();
			signal(helper, 0);
			insert(storage, Fluids.WATER, 1);
			signal(helper, 1);
			insert(storage, Fluids.WATER, block.capacity() - 2);
			signal(helper, 14);
			insert(storage, Fluids.WATER, 1);
			signal(helper, 15);
			helper.setBlock(POS, Blocks.AIR);
		}

		helper.succeed();
	}

	private static void signal(GameTestHelper helper, int expected) {
		BlockState state = helper.getBlockState(POS);
		helper.assertTrue(state.hasAnalogOutputSignal(), "no analog output");
		helper.assertValueEqual(state.getAnalogOutputSignal(helper.getLevel(), helper.absolutePos(POS)), expected, "signal");
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void comparatorFollowsTheFluid(GameTestHelper helper) {
		BlockPos comparator = POS.east();
		helper.setBlock(POS, GrindworksBlocks.SMALL_TANK);
		helper.setBlock(comparator.below(), Blocks.STONE);
		// A comparator faces its input.
		helper.setBlock(comparator, Blocks.COMPARATOR.defaultBlockState().setValue(ComparatorBlock.FACING, Direction.WEST));

		helper.runAfterDelay(4, () -> {
			insert(tank(helper, POS).storage(), Fluids.WATER, 16 * BUCKET);
			helper.succeedWhen(() -> helper.assertValueEqual(
					((ComparatorBlockEntity) helper.getBlockEntity(comparator)).getOutputSignal(), 8, "output"));
		});
	}

	private static void capacity(GameTestHelper helper, FluidTankBlock block, long expected) {
		helper.setBlock(POS, block);
		Storage<FluidVariant> storage = FluidStorage.SIDED.find(helper.getLevel(), helper.absolutePos(POS), Direction.UP);
		helper.assertTrue(storage != null, "no fluid storage: " + block);
		long inserted = insert(storage, Fluids.WATER, expected + BUCKET);
		helper.assertTrue(inserted == expected && insert(storage, Fluids.WATER, 1) == 0, block + " took " + inserted);
		helper.setBlock(POS, Blocks.AIR);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void breakAndPlaceKeepsContent(GameTestHelper helper) {
		keep(helper, GrindworksBlocks.SMALL_TANK, GrindworksFluids.XP_FLUID, 5 * BUCKET + 1620);
		keep(helper, GrindworksBlocks.LARGE_TANK, Fluids.WATER, 700 * BUCKET);
		keep(helper, GrindworksBlocks.XP_DRAIN_TANK, Fluids.WATER, BUCKET);
		helper.succeed();
	}

	private static void keep(GameTestHelper helper, FluidTankBlock block, net.minecraft.world.level.material.Fluid fluid, long amount) {
		helper.setBlock(new BlockPos(1, 1, 1), Blocks.STONE);
		helper.setBlock(POS, block);
		FluidTankBlockEntity tank = tank(helper, POS);
		insert(tank.storage(), fluid, amount);
		helper.assertTrue(tank.getUpdateTag(helper.getLevel().registryAccess()).getCompound("tank").getLong("amount") == amount,
				"client data lacks the content");

		ItemStack drop = Block.getDrops(tank.getBlockState(), helper.getLevel(), helper.absolutePos(POS), tank).get(0);
		TankContents contents = drop.get(GrindworksComponents.TANK_CONTENTS);
		helper.assertTrue(contents != null && contents.amount() == amount && contents.fluid().isOf(fluid), "drop: " + contents);
		helper.assertTrue(!drop.has(DataComponents.BLOCK_ENTITY_DATA), "duplicated block entity data");

		ItemStack picked = new ItemStack(block);
		tank.saveToItem(picked, helper.getLevel().registryAccess());
		helper.assertTrue(!picked.has(DataComponents.BLOCK_ENTITY_DATA), "duplicated block entity data on pick");

		helper.setBlock(POS, Blocks.AIR);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, drop);
		BlockPos floor = helper.absolutePos(new BlockPos(1, 1, 1));
		drop.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(floor), Direction.UP, floor, false)));
		FluidTankBlockEntity placed = tank(helper, POS);
		helper.assertTrue(placed.amount() == amount && placed.variant().isOf(fluid), "placed: " + placed.amount());
		helper.setBlock(POS, Blocks.AIR);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void bucketInAndOut(GameTestHelper helper) {
		helper.setBlock(POS, GrindworksBlocks.SMALL_TANK);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		use(helper, player, new ItemStack(Items.WATER_BUCKET));
		helper.assertTrue(tank(helper, POS).amount() == BUCKET && player.getMainHandItem().is(Items.BUCKET), "bucket in");
		use(helper, player, player.getMainHandItem());
		helper.assertTrue(tank(helper, POS).amount() == 0 && player.getMainHandItem().is(Items.WATER_BUCKET), "bucket out");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void bottleFilling(GameTestHelper helper) {
		for (Block block : new Block[] {GrindworksBlocks.SMALL_TANK, GrindworksBlocks.LARGE_TANK, GrindworksBlocks.XP_DRAIN_TANK}) {
			helper.setBlock(POS, Blocks.AIR);
			helper.setBlock(POS, block);
			FluidTankBlockEntity tank = tank(helper, POS);
			insert(tank.storage(), GrindworksFluids.XP_FLUID, 199 * XpConstants.MB);
			Player survival = helper.makeMockPlayer(GameType.SURVIVAL);
			use(helper, survival, new ItemStack(Items.GLASS_BOTTLE, 2));
			helper.assertTrue(tank.amount() == 199 * XpConstants.MB && survival.getMainHandItem().getCount() == 2, "199 mB");

			insert(tank.storage(), GrindworksFluids.XP_FLUID, XpConstants.MB);
			use(helper, survival, survival.getMainHandItem());
			helper.assertTrue(tank.amount() == 0 && survival.getMainHandItem().getCount() == 1
					&& survival.getInventory().countItem(Items.EXPERIENCE_BOTTLE) == 1, "200 mB survival");

			insert(tank.storage(), GrindworksFluids.XP_FLUID, 200 * XpConstants.MB);
			Player creative = helper.makeMockPlayer(GameType.CREATIVE);
			creative.getAbilities().instabuild = true;
			use(helper, creative, new ItemStack(Items.GLASS_BOTTLE));
			helper.assertTrue(tank.amount() == 0 && creative.getMainHandItem().is(Items.GLASS_BOTTLE)
					&& creative.getInventory().countItem(Items.EXPERIENCE_BOTTLE) == 1, "creative");
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void saveAndLoad(GameTestHelper helper) {
		var registries = helper.getLevel().registryAccess();
		helper.setBlock(POS, GrindworksBlocks.LARGE_TANK);
		FluidTankBlockEntity tank = tank(helper, POS);
		insert(tank.storage(), Fluids.WATER, 3 * BUCKET);
		BlockEntity loaded = BlockEntity.loadStatic(tank.getBlockPos(), tank.getBlockState(), tank.saveWithFullMetadata(registries), registries);
		helper.assertTrue(loaded instanceof FluidTankBlockEntity copy && copy.amount() == 3 * BUCKET
				&& copy.variant().isOf(Fluids.WATER), "save/load");

		helper.succeed();
	}

	private static CompoundTag tag(String snbt) {
		try {
			return TagParser.parseTag(snbt);
		} catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
			throw new IllegalStateException(e);
		}
	}

	private static FluidTankBlockEntity tank(GameTestHelper helper, BlockPos pos) {
		return (FluidTankBlockEntity) helper.getBlockEntity(pos);
	}

	static long insert(Storage<FluidVariant> storage, net.minecraft.world.level.material.Fluid fluid, long amount) {
		try (Transaction transaction = Transaction.openOuter()) {
			long inserted = storage.insert(FluidVariant.of(fluid), amount, transaction);
			transaction.commit();
			return inserted;
		}
	}

	private static void use(GameTestHelper helper, Player player, ItemStack stack) {
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos pos = helper.absolutePos(POS);
		helper.getBlockState(POS).useItemOn(player.getMainHandItem(), helper.getLevel(), player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}
}
