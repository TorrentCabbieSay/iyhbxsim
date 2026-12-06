package dev.golfgti.village;

import java.util.function.DoubleUnaryOperator;

/**
 * How the people of the villages lie in each pose of {@link Intimacy}, worked out on the joints of {@link FolkRig} so
 * that the two of a scene meet where the scene says they do. A figure is posed to the size it is drawn at: the same
 * pose of a taller one leans a little less, and the places the others are brought to ({@link SceneFit}) do not move.
 */
public final class FolkPose {
	/** How big a man, a woman and an elder are drawn, as CitizenRenderer has it. */
	public static final float MAN = 0.9375f, WOMAN = MAN * 0.97f, ELDER = MAN * 0.95f;
	/** Where the middle of a man's sex is when he stands, as the others are brought to it: how high and how far before him. */
	public static final float HIS_HEIGHT = SceneFit.HIS_HEIGHT, HIS_REACH = SceneFit.HIS_REACH;
	/** His mouth when he kneels and bows to a woman standing: how high and how far before him. */
	public static final float LOW_HEIGHT = 0.679f, LOW_REACH = 0.855f;
	/** His sex, kneeling behind a woman on all fours: the middle of it. */
	public static final float BEHIND_HEIGHT = 0.363f, BEHIND_REACH = 0.163f;
	/** On all fours: her crotch. */
	public static final float BENT_HEIGHT = 0.384f, BENT_REACH = 0.008f;

	/** A point of the pelvis: the crotch of one standing. */
	private static final double[] CROTCH = {0, FolkRig.PELVIS_DEPTH, -1};
	private static final double[] MOUTH = {0, -1.5, -4};
	private static final float HALF_PI = (float) (Math.PI / 2);
	/** The share of a lean forward taken at the hips and at the waist. */
	private static final float HIP_SHARE = 0.6f, WAIST_SHARE = 0.4f;
	/** A man's sex as CitizenModel hangs it from the pelvis, and the turn of it when he is roused. */
	private static final double SEX_Y = 3.1, SEX_Z = -2;
	public static final float ERECT = -1.9f, HANGING = 0.2f;

	private FolkPose() {
	}

	public static float scale(boolean female, boolean elder) {
		return elder ? ELDER : female ? WOMAN : MAN;
	}

	// ---------------------------------------------------------------- where things are

	/** The mouth, as height, how far before the figure and how far to its left. */
	public static double[] mouth(float[] rig, float scale) {
		return FolkRig.scene(rig, scale, FolkRig.HEAD, MOUTH[0], MOUTH[1], MOUTH[2]);
	}

	public static double[] crotch(float[] rig, float scale) {
		return FolkRig.scene(rig, scale, FolkRig.PELVIS, CROTCH[0], CROTCH[1], CROTCH[2]);
	}

	/** Along a man's sex when he is roused: 0 at its root, 1 at its middle, 2 at its tip. */
	public static double[] sex(float[] rig, float scale, double along) {
		double y = along * Math.cos(ERECT) + 0.5 * Math.sin(ERECT);
		double z = along * Math.sin(ERECT) - 0.5 * Math.cos(ERECT);
		return FolkRig.scene(rig, scale, FolkRig.PELVIS, 0, SEX_Y + y, SEX_Z + z);
	}

	/** The end of a forearm, where a hand is. */
	public static double[] hand(float[] rig, float scale, int side) {
		return FolkRig.scene(rig, scale, side == 0 ? FolkRig.R_FORE : FolkRig.L_FORE, 0, FolkRig.FOREARM - 0.5, 0);
	}

	/** The bottom of a shin, and the middle of the knee. */
	public static double[] foot(float[] rig, float scale, int side) {
		return FolkRig.scene(rig, scale, side == 0 ? FolkRig.R_SHIN : FolkRig.L_SHIN, 0, FolkRig.SHIN, 0);
	}

	public static double[] knee(float[] rig, float scale, int side) {
		return FolkRig.scene(rig, scale, side == 0 ? FolkRig.R_SHIN : FolkRig.L_SHIN, 0, 0, 0);
	}

	// ---------------------------------------------------------------- small helpers

	private static void legs(float[] r, float thigh, float knee, float apart) {
		r[FolkRig.leg(0, FolkRig.PITCH)] = thigh;
		r[FolkRig.leg(1, FolkRig.PITCH)] = thigh;
		r[FolkRig.leg(0, FolkRig.BEND)] = knee;
		r[FolkRig.leg(1, FolkRig.BEND)] = knee;
		r[FolkRig.leg(0, FolkRig.ROLL)] = apart;
		r[FolkRig.leg(1, FolkRig.ROLL)] = -apart;
	}

	private static void arms(float[] r, float pitch, float elbow, float yaw, float roll) {
		for (int side = 0; side < 2; side++) {
			float sign = side == 0 ? 1f : -1f;
			r[FolkRig.arm(side, FolkRig.PITCH)] = pitch;
			r[FolkRig.arm(side, FolkRig.BEND)] = elbow;
			r[FolkRig.arm(side, FolkRig.YAW)] = sign * yaw;
			r[FolkRig.arm(side, FolkRig.ROLL)] = sign * roll;
		}
	}

	private static void lean(float[] r, float total) {
		r[FolkRig.HIP_P] = HIP_SHARE * total;
		r[FolkRig.WAIST_P] = WAIST_SHARE * total;
	}

	/** Sets the head to look at this turn, whatever the chest is at. */
	private static void look(float[] r, float pitch) {
		r[FolkRig.HEAD_P] = pitch - r[FolkRig.HIP_P] - r[FolkRig.WAIST_P];
	}

	/** The shin of one kneeling lies flat behind the knee. */
	private static float shinBack(float thigh) {
		return HALF_PI - thigh;
	}

	/** The zero of a function that has one between these, or the end of them it is nearer zero at. */
	private static float bisect(DoubleUnaryOperator f, double lo, double hi) {
		double flo = f.applyAsDouble(lo);
		double fhi = f.applyAsDouble(hi);
		if ((flo > 0) == (fhi > 0)) {
			return (float) (Math.abs(flo) < Math.abs(fhi) ? lo : hi);
		}
		for (int i = 0; i < 40; i++) {
			double mid = (lo + hi) / 2;
			double fm = f.applyAsDouble(mid);
			if ((fm > 0) == (flo > 0)) {
				lo = mid;
				flo = fm;
			} else {
				hi = mid;
			}
		}
		return (float) ((lo + hi) / 2);
	}

	// ---------------------------------------------------------------- the poses

	/** How a pose lies at this moment of the stroke, -1 to 1, drawn at this size. */
	public static float[] rig(int pose, float beat, float scale) {
		return switch (pose) {
			case Intimacy.KNEEL -> kneel(scale, beat);
			case Intimacy.KNEEL_LOW -> kneelLow(scale, beat);
			case Intimacy.KNEEL_BEHIND -> kneelBehind(scale, beat);
			case Intimacy.STAND -> stand(scale, beat);
			case Intimacy.BENT -> bent(scale, beat);
			case Intimacy.LYING -> lying(scale, beat);
			default -> FolkRig.stand();
		};
	}

	private static float[] kneelAt(float scale, float beat, float lean) {
		float[] r = FolkRig.stand();
		legs(r, -0.3f, shinBack(-0.3f), 0.18f);
		lean(r, lean);
		look(r, 0.5f + 0.08f * beat);
		arms(r, -1.0f - lean, -0.5f, 0.2f, 0.1f);
		r[FolkRig.LIFT_Z] = 0.04f * beat;
		FolkRig.ground(r, scale);
		return r;
	}

	/** How far one kneeling to a man leans forward for her mouth to be at his sex. */
	public static float kneelLean(float scale) {
		return bisect(lean -> mouth(kneelAt(scale, 0f, (float) lean), scale)[0] - HIS_HEIGHT, 0, 1.5);
	}

	private static float[] kneel(float scale, float beat) {
		return kneelAt(scale, beat, kneelLean(scale));
	}

	/** How far before him one kneeling to a man is put: her mouth is at his sex. */
	public static double oralApart(float scale) {
		return HIS_REACH + mouth(kneel(scale, 0f), scale)[1];
	}

	private static float[] kneelLowAt(float scale, float beat, float lean, float back) {
		float[] r = FolkRig.stand();
		legs(r, -1.1f, shinBack(-1.1f), 0.2f);
		lean(r, lean);
		r[FolkRig.HIP_DZ] = back;
		look(r, -0.45f + 0.08f * beat);
		arms(r, -1.2f - lean, -0.4f, 0.25f, 0.1f);
		FolkRig.ground(r, scale);
		return r;
	}

	private static float[] kneelLow(float scale, float beat) {
		float lean = bisect(l -> mouth(kneelLowAt(scale, 0f, (float) l, 0f), scale)[0] - LOW_HEIGHT, 0, 1.5);
		double reach = mouth(kneelLowAt(scale, 0f, lean, 0f), scale)[1];
		return kneelLowAt(scale, beat, lean, (float) ((reach - LOW_REACH) * 16 / scale));
	}

	private static float[] kneelBehindAt(float scale, float beat, float thigh, float shift) {
		float[] r = FolkRig.stand();
		legs(r, thigh, shinBack(thigh), 0.6f);
		lean(r, 0.2f);
		look(r, 0.3f);
		arms(r, -0.9f, -0.5f, 0.15f, 0.1f);
		r[FolkRig.LIFT_Z] = shift - 0.05f * beat;
		FolkRig.ground(r, scale);
		return r;
	}

	private static float[] kneelBehind(float scale, float beat) {
		float thigh = bisect(t -> sex(kneelBehindAt(scale, 0f, (float) t, 0f), scale, 1)[0] - BEHIND_HEIGHT, -1.45, -0.1);
		double reach = sex(kneelBehindAt(scale, 0f, thigh, 0f), scale, 1)[1];
		return kneelBehindAt(scale, beat, thigh, (float) (reach - BEHIND_REACH));
	}

	private static float[] standAt(float scale, float beat, float shift) {
		float[] r = FolkRig.stand();
		legs(r, 0f, 0f, 0.05f);
		r[FolkRig.HIP_P] = -0.04f + 0.05f * beat;
		look(r, 0.4f);
		arms(r, -0.5f, -0.8f, 0.1f, 0.12f);
		r[FolkRig.LIFT_Z] = shift - 0.04f * beat;
		FolkRig.ground(r, scale);
		return r;
	}

	private static float[] stand(float scale, float beat) {
		double reach = sex(standAt(scale, 0f, 0f), scale, 1)[1];
		return standAt(scale, beat, (float) (reach - HIS_REACH));
	}

	private static float[] bentAt(float scale, float beat, float thigh, float shift, float waist) {
		float[] r = FolkRig.stand();
		legs(r, thigh, shinBack(thigh), 0.4f);
		r[FolkRig.HIP_P] = 1.25f;
		r[FolkRig.WAIST_P] = waist;
		look(r, -0.5f + 0.06f * beat);
		// Arms straight down from the shoulders to the ground
		arms(r, -(r[FolkRig.HIP_P] + waist), 0f, 0.05f, 0.08f);
		r[FolkRig.LIFT_Z] = shift - 0.04f * beat;
		FolkRig.groundLegs(r, scale);
		return r;
	}

	private static float[] bent(float scale, float beat) {
		float thigh = bisect(t -> crotch(bentAt(scale, 0f, (float) t, 0f, 0f), scale)[0] - BENT_HEIGHT, -0.9, 0.5);
		// The back is held at the slope that brings the shoulders to the height of an arm
		float waist = bisect(w -> FolkRig.lowest(bentAt(scale, 0f, thigh, 0f, (float) w), scale, FolkRig.R_ARM, FolkRig.R_LEG), -0.3, 0.6);
		double reach = crotch(bentAt(scale, 0f, thigh, 0f, waist), scale)[1];
		return bentAt(scale, beat, thigh, (float) (reach - BENT_REACH), waist);
	}

	/** On his back: the root of his sex and the middle of it, how high and how far before him. The one astride him moves between them. */
	public static final float LYING_REACH = -0.063f;

	private static float[] lyingAt(float scale, float shift) {
		float[] r = FolkRig.stand();
		r[FolkRig.TILT] = 90f;
		legs(r, 0f, 0f, 0.1f);
		look(r, 0.5f);
		r[FolkRig.HEAD_DZ] = -2f;
		arms(r, -0.35f, -0.2f, 0f, 0.1f);
		r[FolkRig.LIFT_Z] = shift;
		FolkRig.ground(r, scale);
		return r;
	}

	private static float[] lying(float scale, float beat) {
		double reach = sex(lyingAt(scale, 0f), scale, 1)[1];
		return lyingAt(scale, (float) (reach - LYING_REACH));
	}
}
