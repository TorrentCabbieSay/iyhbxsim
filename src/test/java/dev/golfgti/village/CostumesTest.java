package dev.golfgti.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class CostumesTest {
	@Test
	void theOldNumbersAreWhereTheyWere() {
		assertEquals(3, DancerEntity.VIP_COSTUME);
		assertEquals(4, DancerEntity.TOPLESS);
		assertEquals(5, DancerEntity.NUDE);
		assertEquals(6, DancerEntity.STREET_COSTUME);
		for (int old = 0; old <= 2; old++) {
			assertTrue(Costumes.stage(old));
			assertEquals(old, Costumes.own(old));
		}
		assertEquals(DancerEntity.STREET_COSTUME, Costumes.street(0));
	}

	@Test
	void everyCostumeBelongsToOnePlaceAndIsInRange() {
		Set<Integer> seen = new HashSet<>();
		for (int[] group : new int[][] {Costumes.STAGE, Costumes.VIP, Costumes.STREET}) {
			for (int costume : group) {
				assertTrue(costume >= 0 && costume < DancerEntity.ALL_COSTUMES);
				assertTrue(seen.add(costume), "costume " + costume + " listed twice");
			}
		}
		assertTrue(Costumes.STAGE.length >= 6);
		assertTrue(Costumes.STREET.length >= 4);
		assertFalse(seen.contains(DancerEntity.NUDE));
	}

	@Test
	void aGuestMayAskForTheStageAndWhereAllowedTheVipRoom() {
		for (int costume = -2; costume < DancerEntity.ALL_COSTUMES + 2; costume++) {
			boolean stage = Costumes.stage(costume);
			boolean vip = Costumes.vip(costume);
			assertEquals(stage, Costumes.askable(costume, false), "costume " + costume);
			assertEquals(stage || vip, Costumes.askable(costume, true), "costume " + costume);
		}
		assertFalse(Costumes.askable(DancerEntity.NUDE, true));
		assertFalse(Costumes.askable(DancerEntity.STREET_COSTUME, true));
		assertFalse(Costumes.askable(DancerEntity.STREET_DRESS, true));
		assertTrue(Costumes.askable(DancerEntity.LATEX, false));
		assertFalse(Costumes.askable(DancerEntity.TOPLESS, false));
	}

	@Test
	void aBadSavedOwnCostumeIsPutRight() {
		assertEquals(Costumes.STAGE[0], Costumes.own(DancerEntity.NUDE));
		assertEquals(Costumes.STAGE[0], Costumes.own(99));
		assertTrue(Costumes.stage(Costumes.own(-4)));
	}

	@Test
	void streetOutfitsWrap() {
		assertEquals(Costumes.STREET[0], Costumes.street(Costumes.STREET.length));
		assertEquals(Costumes.STREET[Costumes.STREET.length - 1], Costumes.street(-1));
	}
}
