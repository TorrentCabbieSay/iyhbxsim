package dev.golfgti.village;
import org.junit.jupiter.api.Test;
class ScratchTest {
	private static final float[][] B = {
			{-4f, -3f, -2f, 4f, 0f, 2f}, {-3f, -3f, -1.5f, 3f, 0f, 1.5f}, {-4f, -6f, -1.5f, 4f, 0f, 1.5f}, {-4f, -8f, -4f, 4f, 0f, 4f},
			{-1.5f, -1.5f, -1.5f, 1.5f, 4.5f, 1.5f}, {-1.5f, 0f, -1.5f, 1.5f, 6f, 1.5f}, {-1.5f, -1.5f, -1.5f, 1.5f, 4.5f, 1.5f}, {-1.5f, 0f, -1.5f, 1.5f, 6f, 1.5f}};
	@Test
	void print() {
		for (int act = 0; act < 4; act++) {
			double[][] r = new double[8][6];
			for (double[] a : r) { a[0] = 9; a[1] = -9; a[2] = 9; a[3] = -9; a[4] = 0; }
			for (int look = 0; look < 6; look++) {
				Figure f = Figure.of(look);
				double o = HoleActs.stand(act) + HoleActs.apart(act, f, Size.AVERAGE);
				for (float beat : new float[] {-1.25f, 0f, 1.25f}) {
					float[] p = DancerPose.joints(HoleActs.her(act), beat, f);
					for (int part = 0; part < 8; part++) for (int c = 0; c < 8; c++) {
						float[] b = B[part];
						double[] q = DancerRig.point(p, f, part, (c & 1) == 0 ? b[0] : b[3], (c & 2) == 0 ? b[1] : b[4], (c & 4) == 0 ? b[2] : b[5]);
						double x = o + q[1];
						r[part][0] = Math.min(r[part][0], x); r[part][1] = Math.max(r[part][1], x); r[part][2] = Math.min(r[part][2], q[0]); r[part][3] = Math.max(r[part][3], q[0]); r[part][4] = Math.max(r[part][4], Math.abs(q[2]));
					}
				}
			}
			for (int part = 0; part < 8; part++) System.out.printf("ENV act %d part %d x %.3f..%.3f h %.3f..%.3f across %.3f%n", act, part, r[part][0], r[part][1], r[part][2], r[part][3], r[part][4]);
		}
	}
}
