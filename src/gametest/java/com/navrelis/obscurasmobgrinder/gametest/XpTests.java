package com.navrelis.obscurasmobgrinder.gametest;

import net.minecraft.world.Difficulty;
import net.minecraft.server.MinecraftServer;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksFluids;
import com.navrelis.obscurasmobgrinder.tank.DrainTankBlock;
import com.navrelis.obscurasmobgrinder.tank.FluidTankBlockEntity;
import com.navrelis.obscurasmobgrinder.xp.FallingXpOrb;
import com.navrelis.obscurasmobgrinder.xp.PlayerXp;
import com.navrelis.obscurasmobgrinder.xp.XpConstants;
import com.navrelis.obscurasmobgrinder.xp.XpFluidBlock;
import com.navrelis.obscurasmobgrinder.xp.XpTapBlock;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class XpTests implements FabricGameTest {
	private static final BlockPos TANK = new BlockPos(2, 3, 2);
	private static final BlockPos TAP = TANK.south();
	private static final long POINT = XpConstants.DROPLETS_PER_XP;

	@GameTest(template = EMPTY_STRUCTURE)
	public void playerXpRoundTrip(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		for (int level = 0; level <= 60; level++) {
			player.experienceLevel = level;
			int needed = player.getXpNeededForNextLevel();

			for (int extra : new int[] {0, 1, needed / 2, needed - 1}) {
				int total = PlayerXp.totalForLevel(level) + extra;
				PlayerXp.setTotal(player, total);
				helper.assertTrue(player.experienceLevel == level && PlayerXp.total(player) == total
						&& player.totalExperience == total, "level " + level + " + " + extra);
			}
		}

		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void drainTankTakesExactly(GameTestHelper helper) {
		helper.setBlock(TANK, GrindworksBlocks.XP_DRAIN_TANK);
		FluidTankBlockEntity tank = tank(helper);
		ServerPlayer empty = playerOn(helper, TANK);
		ServerPlayer rich = playerOn(helper, TANK);
		PlayerXp.setTotal(empty, 0);
		PlayerXp.setTotal(rich, 500);

		for (int i = 0; i < 300; i++) {
			DrainTankBlock.drain(helper.getLevel(), helper.absolutePos(TANK), tank);
		}

		int left = PlayerXp.total(rich);
		remove(helper, empty, rich);
		helper.assertTrue(left == 200 && tank.amount() == 300 * POINT, "left " + left + ", tank " + tank.amount());
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void tapDrainsWholePoints(GameTestHelper helper) {
		openTap(helper, 100 * POINT);
		XpTapBlock.flow(helper.getLevel(), helper.absolutePos(TAP), helper.getBlockState(TAP));
		helper.assertTrue(tank(helper).amount() == 83 * POINT, "tank " + tank(helper).amount());
		List<ExperienceOrb> orbs = orbs(helper, TAP);
		helper.assertTrue(orbs.size() == 1 && orbs.get(0).getValue() == 17 && orbs.get(0) instanceof FallingXpOrb, "orbs " + orbs);
		orbs.forEach(ExperienceOrb::discard);

		tank(helper).storage().amount = 5 * POINT + POINT / 2;
		XpTapBlock.flow(helper.getLevel(), helper.absolutePos(TAP), helper.getBlockState(TAP));
		helper.assertTrue(tank(helper).amount() == 2 * POINT + POINT / 2 && orbs(helper, TAP).get(0).getValue() == 3, "partial");
		tank(helper).storage().amount = POINT - 1;
		XpTapBlock.flow(helper.getLevel(), helper.absolutePos(TAP), helper.getBlockState(TAP));
		helper.assertTrue(tank(helper).amount() == POINT - 1, "less than a point");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void tapClosedAndRemoved(GameTestHelper helper) {
		openTap(helper, 100 * POINT);
		helper.setBlock(TAP, helper.getBlockState(TAP).setValue(XpTapBlock.POWERED, false));

		helper.runAfterDelay(10, () -> {
			helper.assertTrue(tank(helper).amount() == 100 * POINT, "closed tap drained");
			helper.useBlock(TAP);
			helper.assertTrue(helper.getBlockState(TAP).getValue(XpTapBlock.POWERED), "not toggled open");
		});
		helper.runAfterDelay(20, () -> {
			helper.assertTrue(tank(helper).amount() < 100 * POINT, "open tap did not drain");
			helper.setBlock(TANK, Blocks.AIR);
			helper.assertBlockPresent(Blocks.AIR, TAP);
			helper.assertItemEntityPresent(GrindworksBlocks.XP_TAP.asItem(), TAP, 2.0);
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void tapPlacement(GameTestHelper helper) {
		helper.setBlock(TANK, GrindworksBlocks.SMALL_TANK);
		place(helper, TANK, Direction.UP);
		place(helper, TANK, Direction.DOWN);
		helper.assertBlockPresent(Blocks.AIR, TANK.above());
		helper.assertBlockPresent(Blocks.AIR, TANK.below());

		BlockPos stone = new BlockPos(5, 3, 5);
		helper.setBlock(stone, Blocks.STONE);
		place(helper, stone, Direction.SOUTH);
		helper.assertBlockPresent(Blocks.AIR, stone.south());

		for (Direction side : Direction.Plane.HORIZONTAL) {
			place(helper, TANK, side);
			helper.assertBlockPresent(GrindworksBlocks.XP_TAP, TANK.relative(side));
			helper.assertTrue(helper.getBlockState(TANK.relative(side)).getValue(XpTapBlock.FACING) == side, "facing " + side);
		}

		// A tap facing up (e.g. from edited data): no crash, gone on the next neighbour update.
		helper.setBlock(TANK.above(), GrindworksBlocks.XP_TAP.defaultBlockState()
				.setValue(XpTapBlock.FACING, Direction.UP).setValue(XpTapBlock.POWERED, true));
		helper.runAfterDelay(5, () -> {
			helper.setBlock(TANK.above(2), Blocks.STONE);
			helper.assertBlockPresent(Blocks.AIR, TANK.above());
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void orbMendingAndMergeCount(GameTestHelper helper) {
		ServerPlayer player = playerOn(helper, TANK);
		ItemStack pickaxe = new ItemStack(Items.DIAMOND_PICKAXE);
		pickaxe.setDamageValue(10);
		pickaxe.enchant(helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT)
				.getOrThrow(Enchantments.MENDING), 1);
		player.setItemInHand(InteractionHand.MAIN_HAND, pickaxe);
		PlayerXp.setTotal(player, 0);

		FallingXpOrb orb = new FallingXpOrb(helper.getLevel(), player.getX(), player.getY(), player.getZ(), 17);
		orb.playerTouch(player);
		boolean mended = player.getMainHandItem().getDamageValue() == 0 && PlayerXp.total(player) == 12 && orb.isRemoved();

		FallingXpOrb merged = new FallingXpOrb(helper.getLevel(), player.getX(), player.getY(), player.getZ(), 5);
		merged.count = 3;

		for (int i = 0; i < 3; i++) {
			helper.assertTrue(!merged.isRemoved(), "removed early");
			player.takeXpDelay = 0;
			merged.playerTouch(player);
		}

		int total = PlayerXp.total(player);
		remove(helper, player);
		helper.assertTrue(mended && total == 27 && merged.isRemoved(), "mended " + mended + ", total " + total);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void hungerToXp(GameTestHelper helper) {
		helper.setBlock(TANK.below(), Blocks.STONE);
		helper.setBlock(TANK, GrindworksFluids.XP_FLUID.defaultFluidState().createLegacyBlock());
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);

		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getLevel().getGameTime() % XpFluidBlock.TRADE_INTERVAL == 0, "waiting for the trade tick");
			player.getFoodData().setFoodLevel(10);
			helper.getBlockState(TANK).entityInside(helper.getLevel(), helper.absolutePos(TANK), player);
			helper.assertTrue(player.getFoodData().getFoodLevel() == 9, "food " + player.getFoodData().getFoodLevel());
			helper.assertTrue(orbs(helper, TANK).stream().anyMatch(o -> o.getValue() == 1), "no orb");
		});
	}

	// Own batch, and done within one tick: the difficulty is shared by the whole world.
	@GameTest(template = EMPTY_STRUCTURE, batch = "xp_difficulty")
	public void noXpFromHungerOnPeaceful(GameTestHelper helper) {
		helper.setBlock(TANK.below(), Blocks.STONE);
		helper.setBlock(TANK, GrindworksFluids.XP_FLUID.defaultFluidState().createLegacyBlock());
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		MinecraftServer server = helper.getLevel().getServer();

		helper.succeedWhen(() -> {
			helper.assertTrue(helper.getLevel().getGameTime() % XpFluidBlock.TRADE_INTERVAL == 0, "waiting for the trade tick");
			Difficulty before = helper.getLevel().getDifficulty();
			player.getFoodData().setFoodLevel(10);

			try {
				server.setDifficulty(Difficulty.PEACEFUL, true);
				helper.getBlockState(TANK).entityInside(helper.getLevel(), helper.absolutePos(TANK), player);
				helper.assertTrue(player.getFoodData().getFoodLevel() == 10, "food " + player.getFoodData().getFoodLevel());
				helper.assertTrue(orbs(helper, TANK).isEmpty(), "orb on peaceful");
				server.setDifficulty(Difficulty.NORMAL, true);
				helper.getBlockState(TANK).entityInside(helper.getLevel(), helper.absolutePos(TANK), player);
				helper.assertTrue(player.getFoodData().getFoodLevel() == 9, "food " + player.getFoodData().getFoodLevel());
				helper.assertTrue(!orbs(helper, TANK).isEmpty(), "no orb on normal");
			} finally {
				server.setDifficulty(before, true);
			}
		});
	}

	private static FluidTankBlockEntity tank(GameTestHelper helper) {
		return (FluidTankBlockEntity) helper.getBlockEntity(TANK);
	}

	private static void openTap(GameTestHelper helper, long amount) {
		helper.setBlock(TANK, GrindworksBlocks.SMALL_TANK);
		TankTests.insert(tank(helper).storage(), GrindworksFluids.XP_FLUID, amount);
		helper.setBlock(TAP, GrindworksBlocks.XP_TAP.defaultBlockState()
				.setValue(XpTapBlock.FACING, Direction.SOUTH).setValue(XpTapBlock.POWERED, true));
	}

	private static void place(GameTestHelper helper, BlockPos against, Direction side) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(GrindworksBlocks.XP_TAP));
		BlockPos pos = helper.absolutePos(against);
		player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos), side, pos, false)));
	}

	private static List<ExperienceOrb> orbs(GameTestHelper helper, BlockPos pos) {
		return helper.getLevel().getEntitiesOfClass(ExperienceOrb.class, new AABB(helper.absolutePos(pos)).inflate(0.5));
	}

	@SuppressWarnings("removal")
	private static ServerPlayer playerOn(GameTestHelper helper, BlockPos pos) {
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		BlockPos at = helper.absolutePos(pos);
		player.teleportTo(at.getX() + 0.5, at.getY() + 1.0, at.getZ() + 0.5);
		return player;
	}

	private static void remove(GameTestHelper helper, ServerPlayer... players) {
		for (ServerPlayer player : players) {
			helper.getLevel().getServer().getPlayerList().remove(player);
		}
	}
}
