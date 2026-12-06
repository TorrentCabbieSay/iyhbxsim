package dev.golfgti.village;

import java.util.UUID;
import net.minecraft.entity.Entity;

/** Who a villager is, told from its id: the same on the server and on every client, and for good. */
public final class Person {
	private Person() {
	}

	public static int bits(Entity entity) {
		UUID uuid = entity.getUuid();
		long id = uuid.getLeastSignificantBits() ^ uuid.getMostSignificantBits();
		return (int) ((id * 0x9E3779B97F4A7C15L) >>> 40);
	}

	public static boolean female(Entity entity) {
		return entity instanceof DancerEntity || (bits(entity) & 1) != 0;
	}

	/** One grown villager in five is old. */
	public static boolean elder(Entity entity) {
		return (bits(entity) >>> 1 & 0xFF) % 5 == 0;
	}
}
