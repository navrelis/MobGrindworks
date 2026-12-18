package com.navrelis.obscurasmobgrinder.gametest;

import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import com.navrelis.obscurasmobgrinder.fan.MobFanBlock;
import com.navrelis.obscurasmobgrinder.fan.MobFanBlockEntity;
import com.navrelis.obscurasmobgrinder.fan.MobFanMenu;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class FanTests implements FabricGameTest {
	/** Longer than the fan's 5 tick recompute interval. */
	private static final int RECOMPUTE = 6;

	@GameTest(template = EMPTY_STRUCTURE)
	public void pushesInAllDirections(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 3, 3);
		var sequence = helper.startSequence();

		for (Direction direction : Direction.values()) {
			sequence = sequence.thenExecute(() -> place(helper, pos, direction))
					.thenExecuteAfter(RECOMPUTE, () -> {
						Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, pos.relative(direction, 2));
						Vec3 before = direction == Direction.UP ? new Vec3(0, -1, 0) : Vec3.ZERO;
						pig.setDeltaMovement(before);
						pig.fallDistance = 5;
						fan(helper, pos).pushEntities();
						Vec3 expected = switch (direction) {
							case UP -> new Vec3(0, 0.375, 0);
							case DOWN -> new Vec3(0, -0.2, 0);
							default -> new Vec3(direction.getStepX() * 0.5, 0, direction.getStepZ() * 0.5);
						};
						helper.assertTrue(pig.getDeltaMovement().distanceTo(expected) < 1.0E-6,
								direction + " pushed with " + pig.getDeltaMovement());
						helper.assertTrue(pig.fallDistance == (direction == Direction.UP ? 0 : 5), direction + " fall distance");
						pig.discard();
					});
		}

		sequence.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void reachFollowsUpgradesAndBlocks(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		MobFanBlockEntity fan = place(helper, pos, Direction.UP);

		// The test area is encased in barriers, lower than the longest reach.
		for (int i = 1; i <= 16; i++) {
			helper.setBlock(pos.above(i), Blocks.AIR);
		}

		helper.startSequence()
				.thenExecuteAfter(RECOMPUTE, () -> {
					assertHeight(helper, fan, 5);
					fan.setItem(2, new ItemStack(GrindworksItems.FAN_RANGE_UPGRADE, 3));
				})
				.thenExecuteAfter(2, () -> {
					assertHeight(helper, fan, 8);
					fan.setItem(2, new ItemStack(GrindworksItems.FAN_RANGE_UPGRADE, 10));
				})
				.thenExecuteAfter(2, () -> {
					assertHeight(helper, fan, 15);
					helper.setBlock(pos.above(1), Blocks.OAK_LEAVES);
					helper.setBlock(pos.above(2), Blocks.POPPY);
					helper.setBlock(pos.above(4), Blocks.STONE);
				})
				// The blocking cell belongs to the area.
				.thenExecuteAfter(RECOMPUTE, () -> assertHeight(helper, fan, 4))
				.thenSucceed();
	}

	/** Own batch: the config is global. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "fan_config")
	public void blowThroughPassesGlass(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		MobFanBlockEntity fan = place(helper, pos, Direction.UP);
		helper.setBlock(pos.above(2), Blocks.GLASS);
		helper.setBlock(pos.above(4), Blocks.STONE);
		helper.startSequence()
				.thenExecuteAfter(RECOMPUTE, () -> {
					assertHeight(helper, fan, 2);
					ServerConfig.applyRemote(10, true);
				})
				.thenExecuteAfter(RECOMPUTE, () -> {
					try {
						assertHeight(helper, fan, 4);
					} finally {
						ServerConfig.clearRemote();
					}
				})
				.thenSucceed();
	}

	/** Own batch: the config is global. */
	@GameTest(template = EMPTY_STRUCTURE, batch = "fan_config_machines")
	public void blowThroughStopsAtFansAndBelts(GameTestHelper helper) {
		MobFanBlockEntity belowFan = place(helper, new BlockPos(1, 1, 1), Direction.UP);
		MobFanBlockEntity belowBelt = place(helper, new BlockPos(5, 1, 5), Direction.UP);
		place(helper, new BlockPos(1, 4, 1), Direction.UP);
		helper.setBlock(new BlockPos(5, 3, 5), GrindworksBlocks.ENTITY_CONVEYOR_BELT);
		ServerConfig.applyRemote(10, true);
		helper.runAfterDelay(RECOMPUTE, () -> {
			try {
				assertHeight(helper, belowFan, 3);
				assertHeight(helper, belowBelt, 2);
			} finally {
				ServerConfig.clearRemote();
			}

			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void onlyTheBackFaceOccludes(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 3, 3);

		for (Direction facing : Direction.values()) {
			place(helper, pos, facing);
			BlockState state = helper.getBlockState(pos);
			BlockPos absolute = helper.absolutePos(pos);
			Direction back = facing.getOpposite();
			helper.assertTrue(Block.isFaceFull(state.getFaceOcclusionShape(helper.getLevel(), absolute, back), back),
					facing + " back is open");
			helper.assertTrue(!Block.isFaceFull(state.getFaceOcclusionShape(helper.getLevel(), absolute, facing), facing),
					facing + " front is closed");
		}

		helper.succeed();
	}

	/** A one block room in solid stone, with a light source behind one wall cell. */
	@GameTest(template = EMPTY_STRUCTURE)
	public void backBlocksLight(GameTestHelper helper) {
		BlockPos room = new BlockPos(3, 3, 3);
		BlockPos wall = room.east();

		for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 5, 5, 5)) {
			helper.setBlock(pos, Blocks.STONE);
		}

		helper.setBlock(room, Blocks.AIR);
		helper.setBlock(wall, Blocks.AIR);
		helper.setBlock(wall.east(), Blocks.GLOWSTONE);
		helper.startSequence()
				// Proves that the light reaches the room through an open wall cell.
				.thenWaitUntil(() -> helper.assertTrue(blockLight(helper, room) > 0, "no light through the opening"))
				.thenExecute(() -> place(helper, wall, Direction.WEST))
				.thenWaitUntil(() -> helper.assertTrue(blockLight(helper, room) == 0, "light " + blockLight(helper, room)))
				.thenSucceed();
	}

	private static int blockLight(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getBrightness(LightLayer.BLOCK, helper.absolutePos(pos));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void widthAndHeightUpgradesFollowFacing(GameTestHelper helper) {
		MobFanBlockEntity side = place(helper, new BlockPos(1, 3, 1), Direction.EAST);
		MobFanBlockEntity up = place(helper, new BlockPos(5, 1, 5), Direction.UP);
		MobFanBlockEntity wrong = place(helper, new BlockPos(1, 1, 5), Direction.UP);

		for (MobFanBlockEntity fan : new MobFanBlockEntity[] {side, up}) {
			fan.setItem(0, new ItemStack(GrindworksItems.FAN_WIDTH_UPGRADE, 2));
			fan.setItem(1, new ItemStack(GrindworksItems.FAN_HEIGHT_UPGRADE, 1));
		}

		wrong.setItem(0, new ItemStack(GrindworksItems.FAN_RANGE_UPGRADE, 2));

		helper.runAfterDelay(2, () -> {
			assertSize(helper, side, 5, 3, 5);
			assertSize(helper, up, 3, 5, 5);
			assertSize(helper, wrong, 1, 5, 1);
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void pushesOnlyWhilePowered(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 3);

		for (int x = 1; x < 8; x++) {
			helper.setBlock(x, 0, 3, Blocks.STONE);
		}

		place(helper, pos, Direction.EAST);
		Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, pos.east(2));
		double start = pig.getX();
		helper.startSequence()
				.thenExecuteAfter(RECOMPUTE, () -> {
					helper.assertTrue(Math.abs(pig.getX() - start) < 0.01, "unpowered fan pushed");
					helper.setBlock(pos.west(), Blocks.REDSTONE_BLOCK);
					helper.assertBlockProperty(pos, MobFanBlock.POWERED, true);
				})
				.thenExecuteAfter(5, () -> {
					helper.assertTrue(pig.getX() - start > 0.5, "powered fan did not push");
					helper.setBlock(pos.west(), Blocks.AIR);
					helper.assertBlockProperty(pos, MobFanBlock.POWERED, false);
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void buttonTogglesShowArea(GameTestHelper helper) {
		MobFanBlockEntity fan = place(helper, new BlockPos(1, 1, 1), Direction.UP);
		fan.pressButton(MobFanMenu.BUTTON_SHOW_AREA);
		helper.assertTrue(fan.showArea(), "not shown");
		fan.pressButton(1);
		fan.pressButton(-1);
		helper.assertTrue(fan.showArea(), "unknown button toggled");
		fan.pressButton(MobFanMenu.BUTTON_SHOW_AREA);
		helper.assertTrue(!fan.showArea(), "still shown");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void noAutomation(GameTestHelper helper) {
		MobFanBlockEntity fan = place(helper, new BlockPos(1, 1, 1), Direction.UP);

		for (Direction direction : Direction.values()) {
			helper.assertTrue(fan.getSlotsForFace(direction).length == 0, "slots on " + direction);
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void dropsContentsOnRemoval(GameTestHelper helper) {
		BlockPos pos = new BlockPos(3, 1, 3);
		place(helper, pos, Direction.UP).setItem(0, new ItemStack(GrindworksItems.FAN_WIDTH_UPGRADE, 2));
		helper.setBlock(pos, Blocks.AIR);
		int dropped = helper.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(helper.absolutePos(pos)).inflate(2))
				.stream().filter(item -> item.getItem().is(GrindworksItems.FAN_WIDTH_UPGRADE))
				.mapToInt(item -> item.getItem().getCount()).sum();
		helper.assertTrue(dropped == 2, "dropped " + dropped);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void savesItemsAndFlagAndSyncsArea(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		MobFanBlockEntity fan = place(helper, pos, Direction.UP);
		fan.setItem(1, new ItemStack(GrindworksItems.FAN_HEIGHT_UPGRADE, 3));
		fan.pressButton(MobFanMenu.BUTTON_SHOW_AREA);
		HolderLookup.Provider registries = helper.getLevel().registryAccess();

		helper.runAfterDelay(2, () -> {
			CompoundTag saved = fan.saveWithoutMetadata(registries);
			helper.assertTrue(saved.contains("show_area") && !saved.contains("area"), "saved " + saved);
			MobFanBlockEntity loaded = copy(fan, saved, registries);
			assertItem(helper, loaded, 1, GrindworksItems.FAN_HEIGHT_UPGRADE, 3);
			helper.assertTrue(loaded.showArea(), "flag lost");

			CompoundTag client = fan.getUpdateTag(registries);
			helper.assertTrue(!client.contains("Items"), "client tag has items");
			MobFanBlockEntity received = copy(fan, client, registries);
			helper.assertTrue(received.showArea() && received.pushArea().equals(fan.pushArea()), "client got " + client);
			fan.loadWithComponents(client, registries);
			assertItem(helper, fan, 1, GrindworksItems.FAN_HEIGHT_UPGRADE, 3);
			helper.succeed();
		});
	}

	private static MobFanBlockEntity place(GameTestHelper helper, BlockPos pos, Direction facing) {
		helper.setBlock(pos, GrindworksBlocks.MOB_FAN.defaultBlockState().setValue(MobFanBlock.FACING, facing));
		return fan(helper, pos);
	}

	private static MobFanBlockEntity fan(GameTestHelper helper, BlockPos pos) {
		return (MobFanBlockEntity) helper.getBlockEntity(pos);
	}

	private static MobFanBlockEntity copy(MobFanBlockEntity fan, CompoundTag tag, HolderLookup.Provider registries) {
		MobFanBlockEntity copy = new MobFanBlockEntity(fan.getBlockPos(), fan.getBlockState());
		copy.loadWithComponents(tag, registries);
		return copy;
	}

	private static void assertItem(GameTestHelper helper, MobFanBlockEntity fan, int slot, Item item, int count) {
		ItemStack stack = fan.getItem(slot);
		helper.assertTrue(stack.is(item) && stack.getCount() == count, "slot " + slot + " holds " + stack);
	}

	private static void assertHeight(GameTestHelper helper, MobFanBlockEntity fan, int height) {
		assertSize(helper, fan, 1, height, 1);
	}

	private static void assertSize(GameTestHelper helper, MobFanBlockEntity fan, int x, int y, int z) {
		AABB area = fan.pushArea();
		helper.assertTrue(area.getXsize() == x && area.getYsize() == y && area.getZsize() == z, "area " + area);
	}
}
