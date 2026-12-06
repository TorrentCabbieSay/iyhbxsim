package dev.golfgti.village;
import org.junit.jupiter.api.Test;
class ScratchTest {
	@Test
	void print() {
		for (float lean : new float[] {-0.4f, 0f, 0.3f, 0.6f, 0.9f}) {
			for (float sq : new float[] {0.1f, 0.3f}) {
				float[] r = FolkRig.stand();
				FolkPose.legs(r, -sq, 2f * sq, 0.25f);
				FolkPose.lean(r, lean);
				FolkRig.ground(r, FolkPose.MAN);
				double[] t = FolkPose.sex(r, FolkPose.MAN, 2, FolkPose.ERECT, Size.AVERAGE);
				double[] m = FolkPose.mouth(r, FolkPose.MAN);
				System.out.printf("MAN lean %.2f squat %.2f tip h %.3f fwd %.3f | head h %.3f fwd %.3f%n", lean, sq, t[0], t[1], m[0], m[1]);
			}
		}
	}
}
