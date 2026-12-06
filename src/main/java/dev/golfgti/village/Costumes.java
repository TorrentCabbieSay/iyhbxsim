package dev.golfgti.village;

/**
 * Which costume numbers are worn where. The numbers of {@link DancerEntity} only ever grow, so that a dancer
 * saved before a costume was added looks the same after: the stage has latex, showgirl and cowgirl besides
 * its first three, the street dress, trench and leather besides its first.
 */
public final class Costumes {
	/** What a dancer of the stage may have for her own, and what a guest may ask of her at any time. */
	public static final int[] STAGE = {0, 1, 2, DancerEntity.LATEX, DancerEntity.SHOWGIRL, DancerEntity.COWGIRL};
	/** What a guest may ask of her in the VIP room where the game rule allows. */
	public static final int[] VIP = {DancerEntity.VIP_COSTUME, DancerEntity.TOPLESS};
	/** What the women of the streets wear, one each. */
	public static final int[] STREET = {DancerEntity.STREET_COSTUME, DancerEntity.STREET_DRESS, DancerEntity.STREET_TRENCH, DancerEntity.STREET_LEATHER};

	private Costumes() {
	}

	private static boolean in(int[] costumes, int costume) {
		for (int each : costumes) {
			if (each == costume) {
				return true;
			}
		}
		return false;
	}

	public static boolean stage(int costume) {
		return in(STAGE, costume);
	}

	public static boolean vip(int costume) {
		return in(VIP, costume);
	}

	/** Whether a guest may ask for it: any of the stage's, and the VIP room's where the game rule allows. */
	public static boolean askable(int costume, boolean adult) {
		return stage(costume) || adult && vip(costume);
	}

	/** A costume read from a save as the one that is hers: one that is not the stage's is put right. */
	public static int own(int saved) {
		return stage(saved) ? saved : STAGE[0];
	}

	/** The outfit of a streetwalker by its number, wrapped. */
	public static int street(int outfit) {
		return STREET[Math.floorMod(outfit, STREET.length)];
	}
}
