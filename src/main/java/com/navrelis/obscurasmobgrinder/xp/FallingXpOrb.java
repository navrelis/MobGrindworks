package com.navrelis.obscurasmobgrinder.xp;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A vanilla experience orb that drops straight down; after a reload it is a plain orb. */
public class FallingXpOrb extends ExperienceOrb {
	public FallingXpOrb(Level level, double x, double y, double z, int value) {
		super(level, x, y, z, value);
		setDeltaMovement(Vec3.ZERO);
	}

	@Override
	public void tick() {
		super.tick();

		if (isRemoved()) {
			return;
		}

		setDeltaMovement(getDeltaMovement().add(0.0, -0.03, 0.0));
		AABB box = getBoundingBox();

		if (!level().noCollision(box)) {
			moveTowardsClosestSpace(getX(), (box.minY + box.maxY) / 2.0, getZ());
		}

		move(MoverType.SELF, getDeltaMovement());

		if (onGround()) {
			setDeltaMovement(getDeltaMovement().multiply(1.0, -0.9, 1.0));
		}
	}

	@Override
	public void playerTouch(Player player) {
		if (player instanceof ServerPlayer serverPlayer && player.takeXpDelay == 0) {
			player.takeXpDelay = 2;
			player.take(this, 1);
			int left = repairPlayerItems(serverPlayer, value);

			if (left > 0) {
				PlayerXp.setTotal(player, PlayerXp.total(player) + left);
			}

			if (--count <= 0) {
				discard();
			}
		}
	}
}
