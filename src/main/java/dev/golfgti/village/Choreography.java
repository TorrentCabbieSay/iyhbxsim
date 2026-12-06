package dev.golfgti.village;

/**
 * The moves a dancer makes at her pole and the order she has them in. There are eight, each lasting a whole
 * number of sways of the music, and each dancer has a routine of her own that strings some of them together:
 * the classic one goes through them all, the others lean on the spins and climbs, on the floor work, on the slow
 * ones.
 */
public final class Choreography {
	public static final int ROUND = 0, SPIN = 1, WAVE = 2, CLIMB = 3, TWERK = 4, LEAN = 5, FLOOR = 6, KNEEL = 7;
	public static final int CLASSIC = 0, ACROBAT = 1, FLOORWORK = 2, SULTRY = 3;
	public static final int COUNT = 4;
	/** Ticks each move lasts: a sway is 25, and the beat runs on unbroken from one into the next. */
	public static final int[] LENGTH = {200, 125, 150, 150, 150, 150, 200, 250};
	/** Degrees a tick each move goes round the pole. */
	public static final float[] SPEED = {2.25f, 9f, 1.2f, 3f, 0.8f, 1.6f, 0.8f, 0.5f};
	private static final int[][] ORDER = {
			{ROUND, SPIN, WAVE, CLIMB, TWERK, LEAN, FLOOR, KNEEL},
			{SPIN, CLIMB, LEAN, SPIN, CLIMB, WAVE},
			{ROUND, FLOOR, KNEEL, TWERK, FLOOR, KNEEL},
			{ROUND, WAVE, TWERK, LEAN, WAVE, TWERK}
	};

	private Choreography() {
	}

	public static int routine(int saved) {
		return Math.floorMod(saved, COUNT);
	}

	/** The moves of a routine, in order. */
	public static int[] order(int routine) {
		return ORDER[routine(routine)];
	}

	/** Ticks a routine takes to go through its moves once. */
	public static int cycle(int routine) {
		int cycle = 0;
		for (int move : order(routine)) {
			cycle += LENGTH[move];
		}
		return cycle;
	}

	/** Degrees round the pole a routine goes in one cycle. */
	public static float full(int routine) {
		float full = 0f;
		for (int move : order(routine)) {
			full += LENGTH[move] * SPEED[move];
		}
		return full;
	}
}
