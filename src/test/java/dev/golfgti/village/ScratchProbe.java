package dev.golfgti.village;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ScratchProbe {
	static String f(double[] v) {
		return String.format("(%.3f,%.3f,%.3f)", v[0], v[1], v[2]);
	}

	@Test
	void probe() throws Exception {
		java.lang.reflect.Method m = FolkActs.class.getDeclaredMethod("overAt", float.class, float.class, float.class, float.class, float.class, float.class);
		m.setAccessible(true);
		double[][] him = FolkActs.underPoints();
		for (float s : new float[] {FolkPose.MAN, FolkPose.WOMAN, FolkPose.ELDER}) {
			for (boolean man : new boolean[] {false, true}) {
				double best = 1e9; double[] bv = null;
				for (double th = -1.6; th <= 0.3; th += 0.05)
					for (double le = 0.5; le <= 2.6; le += 0.05)
						for (double hd = -1.5; hd <= 2.6; hd += 0.05) {
							float[] r = (float[]) m.invoke(null, s, (float) th, (float) le, (float) hd, 0f, 0f);
							double[] meet = FolkActs.meets(r, s, man);
							double[] mouth = FolkPose.mouth(r, s);
							double e = Math.abs(meet[0] - him[0][0]) + Math.abs(mouth[0] - him[1][0]) + Math.abs((mouth[1] - meet[1]) - (him[1][1] - him[0][1]));
							if (e < best) { best = e; bv = new double[] {th, le, hd}; }
						}
				System.out.println("PROBE " + s + " man=" + man + " best " + best + " at " + Arrays.toString(bv));
			}
		}
	}
}
