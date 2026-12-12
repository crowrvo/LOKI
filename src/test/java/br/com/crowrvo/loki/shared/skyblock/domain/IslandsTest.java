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
	void golemforgeIsMining() {
		assertTrue(Islands.mining("Golemforge"));
		assertTrue(Islands.mining("Dwarven Mines"));
		assertFalse(Islands.mining("Hub"));
	}
}
