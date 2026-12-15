package br.com.crowrvo.loki.shared.skyblock.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WorldInfoParsingTest {
	@Test
	void splitsTabIntoWidgets() {
		var sections = TabWidgets.parse(List.of(
				"§a§lPlayers §f(3)",
				"§8[§b250§8] §bCrowrvo",
				"§8[§a12§8] §7Someone",
				"",
				"§b§lInfo",
				"§e§lArea: §r§7Hub",
				"§e§lSkills: §r§aCombat 50",
				" Farming 40: §a32%",
				" Mining 30: §a12%",
				"§e§lEmpty:",
				"§d§lElection: §r§b1d 2h"));
		assertEquals(List.of("Players", "Area", "Skills", "Election"), sections.stream().map(TabWidgets.Section::title).toList());
		var players = sections.getFirst();
		assertEquals("3", players.value());
		assertEquals(2, players.lines().size());
		var skills = sections.get(2);
		assertEquals("Combat 50", skills.value());
		assertEquals(List.of("§r§aCombat 50", "Farming 40: §a32%", "Mining 30: §a12%"), skills.lines());
		assertEquals("Hub", sections.get(1).value());
		assertEquals("Hub", TabWidgets.area(sections));
		assertEquals("Catacombs", TabWidgets.area(TabWidgets.parse(List.of("§b§lDungeon: §r§7Catacombs"))));
		assertEquals("", TabWidgets.area(List.of()));
	}

	@Test
	void readsFieldsOfWidgets() {
		var sections = TabWidgets.parse(List.of(
				"§3§lAccount", " Gems: §r§a80",
				"§3§lCommissions", " §r§fLava Springs Mithril: §r§c0%",
				"§3§lPowders:", " Mithril: §r§2154,515", " Gemstone: §r§d7,596"));
		assertEquals("154,515", TabWidgets.field(sections, "Powders", "Mithril"));
		assertEquals("7,596", TabWidgets.field(sections, "Powders", "Gemstone"));
		assertEquals(null, TabWidgets.field(sections, "Powders", "Glacite"));
		assertEquals("80", TabWidgets.field(sections, null, "Gems"));
		assertEquals(null, TabWidgets.field(sections, "Account", "Mithril"));
	}

	@Test
	void footerTitlesWithoutColon() {
		var sections = TabWidgets.parse(List.of("§a§lActive Effects", "§7No effects active.", "§d§lCookie Buff", "§7Not active!"));
		assertEquals("Active Effects", sections.get(0).title());
		assertEquals(List.of("§7Not active!"), sections.get(1).lines());
	}

	@Test
	void readsSidebar() {
		var s = Sidebar.parse(List.of(
				"§712/04/26 §8m12AB",
				"",
				" Late Spring 5th",
				" §78:20pm §e☀",
				" §7⏣ §bHub",
				"",
				"Purse: §61,234,567",
				"Bits: §b1,234",
				"§fBrass: §c3,108§r§c§j",
				"§fSowdust: §2202,7§r§2§i§r§2§210",
				"",
				"Objective",
				"§eTalk to Elle",
				"",
				"§ewww.hypixel.net"));
		assertEquals("Hub", s.location());
		assertEquals("Late Spring 5th", s.date());
		assertEquals("8:20pm ☀", s.time());
		assertEquals("§61,234,567", s.currencies().get("Purse"));
		assertEquals("§b1,234", s.currencies().get("Bits"));
		assertEquals("202,710", TabWidgets.strip(s.currencies().get("Sowdust")));
		assertEquals("3,108", TabWidgets.strip(s.currencies().get("Brass")));
		assertEquals(List.of(List.of("Objective", "§eTalk to Elle")), s.groups());
	}

	@Test
	void sidebarColdAndHeat() {
		var cold = Sidebar.parse(List.of("§fCold: §b-6❄§r§b§s", "§eMine some ore"));
		assertEquals(6, cold.cold());
		assertEquals(Sidebar.NONE, cold.heat());
		assertEquals(List.of(List.of("§eMine some ore")), cold.groups());
		assertEquals(45, Sidebar.parse(List.of("Heat: §c♨45")).heat());
		assertEquals(Sidebar.NONE, Sidebar.parse(List.of("§eMine some ore")).cold());
	}

	@Test
	void sidebarLocationWithServerGlyph() {
		var s = Sidebar.parse(List.of("§7 §74:50pm§r§7§s", "§b §7 §bVillage§r§b§q", "§eMine some ore"));
		assertEquals("Village", s.location());
		assertEquals(List.of(List.of("§eMine some ore")), s.groups());
	}
}
