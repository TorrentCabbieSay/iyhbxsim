package dev.golfgti.combat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dev.golfgti.combat.Melee.Zone;
import dev.golfgti.combat.WeaponItem.Kind;
import net.minecraft.world.Difficulty;
import org.junit.jupiter.api.Test;

class MeleeTest {
	@Test
	void theFasterTheViewTurnsTheHarderTheCut() {
		assertEquals(0.35f, Melee.swing(3.3, 2f), 1.0e-6f);
		assertTrue(Melee.swing(3.3, 10f) < Melee.swing(3.3, 15f));
		assertEquals(1.5f, Melee.swing(3.3, 40f), 1.0e-6f);
		// The same turn of the wrist moves the end of a longer weapon faster
		assertTrue(Melee.swing(3.3, 10f) > Melee.swing(2.8, 10f));
	}

	@Test
	void aBlowLandsOnThePartItMeets() {
		assertEquals(Zone.HEAD, Melee.zone(0.9f, 0f, true));
		assertEquals(Zone.TORSO, Melee.zone(0.6f, 0.2f, true));
		assertEquals(Zone.ARM, Melee.zone(0.6f, -0.8f, true));
		assertEquals(Zone.LEG, Melee.zone(0.2f, 0.9f, true));
		// A cow has no head on top of it
		assertEquals(Zone.TORSO, Melee.zone(0.9f, 0f, false));
		assertEquals(Zone.LEG, Melee.zone(0.2f, 0f, false));
	}

	@Test
	void theHeadTakesMostAndALimbLeast() {
		float head = Melee.harm(Kind.LONGSWORD, false, false, 15f, false, false, Zone.HEAD, 0f);
		float torso = Melee.harm(Kind.LONGSWORD, false, false, 15f, false, false, Zone.TORSO, 0f);
		float arm = Melee.harm(Kind.LONGSWORD, false, false, 15f, false, false, Zone.ARM, 0f);
		assertTrue(head > torso && torso > arm);
		assertEquals(Kind.LONGSWORD.cut * Melee.swing(Kind.LONGSWORD.reach, 15f), torso, 1.0e-5f);
	}

	@Test
	void armourIsLittleHelpAgainstAMaceOrAHalfSwordedPoint() {
		float bare = Melee.harm(Kind.FLANGED_MACE, false, false, 15f, false, false, Zone.TORSO, 0f);
		float plate = Melee.harm(Kind.FLANGED_MACE, false, false, 15f, false, false, Zone.TORSO, 20f);
		assertEquals(bare * 1.8f, plate, 1.0e-4f);
		assertEquals(1f, Melee.pierce(Kind.LONGSWORD, false, false, 20f));
		assertEquals(1f, Melee.pierce(Kind.LONGSWORD, true, false, 20f));
		assertEquals(1.6f, Melee.pierce(Kind.LONGSWORD, true, true, 20f), 1.0e-6f);
		assertTrue(Melee.harm(Kind.LONGSWORD, true, true, 0f, false, false, Zone.TORSO, 0f) > Melee.harm(Kind.LONGSWORD, true, false, 0f, false, false, Zone.TORSO, 0f));
		// Only the sword has a point worth gripping the blade for
		assertEquals(Kind.BATTLE_AXE.thrust, Melee.harm(Kind.BATTLE_AXE, true, true, 0f, false, false, Zone.TORSO, 0f));
	}

	@Test
	void onlyAHardCutWithAnEdgeTakesAnythingOff() {
		assertTrue(Melee.severs(Kind.BATTLE_AXE, false, 12f));
		assertFalse(Melee.severs(Kind.LONGSWORD, false, 10f));
		assertTrue(Melee.severs(Kind.LONGSWORD, false, 14f));
		assertFalse(Melee.severs(Kind.LONGSWORD, true, 30f));
		assertFalse(Melee.severs(Kind.FLANGED_MACE, false, 40f));
	}

	@Test
	void aGuardedBlowIsReckonedFromWhatItWasBeforeTheDifficulty() {
		assertEquals(6f, Melee.unscaled(6f, Difficulty.NORMAL));
		assertEquals(6f, Melee.unscaled(9f, Difficulty.HARD));
		assertEquals(6f, Melee.unscaled(4f, Difficulty.EASY));
		assertEquals(1.5f, Melee.unscaled(1.5f, Difficulty.EASY));
	}
}
