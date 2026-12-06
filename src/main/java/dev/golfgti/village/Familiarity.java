package dev.golfgti.village;

/**
 * What a woman of the Vanilla Unicorn or the streets makes of a guest by the emeralds he has left with her,
 * tipped or paid: a stranger, a familiar face, a regular. The better she knows him, the less she asks, and a
 * regular is greeted by name and danced for longer.
 */
public final class Familiarity {
	public static final int STRANGER = 0;
	public static final int FAMILIAR = 1;
	public static final int REGULAR = 2;
	/** Emeralds from which she knows him by sight, and from which he is a regular. */
	public static final int FAMILIAR_AT = 10;
	public static final int REGULAR_AT = 40;
	/** Nothing is counted past this, so that a sum cannot overflow. */
	public static final int CAP = 100_000;
	private static final int[] DISCOUNT = {0, 5, 15};

	private Familiarity() {
	}

	public static int tier(int emeralds) {
		return emeralds >= REGULAR_AT ? REGULAR : emeralds >= FAMILIAR_AT ? FAMILIAR : STRANGER;
	}

	/** Percent off what she asks, for a tier. */
	public static int discount(int tier) {
		return DISCOUNT[Math.floorMod(tier, DISCOUNT.length)];
	}

	/** What a price comes to for a tier: rounded to the nearest emerald, and never nothing. */
	public static int price(int base, int tier) {
		return Math.max(1, (base * (100 - discount(tier)) + 50) / 100);
	}

	/** A private dance is half as long again for a regular. */
	public static int danceTicks(int base, int tier) {
		return tier >= REGULAR ? base * 3 / 2 : base;
	}
}
