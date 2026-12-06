package dev.golfgti.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class RegularsTest {
	@Test
	void emeraldsAddUpAndMakeAGuestFamiliar() {
		Regulars regulars = new Regulars();
		UUID guest = UUID.randomUUID();
		assertEquals(Familiarity.STRANGER, regulars.tier(guest));
		regulars.add(guest, 6, 100L);
		regulars.add(guest, 4, 200L);
		assertEquals(10, regulars.emeralds(guest));
		assertEquals(Familiarity.FAMILIAR, regulars.tier(guest));
		regulars.add(guest, Familiarity.REGULAR_AT, 300L);
		assertEquals(Familiarity.REGULAR, regulars.tier(guest));
		assertEquals(1, regulars.size());
	}

	@Test
	void seeingAStrangerDoesNotMakeHimARegular() {
		Regulars regulars = new Regulars();
		UUID guest = UUID.randomUUID();
		regulars.seen(guest, 50L);
		assertEquals(0, regulars.size());
		assertEquals(0, regulars.emeralds(guest));
	}

	@Test
	void negativeAmountsAndOverflowAreHeldInCheck() {
		Regulars regulars = new Regulars();
		UUID guest = UUID.randomUUID();
		regulars.add(guest, -5, 1L);
		assertEquals(0, regulars.emeralds(guest));
		regulars.add(guest, Integer.MAX_VALUE, 2L);
		regulars.add(guest, Integer.MAX_VALUE, 3L);
		assertEquals(Familiarity.CAP, regulars.emeralds(guest));
	}

	@Test
	void onlySoManyAreKeptAndTheLeastRecentlySeenIsForgotten() {
		Regulars regulars = new Regulars();
		UUID first = UUID.randomUUID();
		regulars.add(first, 5, 1L);
		for (int i = 0; i < Regulars.MAX - 1; i++) {
			regulars.add(UUID.randomUUID(), 1, 10L + i);
		}
		assertEquals(Regulars.MAX, regulars.size());
		// Seen again, he is no longer the one to go
		regulars.seen(first, 1000L);
		UUID newcomer = UUID.randomUUID();
		regulars.add(newcomer, 1, 2000L);
		assertEquals(Regulars.MAX, regulars.size());
		assertEquals(5, regulars.emeralds(first));
		assertEquals(1, regulars.emeralds(newcomer));
		for (int i = 0; i < 50; i++) {
			regulars.add(UUID.randomUUID(), 1, 3000L + i);
		}
		assertEquals(Regulars.MAX, regulars.size());
		assertFalse(regulars.entries().stream().anyMatch(entry -> entry.guest().equals(first)));
	}

	@Test
	void whatIsLoadedFromASaveIsBoundedToo() {
		Regulars regulars = new Regulars();
		for (int i = 0; i < Regulars.MAX * 3; i++) {
			regulars.put(UUID.randomUUID(), i, i);
		}
		assertEquals(Regulars.MAX, regulars.size());
		assertTrue(regulars.entries().stream().allMatch(entry -> entry.seen() >= Regulars.MAX * 2));
	}
}
