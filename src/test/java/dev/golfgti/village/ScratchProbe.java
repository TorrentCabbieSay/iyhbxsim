package dev.golfgti.village;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ScratchProbe {
	@Test
	void probe() throws Exception {
		double[][] him = FolkActs.underPoints();
		for (int look : new int[] {0, 2, 3}) {
			Figure fg = Figure.of(look);
			double best = 1e9; double[] bv = null; double[] bres = null;
			for (double th = -1.6; th <= 0.3; th += 0.05)
				for (double le = 0.5; le <= 2.8; le += 0.05)
					for (double hd = -1.5; hd <= 2.8; hd += 0.05) {
						float[] p = DancerPose.sixtyAt(fg, (float) th, (float) le, (float) hd, 0f, 0f);
						double[] meet = DancerRig.crotch(p, fg);
						double[] mouth = DancerRig.mouth(p, fg);
						double[] r = {meet[0] - him[0][0], mouth[0] - him[1][0], (mouth[1] - meet[1]) - (him[1][1] - him[0][1])};
						double e = Math.abs(r[0]) + Math.abs(r[1]) + Math.abs(r[2]);
						if (e < best) { best = e; bv = new double[] {th, le, hd}; bres = r; }
					}
			System.out.println("PROBE look " + look + " best " + best + " at " + Arrays.toString(bv) + " res " + Arrays.toString(bres));
		}
	}
}
