package com.navrelis.obscurasmobgrinder.xp;

import net.minecraft.world.entity.player.Player;

/** A player's XP as one number of points. */
public final class PlayerXp {
	private PlayerXp() {
	}

	/** Points needed to reach {@code level} from 0. */
	public static int totalForLevel(int level) {
		if (level <= 16) {
			return level * level + 6 * level;
		}

		if (level <= 31) {
			return (int) (2.5 * level * level - 40.5 * level + 360);
		}

		return (int) (4.5 * level * level - 162.5 * level + 2220);
	}

	public static int total(Player player) {
		// The margin absorbs float error in the bar progress.
		return totalForLevel(player.experienceLevel)
				+ (int) Math.floor(player.experienceProgress * player.getXpNeededForNextLevel() + 0.001F);
	}

	/** Sets level, bar and total consistently, without level-up sound or score. */
	public static void setTotal(Player player, int total) {
		int points = Math.max(0, total);
		int level = 0;

		while (totalForLevel(level + 1) <= points) {
			level++;
		}

		player.experienceLevel = level;
		player.experienceProgress = (points - totalForLevel(level)) / (float) player.getXpNeededForNextLevel();
		player.totalExperience = points;
	}
}
