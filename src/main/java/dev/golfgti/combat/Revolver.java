package dev.golfgti.combat;

/**
 * What a double-action revolver is, apart from the game. Six chambers go round under the hammer; bringing the
 * hammer back turns the next one up, whether the thumb does it (single action: a light pull and a steady gun) or the
 * trigger finger in one long pull (double action: quicker, and the muzzle wanders). The hammer falls on whatever
 * is there: a round, a fired case or nothing. To load, the cylinder is swung out, the ejector throws out everything
 * that is in it if anything has been fired, and rounds go in one at a time.
 */
public final class Revolver {
	public static final int CHAMBERS = 6;
	public static final char EMPTY = '.';
	public static final char LIVE = 'r';
	public static final char FIRED = 'x';
	/** The quickest the trigger can be pulled through again, in ticks. */
	public static final int PULL_TICKS = 5;
	/** After a shot the gun has to come down before the thumb can bring the hammer back. */
	public static final int COCK_TICKS = 6;
	/** One round dropped into a chamber. */
	public static final int LOAD_TICKS = 8;
	/** The cylinder swung out and the ejector worked, or swung back in. */
	public static final int SWING_TICKS = 8;

	/** What the hammer fell on. */
	public enum Fall {
		SHOT, CLICK
	}

	/**
	 * The gun as it lies: what is in each chamber, in the order they come up; which of them is under the hammer;
	 * whether the cylinder is swung out; and whether the hammer is back.
	 */
	public record State(String cylinder, int at, boolean open, boolean cocked) {
		public static final State UNLOADED = new State("......", 0, false, false);

		public State {
			if (cylinder.length() != CHAMBERS) {
				cylinder = "......";
			}
			at = Math.floorMod(at, CHAMBERS);
		}

		public char under() {
			return this.cylinder.charAt(this.at);
		}

		public int count(char what) {
			int found = 0;
			for (int i = 0; i < CHAMBERS; i++) {
				if (this.cylinder.charAt(i) == what) {
					found++;
				}
			}
			return found;
		}

		/** The hammer brought back: the next chamber comes up. */
		public State cock() {
			return this.cocked || this.open ? this : new State(this.cylinder, this.at + 1, false, true);
		}

		/** What the falling hammer meets. An uncocked gun is cocked by the pull itself. */
		public Fall fall() {
			return cock().under() == LIVE ? Fall.SHOT : Fall.CLICK;
		}

		/** The gun after the trigger has been pulled through. */
		public State pulled() {
			State ready = cock();
			if (ready.under() != LIVE) {
				return new State(ready.cylinder, ready.at, false, false);
			}
			char[] chambers = ready.cylinder.toCharArray();
			chambers[ready.at] = FIRED;
			return new State(new String(chambers), ready.at, false, false);
		}

		/** Whether there is any reason to swing the cylinder out. */
		public boolean wantsLoading() {
			return count(LIVE) < CHAMBERS;
		}

		/**
		 * Swung out. The ejector works on all the chambers at once: if there is a fired case to be rid of, the rounds
		 * not yet fired come out with it.
		 */
		public State opened() {
			return new State(count(FIRED) > 0 ? "......" : this.cylinder, this.at, true, false);
		}

		/** How many unfired rounds the ejector throws out with the empties. */
		public int thrownOut() {
			return count(FIRED) > 0 ? count(LIVE) : 0;
		}

		/** One round into the first empty chamber. */
		public State loaded() {
			int free = this.cylinder.indexOf(EMPTY);
			if (!this.open || free < 0) {
				return this;
			}
			char[] chambers = this.cylinder.toCharArray();
			chambers[free] = LIVE;
			return new State(new String(chambers), this.at, true, false);
		}

		/** Swung back in, so that the first chamber is the next to come up. */
		public State closed() {
			return new State(this.cylinder, CHAMBERS - 1, false, false);
		}
	}

	private Revolver() {
	}

	/** How much of the kick is left this many ticks after the shot: sharper than a long gun's, and sooner over. */
	public static float kick(float ticks) {
		if (ticks < 0f || ticks > 10f) {
			return 0f;
		}
		return (float) ((1.0 - Math.exp(-ticks * 3.5)) * Math.exp(-ticks / 1.8));
	}
}
