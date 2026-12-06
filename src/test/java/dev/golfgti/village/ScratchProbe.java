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
		for (double[] c : new double[][] {{-1.0, 1.9, 1.5}, {-0.5, 1.5, 1.5}, {-0.05, 1.55, 1.9}, {-1.3, 1.0, 1.0}, {-1.3, 2.2, 2.0}, {-1.3, 1.3, 0.5}}) {
			float[] r = (float[]) m.invoke(null, s, false, (float) c[0], (float) c[1], (float) c[2], 0f);
			System.out.println("PROBE " + Arrays.toString(c) + " crotch " + f(FolkPose.crotch(r, s)) + " mouth " + f(FolkPose.mouth(r, s)) + " neck(body) " + f(FolkRig.scene(r, s, FolkRig.BODY, 0, 0, 0)) + " hip " + f(FolkRig.scene(r, s, FolkRig.PELVIS, 0, 0, 0)));
		}
	}
}
