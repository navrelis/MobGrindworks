package com.navrelis.obscurasmobgrinder.gametest;

import com.navrelis.obscurasmobgrinder.belt.EntityConveyorBeltBlock;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class BeltTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void movesItemsAndMobsInAllDirections(GameTestHelper helper) {
		record Rider(Entity entity, Vec3 start, Direction direction) {
		}

		List<Rider> riders = new ArrayList<>();
		// Arranged so that no belt carries its rider into another one.
		BlockPos[] positions = {new BlockPos(4, 1, 1), new BlockPos(6, 1, 4), new BlockPos(3, 1, 6), new BlockPos(1, 1, 3)};
		Direction[] directions = {Direction.EAST, Direction.SOUTH, Direction.WEST, Direction.NORTH};

		for (int i = 0; i < 4; i++) {
			BlockPos itemBelt = positions[i];
			BlockPos mobBelt = itemBelt.above(3);
			helper.setBlock(itemBelt, belt(directions[i]));
			helper.setBlock(mobBelt, belt(directions[i]));

			Vec3 top = Vec3.atBottomCenterOf(helper.absolutePos(itemBelt)).add(0, 0.9, 0);
			ItemEntity item = new ItemEntity(helper.getLevel(), top.x, top.y, top.z, new ItemStack(Items.STONE), 0, 0, 0);
			helper.getLevel().addFreshEntity(item);
			riders.add(new Rider(item, item.position(), directions[i]));

			Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, mobBelt.above());
			riders.add(new Rider(pig, pig.position(), directions[i]));
		}

		helper.runAfterDelay(10, () -> {
			for (Rider rider : riders) {
				Vec3 moved = rider.entity().position().subtract(rider.start());
				double forward = moved.x * rider.direction().getStepX() + moved.z * rider.direction().getStepZ();
				helper.assertTrue(forward > 0.5, rider.entity().getType() + " " + rider.direction() + " moved " + moved);
			}

			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void pushesOnlyAboveHalfAndNotSneaking(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, belt(Direction.EAST));
		BlockPos absolute = helper.absolutePos(pos);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(absolute.getX() + 0.5, absolute.getY() + 0.875, absolute.getZ() + 0.5);

		player.setShiftKeyDown(true);
		inside(helper, pos, player);
		helper.assertTrue(player.getDeltaMovement().equals(Vec3.ZERO), "sneaking player moved");

		player.setShiftKeyDown(false);
		inside(helper, pos, player);
		helper.assertTrue(player.getDeltaMovement().distanceTo(new Vec3(0.2, 0, 0)) < 1.0E-6,
				"player got " + player.getDeltaMovement());

		player.setDeltaMovement(Vec3.ZERO);
		player.setPos(player.getX(), absolute.getY() + 0.4, player.getZ());
		inside(helper, pos, player);
		helper.assertTrue(player.getDeltaMovement().equals(Vec3.ZERO), "pushed below half height");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void keepsMobsAndAllowsSpawns(GameTestHelper helper) {
		BlockPos pos = new BlockPos(1, 1, 1);
		helper.setBlock(pos, belt(Direction.EAST));
		// helper.spawn would already make the mob persistent.
		Pig pig = EntityType.PIG.create(helper.getLevel());
		inside(helper, pos, pig);
		helper.assertTrue(pig.isPersistenceRequired(), "mob not persistent");
		helper.assertTrue(helper.getBlockState(pos).isValidSpawn(helper.getLevel(), helper.absolutePos(pos), EntityType.ZOMBIE),
				"no spawning on the belt");
		helper.succeed();
	}

	private static BlockState belt(Direction facing) {
		return GrindworksBlocks.ENTITY_CONVEYOR_BELT.defaultBlockState().setValue(EntityConveyorBeltBlock.FACING, facing);
	}

	private static void inside(GameTestHelper helper, BlockPos pos, Entity entity) {
		helper.getBlockState(pos).entityInside(helper.getLevel(), helper.absolutePos(pos), entity);
	}
}
