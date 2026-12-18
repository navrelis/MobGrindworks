package com.navrelis.obscurasmobgrinder.mixin;

import com.navrelis.obscurasmobgrinder.grindwheel.GrindwheelFakePlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.monster.Zombie;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A zombie hurt by the grindwheel takes the damage but never calls reinforcements. */
@Mixin(Zombie.class)
public abstract class ZombieReinforcementMixin {

	/** The first {@code getTarget} call opens the reinforcement logic, after the damage was taken. */
	@Inject(
			method = "hurt",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/monster/Zombie;getTarget()Lnet/minecraft/world/entity/LivingEntity;"),
			cancellable = true
	)
	private void obscuras_mob_grinder$noReinforcements(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
		if (source.getEntity() instanceof GrindwheelFakePlayer) {
			cir.setReturnValue(true);
		}
	}
}
