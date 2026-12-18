package br.com.crowrvo.loki.shared.skyblock.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TabExpectationsTest {
	private static final List<String> INFO = List.of("               §r§3§lInfo", "§b§lArea: §r§7Garden", " §r§dCookie Buff§r§f: §r§c§lINACTIVE");

	@Test
	void asksOnlyForWhatTheIslandUses() {
		var tab = TabWidgets.parse(INFO);
		assertEquals(List.of(), TabExpectations.missing("Private Island", tab, List.of()));
		assertEquals(List.of("Pests", "Visitors"), TabExpectations.missing("Garden", tab, List.of()));
		assertEquals(List.of("Commissions", "Powders"), TabExpectations.missing("Dwarven Mines", tab, List.of()));
	}

	@Test
	void cookieFromTheTabOrTheFooter() {
		var bare = TabWidgets.parse(List.of("               §r§3§lInfo", "§b§lArea: §r§7Hub"));
		assertEquals(List.of("Cookie Buff"), TabExpectations.missing("Hub", bare, List.of()));
		assertEquals(List.of(), TabExpectations.missing("Hub", bare, TabWidgets.parse(List.of("§d§lCookie Buff", "§7Not active!"))));
	}

	@Test
	void quietWithoutATabInTheRiftAndInDungeons() {
		assertEquals(List.of(), TabExpectations.missing("Hub", List.of(), List.of()));
		var bare = TabWidgets.parse(List.of("               §r§3§lInfo", "§b§lArea: §r§7x"));
		assertEquals(List.of(), TabExpectations.missing("Wyld Woods", bare, List.of()));
		assertEquals(List.of(), TabExpectations.missing("Catacombs (F7)", bare, List.of()));
	}
}
