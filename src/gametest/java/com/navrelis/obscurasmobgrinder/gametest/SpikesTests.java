package com.navrelis.obscurasmobgrinder.gametest;

import com.navrelis.obscurasmobgrinder.registry.GrindworksBlocks;
import com.navrelis.obscurasmobgrinder.spikes.IronSpikesBlock;
import net.fabricmc.fabric.api.gametest.v1.FabricGameTest;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.monster.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;

public class SpikesTests implements FabricGameTest {
	private static final BlockPos SPIKES = new BlockPos(3, 1, 3);

	@GameTest(template = EMPTY_STRUCTURE)
	public void hurtsWithSpikeDamage(GameTestHelper helper) {
		helper.setBlock(SPIKES, GrindworksBlocks.IRON_SPIKES);
		Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, SPIKES.above());
		helper.startSequence()
				.thenWaitUntil(() -> helper.assertTrue(pig.getHealth() < pig.getMaxHealth(), "not hurt"))
				.thenExecute(() -> {
					helper.assertTrue(pig.getHealth() == 5, "health " + pig.getHealth());
					helper.assertTrue(pig.getLastDamageSource().is(IronSpikesBlock.DAMAGE_TYPE), "wrong type");
					helper.assertTrue(pig.getLastDamageSource().getEntity() == null, "has an attacker");
				})
				.thenSucceed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void deathDropsXpWithoutPlayer(GameTestHelper helper) {
		helper.setBlock(SPIKES, GrindworksBlocks.IRON_SPIKES);
		Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, SPIKES);
		husk.setHealth(1);
		kill(helper, husk);
		assertXp(helper, 5);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void babyDropsNoXp(GameTestHelper helper) {
		helper.setBlock(SPIKES, GrindworksBlocks.IRON_SPIKES);
		Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, SPIKES);
		pig.setBaby(true);
		pig.setHealth(1);
		kill(helper, pig);
		assertXp(helper, 0);
		helper.succeed();
	}

	@GameTest(template = EMPTY_STRUCTURE)
	public void playerKillCreditDropsXpOnce(GameTestHelper helper) {
		helper.setBlock(SPIKES, GrindworksBlocks.IRON_SPIKES);
		Husk husk = helper.spawnWithNoFreeWill(EntityType.HUSK, SPIKES);
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		husk.hurt(helper.getLevel().damageSources().playerAttack(player), 1);
		husk.setHealth(1);
		kill(helper, husk);
		assertXp(helper, 5);
		helper.succeed();
	}

	private static void kill(GameTestHelper helper, LivingEntity entity) {
		helper.getBlockState(SPIKES).entityInside(helper.getLevel(), helper.absolutePos(SPIKES), entity);
		helper.assertTrue(entity.isDeadOrDying(), "survived");
	}

	private static void assertXp(GameTestHelper helper, int expected) {
		int xp = 0;

		for (ExperienceOrb orb : helper.getLevel().getEntitiesOfClass(ExperienceOrb.class,
				new AABB(helper.absolutePos(SPIKES)).inflate(2))) {
			// Equal orbs may have merged.
			CompoundTag tag = new CompoundTag();
			orb.addAdditionalSaveData(tag);
			xp += orb.getValue() * tag.getInt("Count");
		}

		helper.assertTrue(xp == expected, "xp " + xp + ", expected " + expected);
	}
}
