package dev.golfgti.entity;

import dev.golfgti.GolfGti;
import java.util.Iterator;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.MathHelper;

/**
 * Whoever a vehicle has hurt but not killed goes on bleeding for a while: drops fall from them as they go, leaving a
 * trail, and a creature is slowed by its wound until it has closed.
 */
public final class Wounds {
	/** The age of each of the wounded at which the bleeding stops. */
	private static final Map<LivingEntity, Integer> UNTIL = new WeakHashMap<>();

	private Wounds() {
	}

	/** How long a wound from this much harm bleeds, in ticks: from ten seconds to a minute. */
	static int duration(float harm) {
		return MathHelper.clamp((int) (120 + harm * 40), 200, 1200);
	}

	public static void open(LivingEntity body, float harm) {
		if (harm < 1.5f || !body.isAlive() || !(body.getWorld() instanceof ServerWorld)) {
			return;
		}
		int ticks = duration(harm);
		UNTIL.merge(body, body.age + ticks, Math::max);
		if (!(body instanceof PlayerEntity)) {
			// It limps: slower than it was for as long as it bleeds
			body.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOWNESS, ticks, 0, false, false));
		}
	}

	public static void tick(ServerWorld world) {
		if (UNTIL.isEmpty() || world.getTime() % 4 != 0) {
			return;
		}
		for (Iterator<Map.Entry<LivingEntity, Integer>> it = UNTIL.entrySet().iterator(); it.hasNext();) {
			Map.Entry<LivingEntity, Integer> entry = it.next();
			LivingEntity body = entry.getKey();
			if (body == null || !body.isAlive() || body.age >= entry.getValue()) {
				it.remove();
				continue;
			}
			// A drop every fifth of a second at first, fewer as the wound closes
			int left = entry.getValue() - body.age;
			if (body.getWorld() == world && (left > 300 || world.getTime() % 12 == 0) && !body.isTouchingWater()) {
				world.spawnParticles(GolfGti.BLOOD, body.getX(), body.getY() + body.getHeight() * 0.45, body.getZ(), 1, body.getWidth() * 0.2, 0.05, body.getWidth() * 0.2, 0.01);
			}
		}
	}
}
