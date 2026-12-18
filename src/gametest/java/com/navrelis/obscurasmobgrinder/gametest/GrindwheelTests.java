package com.navrelis.obscurasmobgrinder.gametest;

import java.util.List;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.network.chat.Component;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelMenu;
import com.navrelis.obscurasmobgrinder.grindwheel.TargetMode;
import com.navrelis.obscurasmobgrinder.MobGrindworks;
import com.navrelis.obscurasmobgrinder.config.ServerConfig;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelBlock;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelBlockEntity;
import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelFakePlayer;
import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.registry.GrindworksItems;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerWorldEvents;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.Set;
import java.util.UUID;

public class GrindwheelTests implements FabricGameTest {
	private static final BlockPos POS = new BlockPos(3, 2, 3);
	private static final BlockPos POWER = POS.below();
	private static final Vec3 ON_TOP = new Vec3(3.5, 3, 3.5);

	private static GrindwheelBlockEntity place(GameTestHelper helper) {
		helper.setBlock(POS, GrindworksBlocks.MOB_GRINDWHEEL);
		return helper.getBlockEntity(POS);
	}

	/** Places a redstone block under the grindwheel. */
	private static void power(GameTestHelper helper) {
		helper.setBlock(POWER, Blocks.REDSTONE_BLOCK);
	}

	private static <T extends Mob> T mob(GameTestHelper helper, EntityType<T> type, Vec3 at, float health) {
		T mob = helper.spawn(type, at);
		mob.setNoAi(true);
		// Keeps zombies from burning in daylight, which would be a death without a killer.
		mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.STONE_BUTTON));
		mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(Math.max(health, mob.getMaxHealth()));
		mob.setHealth(health);
		return mob;
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void zombieKillIsAPlayerKill(GameTestHelper helper) {
		place(helper);
		power(helper);
		LivingEntity zombie = mob(helper, EntityType.ZOMBIE, ON_TOP, 3);
		((Mob) zombie).setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.STICK));
		((Mob) zombie).setDropChance(EquipmentSlot.MAINHAND, 2.0F);

		helper.succeedWhen(() -> {
			helper.assertTrue(zombie.isDeadOrDying(), "zombie alive");
			helper.assertTrue(zombie.getKillCredit() instanceof GrindwheelFakePlayer, "no grindwheel kill credit");
			GrindwheelFakePlayer killer = (GrindwheelFakePlayer) zombie.getKillCredit();
			helper.assertValueEqual(killer.getGameProfile().getName(), "[Mob Grindwheel]", "name");
			helper.assertValueEqual(killer.getUUID(), GrindwheelFakePlayer.UNKNOWN_OWNER, "uuid");
			helper.assertItemEntityPresent(Items.STICK, POS, 4);
			helper.assertTrue(!helper.getEntities(EntityType.EXPERIENCE_ORB).isEmpty(), "no XP");
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void mobAgainstASideIsHit(GameTestHelper helper) {
		place(helper);
		power(helper);
		// The west-facing box starts 3/16 in; a pig pressed against it ends there.
		helper.setBlock(POS, GrindworksBlocks.MOB_GRINDWHEEL.defaultBlockState()
				.setValue(GrindwheelBlock.FACING, Direction.WEST).setValue(GrindwheelBlock.POWERED, true));
		LivingEntity pig = mob(helper, EntityType.PIG, new Vec3(3 + 3.0 / 16 - 0.45, 2.2, 3.5), 40);
		helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < 40, "not hit"));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void beheadingTenAlwaysGivesTheHead(GameTestHelper helper) {
		place(helper).setItem(5, new ItemStack(GrindworksItems.GRINDWHEEL_BEHEADING_UPGRADE, 10));
		power(helper);

		for (int i = 0; i < 8; i++) {
			mob(helper, EntityType.ZOMBIE, ON_TOP, 1);
		}

		helper.succeedWhen(() -> helper.assertItemEntityCountIs(Items.ZOMBIE_HEAD, POS, 4, 8));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void beheadingZeroNeverGivesTheHead(GameTestHelper helper) {
		place(helper);
		power(helper);

		for (int i = 0; i < 8; i++) {
			mob(helper, EntityType.ZOMBIE, ON_TOP, 1);
		}

		helper.runAfterDelay(40, () -> {
			helper.assertEntityNotPresent(EntityType.ZOMBIE);
			helper.assertItemEntityCountIs(Items.ZOMBIE_HEAD, POS, 4, 0);
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void beheadedPlayerGivesTheirHead(GameTestHelper helper) {
		place(helper).setItem(5, new ItemStack(GrindworksItems.GRINDWHEEL_BEHEADING_UPGRADE, 10));
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		player.setGameMode(GameType.SURVIVAL);
		Vec3 at = helper.absoluteVec(ON_TOP);
		player.teleportTo(at.x, at.y, at.z);
		mode(helper.getBlockEntity(POS), TargetMode.EVERYTHING);

		// A fresh server player is protected for 60 ticks, and a mock one is never ticked.
		for (int i = 0; i < 61; i++) {
			player.tick();
		}

		player.setHealth(1);
		MinecraftServer server = helper.getLevel().getServer();
		boolean pvp = server.isPvpAllowed();
		server.setPvpAllowed(true);
		power(helper);
		helper.runAfterDelay(20, () -> {
			server.setPvpAllowed(pvp);
			server.getPlayerList().remove(player);
			helper.assertItemEntityPresent(Items.PLAYER_HEAD, POS, 4);
			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void everySwingIsFullStrength(GameTestHelper helper) {
		CompoundTag tag = new CompoundTag();
		tag.putUUID("owner", UUID.randomUUID());
		place(helper).loadWithComponents(tag, helper.getLevel().registryAccess());
		power(helper);
		LivingEntity cow = mob(helper, EntityType.COW, ON_TOP, 100);
		float[] health = {100};
		LivingEntity[] attacker = {null};
		int[] hits = {0};

		helper.onEachTick(() -> {
			if (cow.getHealth() == health[0]) {
				return;
			}

			helper.assertValueEqual(health[0] - cow.getHealth(), 4.0F, "damage of swing " + (hits[0] + 1));
			health[0] = cow.getHealth();
			LivingEntity by = cow.getLastHurtByMob();
			helper.assertTrue(by instanceof GrindwheelFakePlayer, "no attacker");
			helper.assertValueEqual(((GrindwheelFakePlayer) by).getGameProfile().getName(), "Mob Grindwheel", "name");
			helper.assertValueEqual(by.getUUID(), tag.getUUID("owner"), "uuid");
			helper.assertTrue(attacker[0] == null || attacker[0] == by, "fake player not kept");
			helper.assertTrue(by.getMainHandItem().isEmpty(), "blade not removed");
			attacker[0] = by;

			if (++hits[0] == 3) {
				helper.succeed();
			}
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void upgradesAreCappedByTheConfig(GameTestHelper helper) {
		place(helper).setItem(0, new ItemStack(GrindworksItems.GRINDWHEEL_SHARPNESS_UPGRADE, 64));
		power(helper);
		LivingEntity cow = mob(helper, EntityType.COW, ON_TOP, 1000);
		float expected = 4 + 5 * ServerConfig.grindwheelMaxUpgrades() + 0.5F;

		helper.succeedWhen(() -> {
			helper.assertTrue(cow.getHealth() < 1000, "not hit");
			float damage = 1000 - cow.getHealth();
			helper.assertTrue(damage % expected == 0, "damage " + damage + ", expected " + expected);
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void redstoneDelaysOnlyTheStop(GameTestHelper helper) {
		GrindwheelBlockEntity grindwheel = place(helper);
		power(helper);
		helper.assertBlockProperty(POS, GrindwheelBlock.POWERED, true);

		helper.startSequence()
				.thenExecuteAfter(2, () -> {
					helper.assertTrue(grindwheel.isRunning(), "not running");
					helper.setBlock(POWER, Blocks.AIR);
				})
				.thenExecuteAfter(2, () -> helper.assertBlockProperty(POS, GrindwheelBlock.POWERED, true))
				.thenExecuteAfter(5, () -> {
					helper.assertBlockProperty(POS, GrindwheelBlock.POWERED, false);
					helper.assertTrue(!grindwheel.isRunning(), "still running");
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void placementSetsFacingPowerAndOwner(GameTestHelper helper) {
		helper.setBlock(POS.below(), Blocks.STONE);
		helper.setBlock(POS.east(), Blocks.REDSTONE_BLOCK);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		ItemStack stack = new ItemStack(GrindworksItems.MOB_GRINDWHEEL);
		player.setItemInHand(InteractionHand.MAIN_HAND, stack);
		BlockPos below = helper.absolutePos(POS.below());
		stack.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(below).add(0, 0.5, 0), Direction.UP, below, false)));

		helper.assertBlockProperty(POS, GrindwheelBlock.FACING, Direction.UP);
		helper.assertBlockProperty(POS, GrindwheelBlock.POWERED, true);
		GrindwheelBlockEntity grindwheel = helper.getBlockEntity(POS);
		helper.assertValueEqual(grindwheel.owner(), player.getUUID(), "owner");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void automationTakesOnlyMatchingUpgrades(GameTestHelper helper) {
		GrindwheelBlockEntity grindwheel = place(helper);
		int max = ServerConfig.grindwheelMaxUpgrades();
		Storage<ItemVariant> storage = ItemStorage.SIDED.find(helper.getLevel(), helper.absolutePos(POS), Direction.DOWN);
		ItemVariant sharpness = ItemVariant.of(GrindworksItems.GRINDWHEEL_SHARPNESS_UPGRADE);
		ItemVariant looting = ItemVariant.of(GrindworksItems.GRINDWHEEL_LOOTING_UPGRADE);

		try (Transaction transaction = Transaction.openOuter()) {
			helper.assertValueEqual(storage.insert(sharpness, 100, transaction), (long) max, "sharpness inserted");
			helper.assertValueEqual(storage.insert(looting, 1, transaction), 1L, "looting inserted");
			helper.assertValueEqual(storage.insert(ItemVariant.of(Items.DIRT), 1, transaction), 0L, "dirt inserted");
			helper.assertValueEqual(storage.extract(sharpness, 3, transaction), 3L, "extracted");
			transaction.commit();
		}

		helper.assertValueEqual(grindwheel.getItem(0).getCount(), max - 3, "slot 0");
		helper.assertTrue(grindwheel.getItem(1).is(GrindworksItems.GRINDWHEEL_LOOTING_UPGRADE), "slot 1");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void contentsDropOnBreak(GameTestHelper helper) {
		place(helper).setItem(5, new ItemStack(GrindworksItems.GRINDWHEEL_BEHEADING_UPGRADE, 4));
		helper.destroyBlock(POS);
		helper.succeedWhen(() -> helper.assertItemEntityCountIs(GrindworksItems.GRINDWHEEL_BEHEADING_UPGRADE, POS, 3, 4));
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void saveRoundTripAndLeanClientData(GameTestHelper helper) {
		HolderLookup.Provider registries = helper.getLevel().registryAccess();
		CompoundTag tag = new CompoundTag();
		UUID owner = UUID.randomUUID();
		tag.putBoolean("running", true);
		tag.putUUID("owner", owner);
		GrindwheelBlockEntity first = place(helper);
		first.loadWithComponents(tag, registries);
		first.setItem(3, new ItemStack(GrindworksItems.GRINDWHEEL_SMITE_UPGRADE, 7));

		GrindwheelBlockEntity second = new GrindwheelBlockEntity(first.getBlockPos(), first.getBlockState());
		second.loadWithComponents(first.saveWithoutMetadata(registries), registries);
		helper.assertTrue(second.isRunning(), "running");
		helper.assertValueEqual(second.owner(), owner, "owner");
		helper.assertValueEqual(second.getItem(3).getCount(), 7, "smite");

		CompoundTag client = first.getUpdateTag(registries);
		helper.assertValueEqual(client.getAllKeys(), Set.of("running", "targets"), "client keys");
		second.loadWithComponents(client, registries);
		helper.assertValueEqual(second.getItem(3).getCount(), 7, "smite after client data");
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void everythingAttacksAll(GameTestHelper helper) {
		targets(helper, TargetMode.EVERYTHING, true, true, true, true, true);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void sparePetsSparesPetsVillagersAndNames(GameTestHelper helper) {
		targets(helper, TargetMode.SPARE_PETS, true, true, false, false, false);
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void monstersOnlyAttacksUnnamedMonsters(GameTestHelper helper) {
		targets(helper, TargetMode.MONSTERS_ONLY, true, false, false, false, false);
	}

	/** All five stand on one grindwheel; fire aspect and sweeping must not reach the spared ones. */
	private static void targets(GameTestHelper helper, TargetMode mode, boolean zombie, boolean cow, boolean wolf,
			boolean villager, boolean named) {
		GrindwheelBlockEntity grindwheel = place(helper);
		mode(grindwheel, mode);
		grindwheel.setItem(2, new ItemStack(GrindworksItems.GRINDWHEEL_FIRE_ASPECT_UPGRADE, 2));
		Wolf tamed = mob(helper, EntityType.WOLF, ON_TOP, 200);
		tamed.setTame(true, false);
		tamed.setOwnerUUID(UUID.randomUUID());
		Mob tagged = mob(helper, EntityType.ZOMBIE, ON_TOP, 200);
		tagged.setCustomName(Component.literal("Bob"));
		List<Mob> mobs = List.of(mob(helper, EntityType.ZOMBIE, ON_TOP, 200), mob(helper, EntityType.COW, ON_TOP, 200), tamed,
				mob(helper, EntityType.VILLAGER, ON_TOP, 200), tagged);
		boolean[] attacked = {zombie, cow, wolf, villager, named};
		power(helper);

		helper.runAfterDelay(30, () -> {
			for (int i = 0; i < attacked.length; i++) {
				Mob target = mobs.get(i);
				helper.assertValueEqual(target.getHealth() < 200, attacked[i], i + " " + target.getType() + " hurt");
				helper.assertTrue(attacked[i] || !target.isOnFire(), i + " burns");
			}

			helper.succeed();
		});
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void sparePetsSparesPlayersHorsesAndArmorStands(GameTestHelper helper) {
		Horse horse = mob(helper, EntityType.HORSE, ON_TOP, 100);
		// Tamed without an owner, as a command can make it.
		horse.setTamed(true);
		ArmorStand stand = helper.spawn(EntityType.ARMOR_STAND, ON_TOP);
		ServerPlayer player = helper.makeMockServerPlayerInLevel();
		helper.assertFalse(TargetMode.SPARE_PETS.attacks(horse), "horse");
		helper.assertFalse(TargetMode.SPARE_PETS.attacks(stand), "armor stand");
		helper.assertFalse(TargetMode.SPARE_PETS.attacks(player), "player");
		helper.assertTrue(TargetMode.EVERYTHING.attacks(player), "player not attacked by everything");
		helper.getLevel().getServer().getPlayerList().remove(player);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void targetModeDefaultsButtonAndSaving(GameTestHelper helper) {
		HolderLookup.Provider registries = helper.getLevel().registryAccess();
		GrindwheelBlockEntity first = place(helper);
		helper.assertValueEqual(first.targetMode(), TargetMode.SPARE_PETS, "new block");

		for (TargetMode expected : new TargetMode[] {TargetMode.MONSTERS_ONLY, TargetMode.EVERYTHING, TargetMode.SPARE_PETS}) {
			first.pressButton(GrindwheelMenu.BUTTON_TARGETS);
			helper.assertValueEqual(first.targetMode(), expected, "after the button");
			GrindwheelBlockEntity second = new GrindwheelBlockEntity(first.getBlockPos(), first.getBlockState());
			second.loadWithComponents(first.saveWithoutMetadata(registries), registries);
			helper.assertValueEqual(second.targetMode(), expected, "saved");
			second.loadWithComponents(first.getUpdateTag(registries), registries);
			helper.assertValueEqual(second.targetMode(), expected, "client data");
		}

		// Data without the key gets the safe default.
		first.loadWithComponents(new CompoundTag(), registries);
		helper.assertValueEqual(first.targetMode(), TargetMode.SPARE_PETS, "without the key");
		helper.succeed();
	}

	private static void mode(GrindwheelBlockEntity grindwheel, TargetMode mode) {
		for (int i = 0; i < TargetMode.values().length && grindwheel.targetMode() != mode; i++) {
			grindwheel.pressButton(GrindwheelMenu.BUTTON_TARGETS);
		}
	}

	// Alone in its batch: unloading releases the attackers of every grindwheel in the level.
	@GameTest(template = EMPTY_STRUCTURE, batch = "grindwheel_unload")
	public void levelUnloadReleasesFakePlayers(GameTestHelper helper) {
		place(helper);
		power(helper);
		mob(helper, EntityType.COW, ON_TOP, 100);

		helper.succeedWhen(() -> {
			helper.assertTrue(GrindwheelFakePlayer.cached(helper.getLevel()) > 0, "nothing cached");
			ServerWorldEvents.UNLOAD.invoker().onWorldUnload(helper.getLevel().getServer(), helper.getLevel());
			helper.assertValueEqual(GrindwheelFakePlayer.cached(helper.getLevel()), 0, "cached after unload");
		});
	}
}
