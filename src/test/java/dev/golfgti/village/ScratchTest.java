package dev.golfgti.village;
import org.junit.jupiter.api.Test;
class ScratchTest {
	@Test
	void print() {
		for (float sq : new float[] {0f, 0.15f, 0.3f}) {
			for (Size size : new Size[] {Size.SMALLEST, Size.AVERAGE, Size.LARGEST}) {
				float[] r = FolkRig.stand();
				FolkPose.legs(r, -sq, 2f * sq, 0.1f);
				r[FolkRig.HIP_P] = -0.04f;
				FolkRig.ground(r, FolkPose.MAN);
				double[] t = FolkPose.sex(r, FolkPose.MAN, 2, FolkPose.ERECT, size);
				double[] t0 = FolkPose.sex(r, FolkPose.MAN, 2, FolkPose.HANGING, size);
				System.out.printf("MAN squat %.2f %.1f erect tip h %.3f fwd %.3f | hang h %.3f fwd %.3f%n", sq, size.length(), t[0], t[1], t0[0], t0[1]);
			}
		}
		for (int i = 0; i < 6; i++) {
			Figure f = Figure.of(i);
			for (float sq : new float[] {0f, 0.2f, 0.4f}) {
				float[] p = new float[DancerRig.JOINTS];
				p[DancerRig.R_LEG_P] = -sq; p[DancerRig.L_LEG_P] = -sq; p[DancerRig.R_KNEE] = 2 * sq; p[DancerRig.L_KNEE] = 2 * sq;
				p[DancerRig.R_LEG_R] = 0.1f; p[DancerRig.L_LEG_R] = -0.1f;
				p[DancerRig.HIP_P] = 0.6f * 1.57f; p[DancerRig.WAIST_P] = 0.4f * 1.57f;
				p[DancerRig.GROUND] = 1f;
				DancerRig.ground(p, f);
				double[] c = DancerRig.crotch(p, f), a = DancerRig.anus(p, f), m = DancerRig.mouth(p, f), ch = DancerRig.chest(p, f);
				double[] ft = DancerRig.point(p, f, DancerRig.R_SHIN, 0, 7, 0);
				System.out.printf("HER %d sq %.1f crotch h %.3f x %.3f | anus h %.3f x %.3f | mouth h %.3f x %.3f | chest h %.3f x %.3f | foot x %.3f%n", i, sq, c[0], c[1], a[0], a[1], m[0], m[1], ch[0], ch[1], ft[1]);
			}
		}
	}
}
