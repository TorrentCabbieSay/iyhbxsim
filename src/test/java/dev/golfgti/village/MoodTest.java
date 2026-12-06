package dev.golfgti.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class MoodTest {
	@Test
	void sheBeginsContent() {
		assertEquals(Mood.CONTENT, Mood.of(Mood.START));
	}

	@Test
	void tipsLiftHerAndSheIsDelightedBeforeLong() {
		int points = Mood.START;
		int tips = 0;
		while (Mood.of(points) != Mood.DELIGHTED) {
			points = Mood.tipped(points, 1);
			tips++;
		}
		assertTrue(tips <= 4, "tips to delight: " + tips);
		assertEquals(Mood.MAX, Mood.tipped(Mood.MAX, 50));
	}

	@Test
	void withoutTipsSheGrowsBoredAndNoFurther() {
		int points = Mood.tipped(Mood.START, 10);
		assertEquals(Mood.DELIGHTED, Mood.of(points));
		for (int i = 0; i < 400; i++) {
			points = Mood.decayed(points);
		}
		assertEquals(0, points);
		assertEquals(Mood.BORED, Mood.of(points));
		assertEquals(0, Mood.decayed(0));
	}

	@Test
	void aSavedValueIsClamped() {
		assertEquals(0, Mood.clamp(-5));
		assertEquals(Mood.MAX, Mood.clamp(Mood.MAX + 1));
	}
}
