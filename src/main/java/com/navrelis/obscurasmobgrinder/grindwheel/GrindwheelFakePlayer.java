package com.navrelis.obscurasmobgrinder.grindwheel;

import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.scores.PlayerTeam;
import org.jetbrains.annotations.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** The grindwheel attacker: immune to everything, never a target. Created and cached within this package. */
public final class GrindwheelFakePlayer extends FakePlayer {

	/** Profile id of a grindwheel whose placer is unknown. */
	public static final UUID UNKNOWN_OWNER = UUID.fromString("42d9c966-b93e-4e50-9dc5-f92011ec72d2");
	private static final Map<ServerLevel, Map<GameProfile, GrindwheelFakePlayer>> CACHE = new HashMap<>();

	private GrindwheelFakePlayer(ServerLevel level, GameProfile profile) {
		super(level, profile);
	}

	/** The kept attacker of this dimension and owner. */
	static GrindwheelFakePlayer of(ServerLevel level, @Nullable UUID owner) {
		// The name differs from the owner's so it never equals the real profile.
		GameProfile profile = owner != null
				? new GameProfile(owner, "Mob Grindwheel")
				: new GameProfile(UNKNOWN_OWNER, "[Mob Grindwheel]");
		return CACHE.computeIfAbsent(level, key -> new HashMap<>())
				.computeIfAbsent(profile, key -> new GrindwheelFakePlayer(level, key));
	}

	static void release(ServerLevel level) {
		CACHE.remove(level);
	}

	static void releaseAll() {
		CACHE.clear();
	}

	/** How many attackers are kept for a level. */
	public static int cached(ServerLevel level) {
		return CACHE.getOrDefault(level, Map.of()).size();
	}

	/** One full-strength vanilla melee attack with the blade, which is taken back afterwards. */
	void swing(ItemStack blade, LivingEntity target) {
		setItemInHand(InteractionHand.MAIN_HAND, blade);
		detectEquipmentUpdates(); // applies the blade's attributes; this player is never ticked
		attackStrengthTicker = 1000;
		attack(target);
		setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		detectEquipmentUpdates();
	}

	@Override
	public PlayerTeam getTeam() {
		return null;
	}

	@Override
	public boolean canBeAffected(MobEffectInstance effect) {
		return false;
	}

	@Override
	public boolean hurt(DamageSource source, float amount) {
		return false;
	}

	@Override
	public boolean isInvulnerableTo(DamageSource source) {
		return true;
	}

	@Override
	public boolean isAttackable() {
		return false;
	}

	@Override
	public boolean isPickable() {
		return false;
	}

	@Override
	public boolean isPushable() {
		return false;
	}

	@Override
	public boolean canBeSeenAsEnemy() {
		return false;
	}

	@Override
	public void die(DamageSource source) {
	}
}
