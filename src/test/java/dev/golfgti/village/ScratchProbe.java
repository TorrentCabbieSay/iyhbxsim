package dev.golfgti.village;

import org.junit.jupiter.api.Test;

class ScratchProbe {
	@Test
	void probe() throws Exception {
		FolkActs.ROOT = 0.0;
		for (float uh : new float[] {0.25f, 0.5f, 0.75f, 1.0f}) {
			FolkActs.UNDER_HEAD = uh;
			double[][] u = FolkActs.underPoints();
			StringBuilder sb = new StringBuilder(String.format("PROBE head %.2f under m(%.3f,%.3f) ", uh, u[0][0], u[0][1]));
			for (boolean man : new boolean[] {false, true}) {
				for (float s : new float[] {FolkPose.MAN, FolkPose.WOMAN, FolkPose.ELDER}) {
					if (!man && s == FolkPose.MAN) continue;
					float[] r = FolkActs.overRaw(s, man);
					double ap = FolkActs.sixtyApart(s, man);
					double[] mouth = FolkPose.mouth(r, s);
					double[] meet = FolkActs.meets(r, s, man);
					double e1 = Math.hypot(meet[0] - u[0][0], (ap + meet[1]) - u[0][1]);
					double e2 = Math.hypot(mouth[0] - u[1][0], (ap + mouth[1]) - u[1][1]);
					sb.append(String.format(" %s%.2f e=%.3f/%.3f", man ? "M" : "W", s, e1, e2));
				}
			}
			System.out.println(sb);
		}
	}
}
