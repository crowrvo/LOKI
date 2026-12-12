package br.com.crowrvo.loki.packs.domain;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class SkyIslandTest {
	@Test
	void mapsTabAreasToCatharsisIslandIds() {
		assertEquals("dungeon", SkyIsland.of("Catacombs"));
		assertEquals("dungeon_hub", SkyIsland.of("Dungeon Hub"));
		assertEquals("dwarven_mines", SkyIsland.of("Dwarven Mines"));
		assertEquals("the_rift", SkyIsland.of("Wyld Woods"));
		assertEquals("galatea", SkyIsland.of("Moonglade Marsh"));
		assertEquals("the_park", SkyIsland.of("The Park"));
		assertNull(SkyIsland.of(""));
		assertNull(SkyIsland.of("Somewhere New"));
	}
}
