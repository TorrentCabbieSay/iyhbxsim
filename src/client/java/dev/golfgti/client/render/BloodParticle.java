package dev.golfgti.client.render;

import dev.golfgti.client.config.GolfGtiConfig;
import net.fabricmc.fabric.api.client.particle.v1.FabricSpriteProvider;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleFactory;
import net.minecraft.client.particle.ParticleTextureSheet;
import net.minecraft.client.particle.SpriteBillboardParticle;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.particle.SimpleParticleType;

/**
 * Blood thrown by a blow. Most of it is single drops, long streaks while they are fast and round beads as they
 * slow; some is a string of beads that breaks up and thins to a mist as it flies; some is only a puff of mist.
 * Where a drop comes down it leaves a spot on the ground.
 */
public class BloodParticle extends SpriteBillboardParticle {
	private static final int BEAD = 0;
	private static final int DROP = 1;
	private static final int STREAK = 2;
	private static final int STRING = 3;
	private static final int BREAKUP = 4;
	private static final int MIST = 5;

	private static final int KIND_DROP = 0;
	private static final int KIND_STRING = 1;
	private static final int KIND_MIST = 2;

	private final FabricSpriteProvider sprites;
	private final int kind;
	private final float spot;
	private float facing;

	private BloodParticle(ClientWorld world, double x, double y, double z, double vx, double vy, double vz, FabricSpriteProvider sprites) {
		super(world, x, y, z);
		this.sprites = sprites;
		this.velocityX = vx;
		// What is thrown out by a blow goes up before it comes down
		this.velocityY = vy + Math.sqrt(vx * vx + vz * vz) * 0.6;
		this.velocityZ = vz;
		float roll = this.random.nextFloat();
		this.kind = roll < 0.62f ? KIND_DROP : roll < 0.84f ? KIND_STRING : KIND_MIST;
		float size = 0.03f + this.random.nextFloat() * 0.045f;
		this.spot = size;
		this.collidesWithWorld = this.kind != KIND_MIST;
		this.gravityStrength = this.kind == KIND_MIST ? 0.15f : 1f;
		this.velocityMultiplier = this.kind == KIND_MIST ? 0.88f : 0.98f;
		if (this.kind == KIND_MIST) {
			this.scale = size * 2.4f;
			this.maxAge = 12 + this.random.nextInt(8);
			this.angle = this.random.nextFloat() * 6.2832f;
			this.prevAngle = this.angle;
		} else {
			this.scale = size * 1.7f;
			this.maxAge = (this.kind == KIND_STRING ? 24 : 40) + this.random.nextInt(20);
		}
		setSprite(sprites.getSprite(frame(), MIST));
	}

	private int frame() {
		if (this.kind == KIND_MIST) {
			return MIST;
		}
		if (this.kind == KIND_STRING) {
			float age = (float) this.age / this.maxAge;
			return age < 0.4f ? STRING : age < 0.75f ? BREAKUP : MIST;
		}
		double speed = Math.sqrt(this.velocityX * this.velocityX + this.velocityY * this.velocityY + this.velocityZ * this.velocityZ);
		return speed > 0.3 ? STREAK : speed > 0.14 ? DROP : BEAD;
	}

	@Override
	public void tick() {
		super.tick();
		if (this.dead) {
			return;
		}
		if (this.onGround && this.kind != KIND_MIST) {
			BloodSpots.add(this.world, this.x, this.y, this.z, this.spot * (2.2f + this.random.nextFloat() * 2.4f));
			markDead();
			return;
		}
		setSprite(this.sprites.getSprite(frame(), MIST));
		float left = 1f - (float) this.age / this.maxAge;
		this.alpha = Math.min(1f, left * 4f);
		if (this.kind == KIND_MIST) {
			this.scale *= 1.05f;
			this.alpha *= 0.6f;
		}
	}

	@Override
	public void buildGeometry(VertexConsumer consumer, Camera camera, float tickDelta) {
		if (this.kind != KIND_MIST) {
			this.facing = Streak.roll(camera, this.velocityX, this.velocityY, this.velocityZ, this.facing);
			this.angle = this.facing;
			this.prevAngle = this.facing;
		}
		super.buildGeometry(consumer, camera, tickDelta);
	}

	@Override
	public ParticleTextureSheet getType() {
		return ParticleTextureSheet.PARTICLE_SHEET_TRANSLUCENT;
	}

	public record Factory(FabricSpriteProvider sprites) implements ParticleFactory<SimpleParticleType> {
		@Override
		public Particle createParticle(SimpleParticleType type, ClientWorld world, double x, double y, double z, double vx, double vy, double vz) {
			if (!GolfGtiConfig.get().particles.keep(world.random)) {
				return null;
			}
			return new BloodParticle(world, x, y, z, vx, vy, vz, this.sprites);
		}
	}
}
