package br.com.crowrvo.loki.quests.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class MobNamesTest {
	@Test
	void keepsCleanNamesOnce() {
		MobNames n = new MobNames();
		assertTrue(n.add("Chillshot"));
		assertFalse(n.add("chillshot"));
		assertTrue(n.add("a Graveyard Zombie a"));
		assertFalse(n.add("aCorrupted Wetwing a"));
		assertFalse(n.add("Zombie 22"));
		assertFalse(n.add("Ox"));
		assertTrue(n.add("Zombie"));
		assertTrue(n.contains("graveyard zombie"));
		assertEquals(List.of("Chillshot", "Graveyard Zombie", "Zombie"), n.all());
		assertEquals(List.of("Zombie", "Graveyard Zombie"), n.matching("zom", 5));
		assertEquals(List.of("Zombie"), n.matching("zom", 1));
	}
}
