package com.navrelis.obscurasmobgrinder.grindwheel;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/** What the Mob Grindwheel attacks. The ids are saved; never renumber them. */
public enum TargetMode {
	EVERYTHING(0),
	SPARE_PETS(1),
	MONSTERS_ONLY(2);

	private final byte id;

	TargetMode(int id) {
		this.id = (byte) id;
	}

	public byte id() {
		return id;
	}

	/** Unknown ids read as {@link #EVERYTHING}. */
	public static TargetMode byId(int id) {
		return id == SPARE_PETS.id ? SPARE_PETS : id == MONSTERS_ONLY.id ? MONSTERS_ONLY : EVERYTHING;
	}

	public TargetMode next() {
		return byId((id + 1) % 3);
	}

	public boolean attacks(LivingEntity entity) {
		return switch (this) {
			case EVERYTHING -> true;
			case SPARE_PETS -> !(entity instanceof Player || entity instanceof AbstractVillager || entity instanceof ArmorStand
					|| entity.hasCustomName()
					|| entity instanceof OwnableEntity pet && pet.getOwnerUUID() != null
					// A horse can be tamed without an owner.
					|| entity instanceof AbstractHorse horse && horse.isTamed());
			case MONSTERS_ONLY -> entity instanceof Enemy && !entity.hasCustomName();
		};
	}
}
