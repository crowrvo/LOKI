package br.com.crowrvo.loki.waypoints.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class NeuIslandsTest {
	@Test
	void namesIslandsAndWarps() {
		assertEquals("Dungeon Hub", NeuIslands.of("dungeon_hub").name());
		assertEquals("dh", NeuIslands.of("dungeon_hub").warp());
		assertNull(NeuIslands.of("winter").warp());
		assertEquals("Some place", NeuIslands.of("some_place").name());
	}

	@Test
	void knowsWhereThePlayerIs() {
		assertTrue(NeuIslands.on("foraging_3", "Moonglade Marsh", false));
		assertFalse(NeuIslands.on("hub", "Dungeon Hub", false));
		assertTrue(NeuIslands.on("mining_1", "Golemforge", false));
		assertTrue(NeuIslands.on("rift", null, true));
		assertFalse(NeuIslands.on("hub", null, false));
	}
}
