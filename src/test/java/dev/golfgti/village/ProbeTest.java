package dev.golfgti.village;
import org.junit.jupiter.api.Test;
class ProbeTest {
	@Test void probe() throws Exception {
		StringBuilder sb = new StringBuilder();
		for (int act = 0; act < 4; act++) {
			float[] r = FolkPose.rig(HoleActs.him(act), 0f, FolkPose.MAN);
			sb.append("act ").append(act).append(" stand ").append(HoleActs.stand(act)).append(" contactFwd ").append(HoleActs.his(act, 0f, Size.AVERAGE)[1]).append(" h ").append(HoleActs.his(act, 0f, Size.AVERAGE)[0]).append("\n");
			String[] names = {"head", "body", "pelvis", "rarm", "rfore", "larm", "lfore", "rleg", "rshin", "lleg", "lshin"};
			for (int part = 0; part < 11; part++) {
				double[] c = FolkRig.scene(r, FolkPose.MAN, part, 0, 0, 0);
				double[] e = FolkRig.scene(r, FolkPose.MAN, part, 0, part == 0 ? -8 : 4, 0);
				sb.append(String.format("  %s joint h%.2f f%.2f s%.2f | end h%.2f f%.2f%n", names[part], c[0], c[1], c[2], e[0], e[1]));
			}
		}
		java.nio.file.Files.writeString(java.nio.file.Path.of("/tmp/w/probe.txt"), sb.toString());
	}
}
