package dev.golfgti.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FolkFitTest {
	private static final float[] BEATS = {-1f, -0.5f, 0f, 0.5f, 1f};
	/** The man, the village women and the elders of either sex, as they are drawn. */
	private static final float[] SCALES = {FolkPose.MAN, FolkPose.WOMAN, FolkPose.ELDER};
	private static final double MEET = 0.05;

	/** A point of a figure that stands at this place along the scene's axis and faces this way: its height, and where it is along the axis. */
	private static double[] at(double[] p, double place, int facing) {
		return new double[] {p[0], place + facing * p[1]};
	}

	private static void meet(String what, double[] one, double[] other, double within) {
		assertEquals(0, one[0] - other[0], within, what + ": height " + one[0] + " and " + other[0]);
		assertEquals(0, one[1] - other[1], within, what + ": along " + one[1] + " and " + other[1]);
	}

	@Test
	void aStandingManHasHisSexWhereTheDancersAreBroughtToIt() {
		for (float beat : BEATS) {
			double[] sex = FolkPose.sex(FolkPose.rig(Intimacy.STAND, beat, FolkPose.MAN), FolkPose.MAN, 1);
			assertEquals(SceneFit.HIS_HEIGHT, sex[0], 0.02, "height at " + beat);
			assertEquals(SceneFit.HIS_REACH + 0.04 * beat, sex[1], 0.02, "reach at " + beat);
		}
	}

	@Test
	void hisOtherPlacesAreWhereTheyWereForTheDancers() {
		for (float beat : BEATS) {
			float[] low = FolkPose.rig(Intimacy.KNEEL_LOW, beat, FolkPose.MAN);
			assertEquals(0.679, FolkPose.mouth(low, FolkPose.MAN)[0], 0.02, "kneeling low, height at " + beat);
			assertEquals(0.855, FolkPose.mouth(low, FolkPose.MAN)[1], 0.04, "kneeling low, reach at " + beat);
			float[] behind = FolkPose.rig(Intimacy.KNEEL_BEHIND, beat, FolkPose.MAN);
			assertEquals(0.363, FolkPose.sex(behind, FolkPose.MAN, 1)[0], 0.02, "behind, height at " + beat);
			assertEquals(0.163 + 0.05 * beat, FolkPose.sex(behind, FolkPose.MAN, 1)[1], 0.02, "behind, reach at " + beat);
			float[] over = FolkPose.rig(Intimacy.OVER, beat, FolkPose.MAN);
			assertEquals(0.184, FolkPose.sex(over, FolkPose.MAN, 2)[0], 0.02, "over, height at " + beat);
			assertEquals(0.028 + 0.04 * beat, FolkPose.sex(over, FolkPose.MAN, 2)[1], 0.02, "over, reach at " + beat);
		}
		double[][] lying = FolkPose.lyingSex();
		assertEquals(0.238, lying[0][0], 0.03);
		assertEquals(0.349, lying[1][0], 0.03);
		assertEquals(-0.045, lying[0][1], 0.03);
		assertEquals(-0.082, lying[1][1], 0.03);
	}

	@Test
	void sheKneelsToHimWithHerMouthAtHisSex() {
		for (float his : new float[] {FolkPose.MAN, FolkPose.ELDER}) {
			for (float hers : SCALES) {
				double apart = FolkPose.oralApart(hers);
				assertTrue(apart > 0.8 && apart < 1.05, "apart " + apart);
				for (float beat : BEATS) {
					double[] sex = at(FolkPose.sex(FolkPose.rig(Intimacy.STAND, beat, his), his, 1), 0, 1);
					double[] mouth = at(FolkPose.mouth(FolkPose.rig(Intimacy.KNEEL, beat, hers), hers), apart, -1);
					meet("oral " + his + " " + hers + " beat " + beat, sex, mouth, MEET);
				}
			}
		}
	}

	@Test
	void heKneelsLowToHerWithHisMouthAtHerCrotch() {
		for (float hers : SCALES) {
			double apart = FolkPose.LOW_REACH + FolkPose.crotchReach(hers);
			for (float beat : BEATS) {
				double[] mouth = at(FolkPose.mouth(FolkPose.rig(Intimacy.KNEEL_LOW, beat, FolkPose.MAN), FolkPose.MAN), 0, 1);
				double[] crotch = at(FolkPose.crotch(FolkPose.rig(Intimacy.RECEIVE, beat, hers), hers), apart, -1);
				meet("licking " + hers + " beat " + beat, mouth, crotch, MEET);
			}
		}
	}

	@Test
	void hePutsHisSexToHerOnAllFours() {
		for (float hers : SCALES) {
			for (float beat : BEATS) {
				double[] tip = at(FolkPose.sex(FolkPose.rig(Intimacy.KNEEL_BEHIND, beat, FolkPose.MAN), FolkPose.MAN, 2), 0, 1);
				double[] crotch = at(FolkPose.crotch(FolkPose.rig(Intimacy.BENT, beat, hers), hers), 0.18, 1);
				meet("behind " + hers + " beat " + beat, tip, crotch, MEET);
			}
		}
	}

	@Test
	void sheMovesAlongHisSexAsSheSinksAndRises() {
		double[][] his = FolkPose.lyingSex();
		for (float hers : SCALES) {
			for (float beat : BEATS) {
				double[] crotch = at(FolkPose.crotch(FolkPose.rig(Intimacy.ASTRIDE, beat, hers), hers), 0, -1);
				// Nearest to the line from the root of it to its tip
				double ux = his[1][0] - his[0][0], uy = his[1][1] - his[0][1];
				double along = ((crotch[0] - his[0][0]) * ux + (crotch[1] - his[0][1]) * uy) / (ux * ux + uy * uy);
				assertTrue(along > -0.1 && along < 1.1, "astride " + hers + " beat " + beat + " is at " + along);
				double gap = Math.hypot(crotch[0] - (his[0][0] + ux * along), crotch[1] - (his[0][1] + uy * along));
				assertEquals(0, gap, 0.02, "astride " + hers + " beat " + beat);
			}
		}
	}

	@Test
	void theTwoOfTheMissionaryMeet() {
		for (float hers : SCALES) {
			for (float beat : BEATS) {
				double[] tip = at(FolkPose.sex(FolkPose.rig(Intimacy.OVER, beat, FolkPose.MAN), FolkPose.MAN, 2), 0, -1);
				double[] crotch = at(FolkPose.crotch(FolkPose.rig(Intimacy.SPREAD, beat, hers), hers), 0, 1);
				meet("missionary " + hers + " beat " + beat, tip, crotch, MEET);
			}
		}
	}

	@Test
	void twoWhoKissMeetMouthToMouth() {
		for (float one : SCALES) {
			for (float other : SCALES) {
				for (float beat : BEATS) {
					double[] a = FolkPose.mouth(FolkPose.rig(Intimacy.KISS, beat, one), one);
					double[] b = FolkPose.mouth(FolkPose.rig(Intimacy.KISS, beat, other), other);
					meet("kiss " + one + " " + other, at(a, 0, 1), at(b, 0.6, -1), MEET);
					// The other faces this way about, so what is to the left of one is to the right of the other
					assertEquals(0, a[2] + b[2], MEET, "across");
				}
			}
		}
	}

	@Test
	void twoWhoWalkHoldHandsHandToHand() {
		for (float one : SCALES) {
			for (float other : SCALES) {
				double[] his = FolkPose.hand(FolkPose.rig(Intimacy.HAND_RIGHT, 0f, one), one, 0);
				double[] hers = FolkPose.hand(FolkPose.rig(Intimacy.HAND_LEFT, 0f, other), other, 1);
				double half = SceneFit.HANDS_APART / 2;
				// Side by side and facing the same way: his right is her left
				assertEquals(0, (half + his[2]) - (-half + hers[2]), 0.03, "across");
				assertEquals(0, his[1] - hers[1], 0.03, "along");
				assertEquals(0, his[0] - hers[0], MEET, "height");
			}
		}
	}

	@Test
	void whatRestsOnTheGroundIsOnIt() {
		int[] poses = {Intimacy.KISS, Intimacy.HAND_RIGHT, Intimacy.HAND_LEFT, Intimacy.KNEEL, Intimacy.STAND, Intimacy.BENT, Intimacy.KNEEL_BEHIND, Intimacy.KNEEL_LOW,
				Intimacy.LYING, Intimacy.ASTRIDE, Intimacy.ASLEEP, Intimacy.OVER, Intimacy.SPREAD, Intimacy.RECEIVE};
		for (int pose : poses) {
			for (float scale : SCALES) {
				for (float beat : BEATS) {
					double low = FolkRig.lowest(FolkPose.rig(pose, beat, scale), scale);
					assertEquals(0, low, 0.03, "pose " + pose + " at " + scale + " beat " + beat + " is " + low + " off the ground");
				}
			}
		}
	}
}
