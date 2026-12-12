package br.com.crowrvo.loki.codex.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UnlocksTest {
	@Test
	void readsCollectionTiers() {
		assertEquals(List.of(new Unlocks.Need(Unlocks.Kind.COLLECTION, "Iron Ingot", 3, "Iron Ingot III")), Unlocks.parse("Requires: Iron Ingot III"));
		assertEquals(9, Unlocks.parse("Requires: Gemstone IX").getFirst().level());
		assertEquals(14, Unlocks.roman("XIV"));
	}

	@Test
	void readsHotmSlayerAndCombinations() {
		List<Unlocks.Need> both = Unlocks.parse("Requires: Gemstone X & HotM 5");
		assertEquals(2, both.size());
		assertEquals(new Unlocks.Need(Unlocks.Kind.COLLECTION, "Gemstone", 10, "Gemstone X"), both.get(0));
		assertEquals(new Unlocks.Need(Unlocks.Kind.HOTM, "HotM", 5, "HotM 5"), both.get(1));
		assertEquals(new Unlocks.Need(Unlocks.Kind.SLAYER, "Wolf Slayer", 7, "Wolf Slayer 7"), Unlocks.parse("Requires: Wolf Slayer 7").getFirst());
	}

	@Test
	void ignoresTextWithoutRequirements() {
		assertTrue(Unlocks.parse("").isEmpty());
		assertTrue(Unlocks.parse(null).isEmpty());
		assertTrue(Unlocks.parse("30m").isEmpty());
	}
}
