package dev.golfgti.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FamiliarityTest {
	@Test
	void tiersBeginAtTheirThresholds() {
		assertEquals(Familiarity.STRANGER, Familiarity.tier(0));
		assertEquals(Familiarity.STRANGER, Familiarity.tier(Familiarity.FAMILIAR_AT - 1));
		assertEquals(Familiarity.FAMILIAR, Familiarity.tier(Familiarity.FAMILIAR_AT));
		assertEquals(Familiarity.FAMILIAR, Familiarity.tier(Familiarity.REGULAR_AT - 1));
		assertEquals(Familiarity.REGULAR, Familiarity.tier(Familiarity.REGULAR_AT));
		assertEquals(Familiarity.REGULAR, Familiarity.tier(Familiarity.CAP));
	}

	@Test
	void discountsAreModestAndGrowWithTheTier() {
		assertEquals(0, Familiarity.discount(Familiarity.STRANGER));
		assertTrue(Familiarity.discount(Familiarity.FAMILIAR) > 0);
		assertTrue(Familiarity.discount(Familiarity.REGULAR) > Familiarity.discount(Familiarity.FAMILIAR));
		assertTrue(Familiarity.discount(Familiarity.REGULAR) <= 20);
	}

	@Test
	void aStrangerPaysFullPriceAndARegularLess() {
		for (int service = 0; service < Services.COUNT; service++) {
			int base = Services.price(service);
			assertEquals(base, Familiarity.price(base, Familiarity.STRANGER));
			assertTrue(Familiarity.price(base, Familiarity.REGULAR) < base || base <= 5, "service " + service);
			assertTrue(Familiarity.price(base, Familiarity.REGULAR) >= 1);
			assertTrue(Familiarity.price(base, Familiarity.FAMILIAR) >= Familiarity.price(base, Familiarity.REGULAR));
		}
		assertEquals(38, Familiarity.price(Tipping.TOUCH, Familiarity.REGULAR));
		assertEquals(26, Familiarity.price(30, Familiarity.REGULAR));
		assertEquals(1, Familiarity.price(1, Familiarity.REGULAR));
	}

	@Test
	void aRegularIsDancedForLonger() {
		assertEquals(400, Familiarity.danceTicks(400, Familiarity.STRANGER));
		assertEquals(400, Familiarity.danceTicks(400, Familiarity.FAMILIAR));
		assertEquals(600, Familiarity.danceTicks(400, Familiarity.REGULAR));
	}
}
