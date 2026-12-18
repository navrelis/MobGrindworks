package com.navrelis.obscurasmobgrinder.gametest;

import com.navrelis.obscurasmobgrinder.belt.ElevatorBeltBlock;
import com.navrelis.obscurasmobgrinder.belt.EntityConveyorBeltBlock;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The columns stand at x 3, z 3, face north and hand over to the south. */
public class ElevatorTests implements FabricGameTest {
	@GameTest(template = EMPTY_STRUCTURE)
	public void liftsAnItemOntoTheBeltBehind(GameTestHelper helper) {
		column(helper, 4);
		handoverBelt(helper, 4);
		Vec3 start = helper.absoluteVec(new Vec3(3.5, 1.1, 3.4));
		ItemEntity item = new ItemEntity(helper.getLevel(), start.x, start.y, start.z, new ItemStack(Items.STONE), 0, 0, 0);
		helper.getLevel().addFreshEntity(item);
		arrives(helper, item, 4);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void liftsAZombie(GameTestHelper helper) {
		column(helper, 4);
		handoverBelt(helper, 4);
		arrives(helper, zombie(helper), 4);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void liftsABabyZombie(GameTestHelper helper) {
		column(helper, 4);
		handoverBelt(helper, 4);
		Zombie zombie = zombie(helper);
		zombie.setBaby(true);
		arrives(helper, zombie, 4);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void liftsASpider(GameTestHelper helper) {
		column(helper, 4);
		handoverBelt(helper, 4);
		arrives(helper, helper.spawnWithNoFreeWill(EntityType.SPIDER, new Vec3(3.5, 1, 3.0)), 4);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void takesOverFromAConveyorBelt(GameTestHelper helper) {
		column(helper, 5);
		handoverBelt(helper, 5);

		for (int z = 1; z <= 2; z++) {
			helper.setBlock(new BlockPos(3, 1, z), belt(Direction.SOUTH));
		}

		Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(3.5, 2, 1.5));
		arrives(helper, pig, 5);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void waitsUnharmedBelowABlock(GameTestHelper helper) {
		column(helper, 2);
		helper.setBlock(new BlockPos(3, 3, 3), Blocks.STONE);
		Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new Vec3(3.5, 1, 3.3));

		helper.runAfterDelay(60, () -> {
			Vec3 position = helper.relativeVec(pig.position());
			helper.assertTrue(pig.getHealth() == pig.getMaxHealth() && !pig.isInWall(), "pig hurt");
			helper.assertTrue(position.y > 1.8 && position.y + pig.getBbHeight() <= 3.001
					&& position.z + pig.getBbWidth() / 2 <= 3.8126, "pig at " + position);
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void ignoresSneakersAndDoesNotAddUp(GameTestHelper helper) {
		BlockPos lower = new BlockPos(3, 1, 3);
		column(helper, 2);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setPos(helper.absoluteVec(new Vec3(3.5, 1.5, 3.5)));
		player.fallDistance = 20;

		player.setShiftKeyDown(true);
		inside(helper, lower, player);
		helper.assertTrue(player.getDeltaMovement().equals(Vec3.ZERO) && player.fallDistance == 20, "sneaker moved");

		player.setShiftKeyDown(false);
		inside(helper, lower, player);
		inside(helper, lower.above(), player);
		helper.assertTrue(player.getDeltaMovement().distanceTo(new Vec3(0, 0.25, 0.1)) < 1.0E-6,
				"player got " + player.getDeltaMovement());
		helper.assertTrue(player.fallDistance == 0, "fall distance kept");

		player.setDeltaMovement(new Vec3(0, 0.5, 0));
		player.setPos(helper.absoluteVec(new Vec3(3.9, 1.5, 3.5)));
		inside(helper, lower, player);
		helper.assertTrue(player.getDeltaMovement().distanceTo(new Vec3(-0.05, 0.5, 0.1)) < 1.0E-6,
				"off centre player got " + player.getDeltaMovement());
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void facesThePlacer(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		BlockPos pos = helper.absolutePos(new BlockPos(3, 1, 3));

		for (Direction look : Direction.Plane.HORIZONTAL) {
			player.setYRot(look.toYRot());
			BlockState placed = GrindworksBlocks.ELEVATOR_BELT.getStateForPlacement(new BlockPlaceContext(player,
					InteractionHand.MAIN_HAND, ItemStack.EMPTY,
					new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false)));
			helper.assertTrue(placed.getValue(ElevatorBeltBlock.FACING) == look.getOpposite(), "looking " + look + ": " + placed);
		}

		helper.succeed();
	}

	/** With a hat, so that daylight does not set it on fire. */
	private static Zombie zombie(GameTestHelper helper) {
		Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, new Vec3(3.5, 1, 3.4));
		zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
		return zombie;
	}

	private static void column(GameTestHelper helper, int height) {
		for (int y = 1; y <= height; y++) {
			helper.setBlock(new BlockPos(3, y, 3), GrindworksBlocks.ELEVATOR_BELT);
		}
	}

	/** Behind the top elevator block, so its surface is 2/16 below the top of the panel. */
	private static void handoverBelt(GameTestHelper helper, int height) {
		for (int z = 4; z <= 6; z++) {
			helper.setBlock(new BlockPos(3, height, z), belt(Direction.SOUTH));
		}
	}

	private static BlockState belt(Direction facing) {
		return GrindworksBlocks.ENTITY_CONVEYOR_BELT.defaultBlockState().setValue(EntityConveyorBeltBlock.FACING, facing);
	}

	/** Waits until the entity rides the belt behind the column, clear of the panel. */
	private static void arrives(GameTestHelper helper, Entity entity, int height) {
		helper.succeedWhen(() -> {
			Vec3 position = helper.relativeVec(entity.position());
			helper.assertTrue(position.z - entity.getBbWidth() / 2 >= 4 && position.y > height + 0.8
					&& position.y < height + 1, entity.getType() + " at " + position);
			helper.assertTrue(!(entity instanceof LivingEntity living) || living.getHealth() == living.getMaxHealth(),
					entity.getType() + " hurt");
		});
	}

	private static void inside(GameTestHelper helper, BlockPos pos, Entity entity) {
		helper.getBlockState(pos).entityInside(helper.getLevel(), helper.absolutePos(pos), entity);
	}
}
