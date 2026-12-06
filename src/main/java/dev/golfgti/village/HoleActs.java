package dev.golfgti.village;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The acts at the opening of a stall panel: she is bent over on the far side, backed up to it, and he stands on his
 * side. Everything is reckoned along one line, "before", from the front face of the panel towards her, in blocks: the
 * panel is {@link #THICK} thick, the point where the two meet is {@link #CONTACT} before its front face and
 * {@link #CROTCH} high, whoever she is and whatever act it is. His pose is worked out so that what meets her (the tip of
 * his sex, his mouth, his hand) is at that point; hers is the pose bent over a shelf, and its place from her build.
 * Both are drawn from the one beat, so that they rock together.
 */
public final class HoleActs {
	/** His poses: the sex at her sex, at her anus, his mouth at her, his hand at her. Hers: bent over, and bent over for the second. */
	public static final int HIM = 26, ANAL_HIM = 27, MOUTH_HIM = 28, HAND_HIM = 29;
	public static final int HER = 40, ANAL_HER = 41;
	/** The acts, as they are asked for in the position panel from {@link #FIRST_POSITION} up. */
	public static final int VAGINAL = 0, ANAL = 1, MOUTH = 2, HAND = 3, ACTS = 4, FIRST_POSITION = 12;
	/** The panel, the point of meeting before its front face, and the opening: half its width, and how high it is. */
	public static final double THICK = 0.125, CONTACT = THICK + 0.005, HALF_WIDTH = 0.40, TOP = 0.9375;
	/** How high the point of meeting is, at her sex and at her anus; the shelf she leans on is of the height of this level of bonnet. */
	public static final float CROTCH = CarActs.CROTCH, ANUS = 0.74f;
	public static final int LEVEL = 1;
	/** How far before him his mouth and his hand are held to her, for him to be out of the way of the panel above the opening. */
	private static final double MOUTH_REACH = 0.62, HAND_REACH = 0.58;
	/** How far the two rock with the stroke, and the slide of her model, in its units, that does it. */
	static final float ROCK = 0.01f, SLIDE = 0.16f;
	private static final float BACK = 0.8f;
	/** Where his face is, as height and before him, for the hand: leaning in, a hand's length from the window. */
	private static final double[] HAND_FACE = {0.56, 0.38};

	private static final Map<Long, double[]> SOLVED = new ConcurrentHashMap<>();

	private HoleActs() {
	}

	public static boolean position(int position) {
		return position >= FIRST_POSITION && position < FIRST_POSITION + ACTS;
	}

	public static int him(int act) {
		return HIM + act;
	}

	/** Hers for the act: the same bent over for all but the second. */
	public static int her(int act) {
		return act == ANAL ? ANAL_HER : HER;
	}

	public static boolean hers(int pose) {
		return pose == HER || pose == ANAL_HER;
	}

	public static boolean his(int pose) {
		return pose >= HIM && pose < HIM + ACTS;
	}

	public static boolean any(int pose) {
		return hers(pose) || his(pose);
	}

	static float height(int act) {
		return act == ANAL ? ANUS : CROTCH;
	}

	static float[] work(int pose, float beat, float scale) {
		if (!his(pose)) {
			return FolkRig.stand();
		}
		int act = pose - HIM;
		double[] s = solved(act, scale);
		return switch (act) {
			case MOUTH -> mouthAt(scale, (float) s[0], (float) s[1], beat);
			case HAND -> handAt(scale, (float) s[0], (float) s[1], beat);
			default -> sexAt(scale, (float) s[0], beat);
		};
	}

	// ---------------------------------------------------------------- his poses

	private static float[] base(float squat, float lean, float back, float beat) {
		float[] r = FolkRig.stand();
		FolkPose.legs(r, -squat, 2f * squat, 0.1f);
		FolkPose.lean(r, lean);
		// Leaning back, the hips are thrust forward and the chest kept out of the panel above the opening
		r[FolkRig.WAIST_P] -= back;
		r[FolkRig.HIP_P] += -0.04f + (back > 0f ? 0.03f * beat : 0f);
		FolkPose.look(r, 0.4f);
		FolkPose.arms(r, 0.7f, 0f, 0.12f, 0.06f);
		r[FolkRig.LIFT_Z] = -ROCK * beat;
		return r;
	}

	private static float[] sexAt(float scale, float squat, float beat) {
		float[] r = base(squat, 0f, BACK, beat);
		FolkPose.look(r, 0.1f);
		FolkRig.ground(r, scale);
		return r;
	}

	private static float[] mouthAt(float scale, float squat, float lean, float beat) {
		float[] r = base(squat, lean, 0f, beat);
		FolkPose.look(r, 0.5f);
		FolkPose.arms(r, 1.5f, 0f, 0.12f, 0.06f);
		FolkRig.ground(r, scale);
		return r;
	}

	private static float[] handAt(float scale, float squat, float lean, float beat) {
		float[] r = mouthAt(scale, squat, lean, beat);
		FolkPose.look(r, -0.1f);
		FolkRig.ground(r, scale);
		FolkActs.reachOne(r, scale, 0, CROTCH, HAND_REACH, 0.0);
		return r;
	}

	private static double[] solved(int act, float scale) {
		return SOLVED.computeIfAbsent((long) Math.round(scale * 4096) << 8 | act, key -> switch (act) {
			case MOUTH -> {
				double[] x = FolkPose.newton(v -> {
					float[] r = mouthAt(scale, (float) v[0], (float) v[1], 0f);
					double[] mouth = FolkPose.mouth(r, scale);
					return new double[] {mouth[0] - CROTCH, mouth[1] - MOUTH_REACH};
				}, new double[] {0.9, 0.5});
				yield x;
			}
			case HAND -> FolkPose.newton(v -> {
				// His face leans in beside the window, the arm reaching on through it
				double[] mouth = FolkPose.mouth(mouthAt(scale, (float) v[0], (float) v[1], 0f), scale);
				return new double[] {mouth[0] - HAND_FACE[0], mouth[1] - HAND_FACE[1]};
			}, new double[] {0.9, 0.5});
			default -> new double[] {FolkPose.bisect(s -> FolkPose.sex(sexAt(scale, (float) s, 0f), scale, 2, FolkPose.ERECT)[0] - height(act), 0.0, 1.4)};
		});
	}

	// ---------------------------------------------------------------- where things meet

	/** What of him is at her, as height, before him and across, at this moment of the stroke. */
	public static double[] his(int act, float beat, Size size) {
		float[] r = FolkPose.rig(him(act), beat, FolkPose.MAN);
		return switch (act) {
			case MOUTH -> FolkPose.mouth(r, FolkPose.MAN);
			case HAND -> FolkPose.hand(r, FolkPose.MAN, 0);
			default -> FolkPose.sex(r, FolkPose.MAN, 2, FolkPose.ERECT, size);
		};
	}

	/** What of her is at him: her sex, or for the second her anus. */
	public static double[] hers(int act, float beat, Figure figure) {
		float[] p = DancerPose.joints(her(act), beat, figure);
		return act == ANAL ? DancerRig.anus(p, figure) : DancerRig.crotch(p, figure);
	}

	/** How far before him she is put: what meets her is at what she meets. */
	public static double apart(int act, Figure figure, Size size) {
		return his(act, 0f, size)[1] - hers(act, 0f, figure)[1];
	}

	/** How far before the front face of the panel his feet are, for what meets her to be at {@link #CONTACT}. */
	public static double stand(int act) {
		return CONTACT - his(act, 0f, Size.AVERAGE)[1];
	}
}
