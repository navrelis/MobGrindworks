package com.navrelis.obscurasmobgrinder.spikes;

import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;

/** Mobs killed by iron spikes without player kill credit still drop their XP. */
public final class SpikesXpDropHandler {
	private SpikesXpDropHandler() {
	}

	public static void register() {
		ServerLivingEntityEvents.AFTER_DEATH.register(SpikesXpDropHandler::onDeath);
	}

	private static void onDeath(LivingEntity entity, DamageSource damageSource) {
		if (!(entity.level() instanceof ServerLevel serverLevel)) {
			return;
		}

		if (!damageSource.is(IronSpikesBlock.DAMAGE_TYPE)) {
			return;
		}

		if (entity instanceof Player) {
			return;
		}

		if (entity.getKillCredit() instanceof Player) {
			return;
		}

		if (entity.wasExperienceConsumed() || !entity.shouldDropExperience()
				|| !serverLevel.getGameRules().getBoolean(GameRules.RULE_DOMOBLOOT)) {
			return;
		}

		ExperienceOrb.award(serverLevel, entity.position(), entity.getExperienceReward(serverLevel, null));
	}
}
