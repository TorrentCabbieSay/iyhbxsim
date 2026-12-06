package dev.golfgti.village;

import java.util.ArrayList;
import java.util.List;

/**
 * What a woman says, as the keys of the lang files: by what is happening, how she is made, how she feels and
 * how well she knows the one she says it to. Each is a line of three, so that she does not say the same twice.
 */
public final class Lines {
	public static final int PLAYFUL = 0;
	public static final int COOL = 1;
	public static final int SHY = 2;
	public static final String[] PERSONALITIES = {"playful", "cool", "shy"};
	public static final int VARIANTS = 3;

	/** What there is to say something to. */
	public enum Situation {
		GREET, TIP, BUSY, DANCE_END, SERVICE_END
	}

	private Lines() {
	}

	public static int personality(int saved) {
		return Math.floorMod(saved, PERSONALITIES.length);
	}

	/** Which set of lines of a personality it is: greeting a regular, a bored one, a delighted tip and so on. */
	public static String kind(Situation situation, int mood, int tier) {
		return switch (situation) {
			case GREET -> tier >= Familiarity.REGULAR ? "greet_regular" : mood == Mood.BORED ? "greet_bored" : "greet";
			case TIP -> mood == Mood.DELIGHTED ? "tip_happy" : "tip";
			case BUSY -> "busy";
			case DANCE_END -> "dance_end";
			case SERVICE_END -> "service_end";
		};
	}

	/** The variant after the last said, from a roll of 0 to VARIANTS - 2: never the one just said. */
	public static int next(int last, int roll) {
		return Math.floorMod(last + 1 + roll, VARIANTS);
	}

	public static String key(String kind, int personality, int variant) {
		return "line.golfgti." + kind + "." + PERSONALITIES[personality(personality)] + "." + Math.floorMod(variant, VARIANTS);
	}

	public static String key(Situation situation, int personality, int mood, int tier, int variant) {
		return key(kind(situation, mood, tier), personality, variant);
	}

	/** Every kind there is, for checking that each has its lines. */
	public static List<String> kinds() {
		return List.of("greet", "greet_bored", "greet_regular", "tip", "tip_happy", "busy", "dance_end", "service_end");
	}

	public static List<String> allKeys() {
		List<String> keys = new ArrayList<>();
		for (String kind : kinds()) {
			for (int personality = 0; personality < PERSONALITIES.length; personality++) {
				for (int variant = 0; variant < VARIANTS; variant++) {
					keys.add(key(kind, personality, variant));
				}
			}
		}
		return keys;
	}
}
