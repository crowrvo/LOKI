package br.com.crowrvo.loki.mining.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiningSessionTest {
	private static final List<String> TAB = List.of(
			"§9§lCommissions:",
			"§r§fRampart's Quarry Titanium: §r§c0%",
			"§r§fGoblin Slayer: §r§e53.8%",
			"§r§fRuby Gemstone Collector: §r§aDONE",
			"§9§lPowders:",
			"Mithril: §r§2154,515",
			"Gemstone: §r§d7,596",
			"Glacite: §r§b5,869");

	@Test
	void readsCommissionsAndPowdersFromTheTab() {
		var tab = TabWidgets.parse(TAB);
		assertEquals(Map.of("Mithril", 154_515L, "Gemstone", 7_596L, "Glacite", 5_869L), MiningSession.powders(tab));
		var c = MiningSession.commissions(tab);
		assertEquals(3, c.size());
		assertEquals(new MiningSession.Commission("Goblin Slayer", 53.8, false), c.get(1));
		assertTrue(c.get(2).done());
	}

	@Test
	void ratesPowderAndRestartsAfterSpendingOrIdling() {
		MiningSession s = new MiningSession();
		long t = 1_000_000;
		s.update(Map.of("Mithril", 1000L), t);
		s.update(Map.of("Mithril", 1500L), t + 30_000);
		assertEquals(0, s.perHour("Mithril", t + 30_000));
		s.update(Map.of("Mithril", 3000L), t + 120_000);
		assertEquals(2000 * 30.0, s.perHour("Mithril", t + 120_000), 1e-9);
		s.update(Map.of("Mithril", 500L), t + 130_000);
		assertEquals(0, s.gained("Mithril"));
		s.update(Map.of("Mithril", 900L), t + 600_000);
		assertEquals(0, s.gained("Mithril"));
	}
}
