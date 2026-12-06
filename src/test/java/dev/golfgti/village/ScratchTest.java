package dev.golfgti.village;
import org.junit.jupiter.api.Test;
class ScratchTest {
	@Test
	void print() {
		Figure f = Figure.of(0);
		for (float pitch : new float[] {0f, 1.0f, -1.0f}) {
			for (float elbow : new float[] {-0.1f, 0.5f, -1.0f}) {
				float[] p = DancerPose.joints(HoleActs.HER, 0f, f);
				p[DancerRig.R_ARM_P] = pitch; p[DancerRig.R_ELBOW] = elbow;
				double[] h = DancerRig.hand(p, f, 0), s = DancerRig.point(p, f, DancerRig.R_ARM, 0, 0, 0), e = DancerRig.point(p, f, DancerRig.R_FORE, 0, 0, 0);
				System.out.printf("ENV pitch %.1f elbow %.1f shoulder x %.3f h %.3f | elbow x %.3f h %.3f | hand x %.3f h %.3f%n", pitch, elbow, s[1], s[0], e[1], e[0], h[1], h[0]);
			}
		}
		float[] p = DancerPose.joints(HoleActs.HER, 0f, f);
		double[] hip = DancerRig.point(p, f, DancerRig.HIPS, 0, 0, 0), w = DancerRig.point(p, f, DancerRig.WAIST, 0, 0, 0), c = DancerRig.point(p, f, DancerRig.CHEST, 0, 0, 0), ct = DancerRig.point(p, f, DancerRig.CHEST, 0, -6, 0);
		System.out.printf("ENV hips x %.3f h %.3f waist x %.3f h %.3f chest x %.3f h %.3f chesttop x %.3f h %.3f%n", hip[1], hip[0], w[1], w[0], c[1], c[0], ct[1], ct[0]);
	}
}
