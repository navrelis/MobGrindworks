package com.navrelis.obscurasmobgrinder.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.particles.SimpleParticleType;

public class XpSparkleParticle extends TextureSheetParticle {
	protected XpSparkleParticle(ClientLevel level, double x, double y, double z) {
		super(level, x, y, z);
		// Callers already pass the raised spawn point.
		rCol = 0.8F + random.nextFloat() * 0.2F;
		gCol = 0.8F + random.nextFloat() * 0.2F;
		bCol = 0.0F;
		quadSize = 0.12F;
		// Particle.tick takes 0.04 * gravity per tick.
		gravity = 0.25F;
		// Squared, so that short lives are more common.
		float roll = random.nextFloat();
		lifetime = 8 + (int) (roll * roll * 33.0F);
	}

	@Override
	protected int getLightColor(float partialTick) {
		return LightTexture.FULL_BRIGHT;
	}

	@Override
	public ParticleRenderType getRenderType() {
		return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
	}

	public static class Provider implements ParticleProvider<SimpleParticleType> {
		private final SpriteSet sprites;

		public Provider(SpriteSet sprites) {
			this.sprites = sprites;
		}

		@Override
		public Particle createParticle(SimpleParticleType type, ClientLevel level, double x, double y, double z,
				double xSpeed, double ySpeed, double zSpeed) {
			// Spread around the source, up to half a block each way.
			XpSparkleParticle particle = new XpSparkleParticle(level,
					x + level.random.nextDouble() - 0.5, y, z + level.random.nextDouble() - 0.5);
			particle.pickSprite(sprites);
			return particle;
		}
	}
}
