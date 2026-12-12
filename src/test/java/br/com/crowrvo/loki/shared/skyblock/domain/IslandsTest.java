package br.com.crowrvo.loki.shared.skyblock.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class IslandsTest {
	@Test
	void galateaIslandsAreForaging() {
		assertTrue(Islands.foraging("Moonglade Marsh"));
		assertTrue(Islands.foraging("Torrhus Canyon"));
		assertTrue(Islands.foraging("The Park"));
		assertFalse(Islands.foraging("Backwater Bayou"));
		assertFalse(Islands.foraging(null));
	}

	@Test
	void catacombsAreDungeons() {
		assertTrue(Islands.dungeon("Catacombs (F7)", ""));
		assertTrue(Islands.dungeon("", "The Catacombs (M3)"));
		assertFalse(Islands.dungeon("Dungeon Hub", "Dungeon Hub"));
		assertFalse(Islands.dungeon(null, null));
	}

	@Test
	void golemforgeIsMining() {
		assertTrue(Islands.mining("Golemforge"));
		assertTrue(Islands.mining("Dwarven Mines"));
		assertFalse(Islands.mining("Hub"));
	}
}
