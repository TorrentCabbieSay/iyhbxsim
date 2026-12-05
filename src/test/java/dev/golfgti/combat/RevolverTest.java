package dev.golfgti.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class RevolverTest {
	private static Revolver.State loaded(int rounds) {
		Revolver.State gun = Revolver.State.UNLOADED.opened();
		for (int i = 0; i < rounds; i++) {
			gun = gun.loaded();
		}
		return gun.closed();
	}

	@Test
	void sixShotsAndThenTheHammerFallsOnFiredCases() {
		Revolver.State gun = loaded(6);
		for (int shot = 0; shot < Revolver.CHAMBERS; shot++) {
			assertSame(Revolver.Fall.SHOT, gun.fall());
			gun = gun.pulled();
			assertEquals(shot + 1, gun.count(Revolver.FIRED));
			assertFalse(gun.cocked());
		}
		assertEquals(0, gun.count(Revolver.LIVE));
		assertSame(Revolver.Fall.CLICK, gun.fall());
		assertEquals(6, gun.pulled().count(Revolver.FIRED));
	}

	@Test
	void theFirstRoundInIsTheFirstUnderTheHammer() {
		Revolver.State gun = loaded(2);
		// Two rounds and four empty chambers: two shots, then four clicks, then the two fired cases come round again
		assertSame(Revolver.Fall.SHOT, gun.fall());
		gun = gun.pulled();
		assertSame(Revolver.Fall.SHOT, gun.fall());
		gun = gun.pulled();
		for (int i = 0; i < 6; i++) {
			assertSame(Revolver.Fall.CLICK, gun.fall());
			gun = gun.pulled();
		}
	}

	@Test
	void cockingTurnsTheCylinderOnceAndThePullDoesNotTurnItAgain() {
		Revolver.State gun = loaded(6);
		Revolver.State cocked = gun.cock();
		assertTrue(cocked.cocked());
		assertEquals(0, cocked.at());
		assertEquals(cocked, cocked.cock());
		// Single action and double action fire the same chamber
		assertEquals(gun.pulled(), cocked.pulled());
	}

	@Test
	void theEjectorEmptiesEveryChamberOnceAnythingHasBeenFired() {
		Revolver.State gun = loaded(6).pulled().pulled();
		assertEquals(4, gun.thrownOut());
		Revolver.State open = gun.opened();
		assertTrue(open.open());
		assertEquals(6, open.count(Revolver.EMPTY));
		// Nothing fired: topping up a part-filled cylinder throws nothing away
		Revolver.State part = loaded(3);
		assertEquals(0, part.thrownOut());
		assertEquals(3, part.opened().count(Revolver.LIVE));
		assertEquals(4, part.opened().loaded().count(Revolver.LIVE));
	}

	@Test
	void itNeitherLoadsShutNorFiresOpen() {
		assertEquals(0, Revolver.State.UNLOADED.loaded().count(Revolver.LIVE));
		Revolver.State open = loaded(6).opened();
		assertFalse(open.cock().cocked());
		assertFalse(loaded(6).wantsLoading());
		assertTrue(loaded(5).wantsLoading());
		assertEquals(6, open.loaded().loaded().count(Revolver.LIVE));
	}

	@Test
	void theBulletCarriesFurtherThanBuckshotAndTakesNothingOff() {
		Shotgun.Shell round = Shotgun.Shell.MAGNUM;
		assertEquals(1, round.pellets);
		assertFalse(round.severs);
		// Two or three to kill something of twenty, and still most of it left at fifty metres
		assertTrue(round.harmAt(5) > 10f && round.harmAt(5) < 20f);
		assertTrue(round.harmAt(50) / round.harm > 0.7f);
		assertTrue(round.harmAt(50) / round.harm > Shotgun.Shell.BUCKSHOT.harmAt(50) / Shotgun.Shell.BUCKSHOT.harm);
		assertTrue(round.dropAt(50) < 0.15);
	}

	@Test
	void theKickIsSharpAndSoonOver() {
		assertEquals(0f, Revolver.kick(0f), 1e-6);
		assertTrue(Revolver.kick(0.7f) > 0.5f);
		assertTrue(Revolver.kick(6f) < 0.05f);
		assertEquals(0f, Revolver.kick(Float.MAX_VALUE), 1e-6);
	}
}
