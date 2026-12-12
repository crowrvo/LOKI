package br.com.crowrvo.loki.fishing.domain;

import br.com.crowrvo.loki.fishing.domain.SeaCreatures.Creature;
import br.com.crowrvo.loki.fishing.domain.SeaCreatures.Rarity;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SeaCreaturesTest {
	@Test
	void recognisesRareSpawnsAndDoubleHooks() {
		SeaCreatures s = new SeaCreatures();
		Creature thunder = s.read("§cYou hear a massive rumble as Thunder emerges.", 0);
		assertEquals(new Creature("Thunder", Rarity.MYTHIC, false), thunder);
		assertNull(s.read("§b§lIt's a Double Hook!", 1000));
		Creature hydra = s.read("§cThe Water Hydra has come to test your strength.", 1500);
		assertEquals(Rarity.LEGENDARY, hydra.rarity());
		assertTrue(hydra.doubleHook());
		assertFalse(s.read("§cThe Water Hydra has come to test your strength.", 2000).doubleHook());
		assertNull(s.read("§aA Squid appeared.", 0));
	}
}
