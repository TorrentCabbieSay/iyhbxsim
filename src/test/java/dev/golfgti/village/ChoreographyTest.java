package dev.golfgti.village;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class ChoreographyTest {
	/** The music's sway: two beats of 12.5 ticks. */
	private static final int SWAY = 25;

	@Test
	void theClassicRoutineIsTheOriginalRoundOfEightMoves() {
		assertArrayEquals(new int[] {0, 1, 2, 3, 4, 5, 6, 7}, Choreography.order(Choreography.CLASSIC));
		assertEquals(1375, Choreography.cycle(Choreography.CLASSIC));
	}

	@Test
	void everyRoutineIsWholeSwaysLongSoTheBeatRunsOn() {
		for (int routine = 0; routine < Choreography.COUNT; routine++) {
			assertEquals(0, Choreography.cycle(routine) % SWAY, "routine " + routine);
			for (int move : Choreography.order(routine)) {
				assertTrue(move >= 0 && move < Choreography.LENGTH.length);
			}
		}
		for (int length : Choreography.LENGTH) {
			assertEquals(0, length % SWAY);
		}
	}

	@Test
	void routinesDifferFromOneAnother() {
		assertTrue(Choreography.COUNT >= 3);
		for (int a = 0; a < Choreography.COUNT; a++) {
			for (int b = 0; b < a; b++) {
				assertTrue(!Arrays.equals(Choreography.order(a), Choreography.order(b)), a + " and " + b);
				assertNotEquals(Choreography.cycle(a), Choreography.cycle(b));
			}
		}
	}

	@Test
	void aSavedNumberIsWrapped() {
		assertEquals(Choreography.CLASSIC, Choreography.routine(Choreography.COUNT));
		assertEquals(Choreography.COUNT - 1, Choreography.routine(-1));
	}
}
