package dev.golfgti.village;

/**
 * The poses of the acts that came after the first five (a sixty-nine, a hand, water made on one), worked out on the
 * joints of {@link FolkRig} like those of {@link FolkPose}, and put so that the two of each meet where it says.
 */
public final class FolkActs {
	/** On his back for a sixty-nine his head is laid back a little: how far it is turned. */
	static float UNDER_HEAD = 0.25f;
	static float KNEE_FACTOR = 1f;
	/** Her knees are this far apart as she kneels over him. */
	private static final float SIXTY_APART = 0.75f;
	/** How far her rocking carries her along him. */
	private static final float SIXTY_ROCK = 0.03f;

	private FolkActs() {
	}

	static float[] work(int pose, float beat, float scale) {
		return switch (pose) {
			case Intimacy.SIXTY_UNDER -> under(scale);
			case Intimacy.SIXTY_OVER -> over(scale, beat, false);
			case Intimacy.SIXTY_OVER_MAN -> over(scale, beat, true);
			default -> FolkRig.stand();
		};
	}

	// ---------------------------------------------------------------- sixty-nine

	private static float[] underAt(float scale, float shift) {
		float[] r = FolkRig.stand();
		r[FolkRig.TILT] = 90f;
		FolkPose.legs(r, 0f, 0f, 0.1f);
		FolkPose.look(r, UNDER_HEAD);
		r[FolkRig.HEAD_DZ] = -2f;
		// The hands up to her hips
		FolkPose.arms(r, -1.25f, -0.5f, 0.3f, 0.1f);
		r[FolkRig.LIFT_Z] = shift;
		FolkRig.ground(r, scale);
		return r;
	}

	/** He lies on his back as for the others, his sex at the same place along him. */
	private static float[] under(float scale) {
		double reach = FolkPose.sex(underAt(scale, 0f), scale, 1)[1];
		return underAt(scale, (float) (reach - FolkPose.LYING_REACH));
	}

	/** The man beneath: where his mouth is, and the middle of his sex, as height and how far before him. */
	public static double[][] underPoints() {
		float[] him = under(FolkPose.MAN);
		return new double[][] {FolkPose.mouth(him, FolkPose.MAN), FolkPose.sex(him, FolkPose.MAN, 1)};
	}

	/** The part of the one over that meets his mouth: a woman's crotch, or a man's sex. */
	private static double[] meets(float[] rig, float scale, boolean man) {
		return man ? FolkPose.sex(rig, scale, 1) : FolkPose.crotch(rig, scale);
	}

	private static float[] overAt(float scale, boolean man, float thigh, float lean, float head, float shift) {
		float[] r = FolkRig.stand();
		FolkPose.legs(r, thigh, -thigh * KNEE_FACTOR, SIXTY_APART);
		FolkPose.lean(r, lean);
		FolkPose.look(r, head);
		FolkPose.arms(r, -lean, 0f, 0.1f, 0.15f);
		r[FolkRig.LIFT_Z] = shift;
		FolkRig.groundLegs(r, scale);
		return r;
	}

	private static float[] overSolved(float scale, boolean man) {
		double[][] him = underPoints();
		double[] x = FolkPose.newton(v -> {
			float[] r = overAt(scale, man, (float) v[0], (float) v[1], (float) v[2], 0f);
			double[] meet = meets(r, scale, man);
			double[] mouth = FolkPose.mouth(r, scale);
			return new double[] {meet[0] - him[0][0], mouth[0] - him[1][0], (mouth[1] - meet[1]) - (him[1][1] - him[0][1])};
		}, new double[] {-1.2, 1.3, 0.8});
		return new float[] {(float) x[0], (float) x[1], (float) x[2]};
	}

	/** How far before him one over a man on his back is put: the one's contact is at his mouth. */
	public static double sixtyApart(float scale, boolean man) {
		float[] s = overSolved(scale, man);
		float[] r = overAt(scale, man, s[0], s[1], s[2], 0f);
		return underPoints()[0][1] - meets(r, scale, man)[1];
	}

	private static float[] over(float scale, float beat, boolean man) {
		float[] s = overSolved(scale, man);
		return overAt(scale, man, s[0], s[1], s[2], SIXTY_ROCK * beat);
	}
}
