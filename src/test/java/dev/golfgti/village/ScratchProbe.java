package dev.golfgti.village;

import org.junit.jupiter.api.Test;

class ScratchProbe {
	static String f(double[] v) {
		return String.format("(%.3f,%.3f,%.3f)", v[0], v[1], v[2]);
	}

	@Test
	void probe() throws Exception {
		for (int look = 0; look < Figure.count(); look++) {
			Figure fg = Figure.of(look);
			float[] kn = DancerPose.joints(Intimacy.KNEEL_ON_HIM, 0f, fg);
			System.out.println("PROBE look " + look + " hand " + f(DancerRig.hand(kn, fg, 0)) + " target (0.75,0.45,0) shoulder " + f(DancerRig.point(kn, fg, DancerRig.R_ARM, 0, 0, 0)) + " arm " + kn[DancerRig.R_ARM_P] + " " + kn[DancerRig.R_ARM_Y] + " " + kn[DancerRig.R_ELBOW]);
		}
	}
}
