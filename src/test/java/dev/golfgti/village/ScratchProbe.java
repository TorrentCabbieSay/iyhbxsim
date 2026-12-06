package dev.golfgti.village;

import org.junit.jupiter.api.Test;

class ScratchProbe {
	@Test
	void probe() throws Exception {
		double[][] u = FolkActs.underPoints();
		double worstHand = 0, worstOver = 0, worstLow = 0;
		String where = "";
		for (float s : new float[] {FolkPose.MAN, FolkPose.WOMAN, FolkPose.ELDER}) {
			for (boolean man : new boolean[] {false, true}) {
				for (float b : new float[] {-1f, -0.5f, 0f, 0.5f, 1f}) {
					float[] r = FolkPose.rig(man ? Intimacy.SIXTY_OVER_MAN : Intimacy.SIXTY_OVER, b, s);
					double ap = FolkActs.sixtyApart(s, man);
					double[] mouth = FolkPose.mouth(r, s);
					double[] meet = FolkActs.meets(r, s, man);
					double e1 = Math.hypot(meet[0] - u[0][0], (ap + meet[1]) - u[0][1]);
					double e2 = Math.hypot(mouth[0] - u[1][0], (ap + mouth[1]) - u[1][1]);
					if (Math.max(e1, e2) > worstOver) { worstOver = Math.max(e1, e2); where = " over " + s + man + b; }
					float[] st = FolkPose.rig(man ? Intimacy.STAND_ON_HIM : Intimacy.STAND_ON_HER, 0f, s);
					float[] kn = FolkPose.rig(man ? Intimacy.KNEEL_ON_HIM : Intimacy.KNEEL_ON_HER, b, s);
					double[] t = man ? FolkPose.sex(st, s, 1) : FolkPose.crotch(st, s);
					double[] h = FolkPose.hand(kn, s, 0);
					double apart = FolkActs.handApart(man);
					double e = Math.sqrt(Math.pow(t[0] - h[0], 2) + Math.pow(t[1] - (apart - h[1]), 2) + h[2] * h[2]);
					if (e > worstHand) { worstHand = e; System.out.println("PROBE hand worst so far " + e + " at " + s + man + b + " lat " + h[2]); }
					worstLow = Math.max(worstLow, Math.max(Math.abs(FolkRig.lowest(st, s)), Math.max(Math.abs(FolkRig.lowest(kn, s)), Math.abs(FolkRig.lowest(r, s)))));
				}
			}
		}
		System.out.println("PROBE worst hand " + worstHand + " over " + worstOver + where + " low " + worstLow);
		for (float s : new float[] {FolkPose.MAN, FolkPose.WOMAN, FolkPose.ELDER}) {
			for (boolean man : new boolean[] {false, true}) {
				float[] sg = FolkPose.rig(man ? Intimacy.STRADDLE_HIM : Intimacy.STRADDLE_HER, 0f, s);
				double[] sp = FolkActs.spout(sg, s, man);
				double[] hand = FolkPose.hand(sg, s, 0);
				double[] mid = FolkPose.sex(sg, s, 0.7, FolkActs.HELD);
				System.out.println("PROBE straddle " + s + man + " spout " + String.format("(%.3f,%.3f) low %.4f hand-to-mid %.3f", sp[0], sp[1], FolkRig.lowest(sg, s), man ? Math.hypot(Math.hypot(hand[0] - mid[0], hand[1] - mid[1]), hand[2] - mid[2]) : 0));
			}
		}
	}
}
