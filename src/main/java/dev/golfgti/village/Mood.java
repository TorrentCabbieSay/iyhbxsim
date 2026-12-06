package dev.golfgti.village;

/** How a woman of the club or the streets feels: what she was last tipped lifts it, and with nobody to tip her it sinks. */
public final class Mood {
	public static final int BORED = 0;
	public static final int CONTENT = 1;
	public static final int DELIGHTED = 2;
	/** Where she begins, the most there is, and the points below and from which she is bored and delighted. */
	public static final int START = 30;
	public static final int MAX = 100;
	public static final int BORED_BELOW = 12;
	public static final int DELIGHTED_AT = 50;
	public static final int PER_EMERALD = 8;
	/** Ticks to the loss of a point. */
	public static final int DECAY_EVERY = 200;

	private Mood() {
	}

	public static int tipped(int points, int emeralds) {
		return Math.min(MAX, points + Math.max(0, emeralds) * PER_EMERALD);
	}

	public static int decayed(int points) {
		return Math.max(0, points - 1);
	}

	public static int clamp(int points) {
		return Math.max(0, Math.min(MAX, points));
	}

	public static int of(int points) {
		return points < BORED_BELOW ? BORED : points >= DELIGHTED_AT ? DELIGHTED : CONTENT;
	}
}
