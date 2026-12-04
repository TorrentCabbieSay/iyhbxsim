package dev.golfgti.client.render;

import dev.golfgti.client.config.GolfGtiConfig;
import net.fabricmc.fabric.api.client.particle.v1.FabricSpriteProvider;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;

/** A thrown droplet of water or clod of earth (or clump of snow) that falls and is gone when it lands. */
public class DropletParticle extends SpriteBillboardParticle {
	private final boolean clod;

	private DropletParticle(ClientWorld world, double x, double y, double z, double vx, double vy, double vz,
			FabricSpriteProvider sprites, boolean clod) {
		super(world, x, y, z);
		this.clod = clod;
		this.velocityX = vx;
		this.velocityY = vy;
		this.velocityZ = vz;
		this.collidesWithWorld = true;
		this.gravityStrength = 1f;
		this.velocityMultiplier = 0.98f;
		setSprite(sprites.getSprite(this.random));
		if (clod) {
			this.scale = 0.045f + this.random.nextFloat() * 0.05f;
			this.maxAge = 22 + this.random.nextInt(16);
			int rgb = SmokeParticle.groundColour(world, x, y, z);
			float tone = 0.8f + this.random.nextFloat() * 0.3f;
			setColor((rgb >> 16 & 255) / 255f * tone, (rgb >> 8 & 255) / 255f * tone, (rgb & 255) / 255f * tone);
			this.angle = this.random.nextFloat() * 6.2832f;
			this.prevAngle = this.angle;
		} else {
			this.scale = 0.03f + this.random.nextFloat() * 0.03f;
			this.maxAge = 12 + this.random.nextInt(10);
			setColor(0.85f, 0.93f, 1f);
			this.alpha = 0.85f;
		}
	}

	@Override
	public void tick() {
		this.prevAngle = this.angle;
		super.tick();
		if (this.onGround) {
			markDead();
		} else if (this.clod) {
			this.angle += 0.3f;
		}
	}

	@Override
	public ParticleTextureSheet getType() {
		return this.clod ? ParticleTextureSheet.PARTICLE_SHEET_OPAQUE : ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
	}

	public record Factory(FabricSpriteProvider sprites, boolean clod) implements ParticleFactory<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType type, ClientWorld world, double x, double y, double z, double vx, double vy, double vz) {
			if (!GolfGtiConfig.get().particles.keep(world.random)) {
				return null;
			}
			return new DropletParticle(world, x, y, z, vx, vy, vz, this.sprites, this.clod);
		}
	}
}
