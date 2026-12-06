package dev.golfgti.village;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ScratchProbe {
	static String f(double[] v) {
		return String.format("(%.3f,%.3f,%.3f)", v[0], v[1], v[2]);
	}

	@Test
	void probe() throws Exception {
		float s = FolkPose.MAN;
		java.lang.reflect.Method m = FolkActs.class.getDeclaredMethod("overAt", float.class, boolean.class, float.class, float.class, float.class, float.class);
		m.setAccessible(true);
		for (float uh : new float[] {0.25f, 0.8f, 1.3f}) {
		FolkActs.UNDER_HEAD = uh;
		double[][] u = FolkActs.underPoints();
		System.out.println("PROBE under " + uh + " mouth " + f(u[0]) + " sex " + f(u[1]));
		double best = 1e9; double[] bv = null;
		for (double th = -1.6; th <= 0.3; th += 0.05)
			for (double le = 0.5; le <= 2.6; le += 0.05)
				for (double hd = -0.5; hd <= 2.4; hd += 0.05) {
					float[] r = (float[]) m.invoke(null, s, false, (float) th, (float) le, (float) hd, 0f);
					double[] meet = FolkPose.crotch(r, s);
					double[] mouth = FolkPose.mouth(r, s);
					double e = Math.abs(meet[0] - u[0][0]) + Math.abs(mouth[0] - u[1][0]) + Math.abs((mouth[1] - meet[1]) - (u[1][1] - u[0][1]));
					if (e < best) { best = e; bv = new double[] {th, le, hd}; }
				}
		System.out.println("PROBE best " + best + " at " + Arrays.toString(bv));
		}
	}
}
