package br.com.crowrvo.loki.mining.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommissionsTest {
	private static final List<String> TAB = List.of(
			"§9§lCommissions:",
			"§r§fRampart's Quarry Titanium: §r§c0%",
			"§r§fGoblin Slayer: §r§e53.8%",
			"§r§fRuby Gemstone Collector: §r§aDONE",
			"§9§lPowders:",
			"Mithril: §r§2154,515");

	@Test
	void readsCommissionsFromTheTab() {
		var c = Commissions.read(TabWidgets.parse(TAB));
		assertEquals(3, c.size());
		assertEquals(new Commissions.Commission("Goblin Slayer", 53.8, false), c.get(1));
		assertTrue(c.get(2).done());
	}

	@Test
	void writesTrackerLines() {
		var lines = Commissions.lines(Commissions.read(TabWidgets.parse(TAB)));
		assertEquals(List.of("§6Commissions §7(1/3)", "§e• §fRampart's Quarry Titanium §e0%", "§e• §fGoblin Slayer §e53.8%", "§a✔ §7Ruby Gemstone Collector §aDONE"), lines);
	}
}
