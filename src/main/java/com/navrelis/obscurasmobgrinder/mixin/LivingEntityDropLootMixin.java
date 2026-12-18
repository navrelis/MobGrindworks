package com.navrelis.obscurasmobgrinder.mixin;

import com.navrelis.obscurasmobgrinder.grindwheel.HeadDrops;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Runs the head drop after the normal death loot. */
@Mixin(LivingEntity.class)
public abstract class LivingEntityDropLootMixin {

	@Shadow
	protected abstract boolean shouldDropLoot();

	@Inject(
			method = "dropAllDeathLoot(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/damagesource/DamageSource;)V",
			at = @At("TAIL")
	)
	private void obscuras_mob_grinder$headDrop(ServerLevel serverLevel, DamageSource damageSource, CallbackInfo ci) {
		HeadDrops.onDeathLoot((LivingEntity) (Object) this, serverLevel, damageSource, shouldDropLoot());
	}
}
