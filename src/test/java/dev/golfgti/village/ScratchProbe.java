package dev.golfgti.village;

import org.junit.jupiter.api.Test;

class ScratchProbe {
	@Test
	void probe() {
		float s = FolkPose.MAN;
		float[] l = FolkPose.rig(Intimacy.LYING, 0f, s);
		System.out.println("PROBE lying mouth " + java.util.Arrays.toString(FolkPose.mouth(l, s)));
		System.out.println("PROBE lying sex1 " + java.util.Arrays.toString(FolkPose.sex(l, s, 1)));
		System.out.println("PROBE lying crotch " + java.util.Arrays.toString(FolkPose.crotch(l, s)));
		float[] b = FolkPose.rig(Intimacy.BENT, 0f, s);
		System.out.println("PROBE bent mouth " + java.util.Arrays.toString(FolkPose.mouth(b, s)) + " crotch " + java.util.Arrays.toString(FolkPose.crotch(b, s)));
	}
}
