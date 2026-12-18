package br.com.crowrvo.loki.chronicle.domain;

import br.com.crowrvo.loki.chronicle.domain.Chronicle.Group;
import br.com.crowrvo.loki.chronicle.domain.Chronicle.Line;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChronicleTest {
	private static final long NOW = 1_000_000_000_000L, H = 3_600_000L;

	private static final List<String> FOOTER = List.of(
			"§a§lActive Effects",
			"§7You have a §r§cGod Potion §r§7active! §r§d4 hours",
			"§dGlowing Mush Mixin I§r §r§f2d",
			"§7You have §r§e3 §r§7non-god effects.",
			"§7Use \"§r§6/effects§r§7\" to see them!",
			"§d§lCookie Buff",
			"§7Not active! Obtain booster cookies from the community",
			"§7shop in the hub.");

	private static final List<String> TAB = List.of(
			"§e§lArea: §r§7Dwarven Mines",
			" Server: §r§8mini23AN",
			" Gems: §r§a80",
			" Fairy Souls: §r§d14§r§7/§r§d15",
			"§e§lCommissions:",
			" Cliffside Veins Titanium: §r§c0%",
			" Lava Springs Mithril: §r§c0%",
			"§e§lProfile: §r§aPeach ♲",
			" SB Level: §r§8[§r§d344§r§8] §r§b92§r§3/§r§b100 XP",
			" Bank: §r§645M",
			" Interest: §r§b3 Hours §r§7(§r§6427k§r§7)",
			"§e§lForges:",
			" 1) §r§7EMPTY",
			" 2) §r§9Refined Diamond §r§e3h 20m",
			" 3) §r§aGemstone Mixture §r§aReady!",
			"§e§lPowders:",
			" Mithril: §r§2153,478",
			"§e§lEvent: §r§dHoppity's Hunt",
			" Ends In: §r§e3h");

	private static Chronicle read() {
		Chronicle c = new Chronicle();
		c.readFooter(TabWidgets.parse(FOOTER), NOW);
		c.readTab(TabWidgets.parse(TAB), NOW);
		c.readSidebar(Map.of("Purse", "§61,763,958", "Bits", "§b29,108", "Slayer", "x"));
		return c;
	}

	private static Group group(Chronicle c, String title) {
		return c.view(NOW).stream().filter(g -> g.title().equals(title)).findFirst().orElse(null);
	}

	private static String value(Group g, String labelPart) {
		return g.lines().stream().filter(l -> TabWidgets.strip(l.label()).contains(labelPart)).map(Line::value).findFirst().orElse(null);
	}

	@Test
	void readsBuffsFromTheFooter() {
		Chronicle c = read();
		assertEquals(Chronicle.INACTIVE, c.ends.get("cookie"));
		assertEquals(NOW + 4 * H, c.ends.get("god"));
		assertEquals(NOW + 48 * H, c.ends.get("effect:Glowing Mush Mixin I"));
		Group buffs = group(c, "Blessings");
		assertEquals("§cNot active", value(buffs, "Booster Cookie"));
		assertEquals("§a4h 0m", value(buffs, "God Potion"));
		assertEquals("§a2d 0h", value(buffs, "Glowing Mush Mixin I"));
		assertEquals("§e3 §8/effects", value(buffs, "Other effects"));
	}

	@Test
	void readsTheCookieFromTheTabWithoutTheFooter() {
		Chronicle c = new Chronicle();
		c.readTab(TabWidgets.parse(List.of("               §r§3§lInfo", "§b§lArea: §r§7Private Island", " §r§dCookie Buff§r§f: §r§c§lINACTIVE")), NOW);
		assertEquals(Chronicle.INACTIVE, c.ends.get("cookie"));
		c.readTab(TabWidgets.parse(List.of("               §r§3§lInfo", "§b§lArea: §r§7Private Island", " §r§dCookie Buff§r§f: §r§e3d 4h")), NOW);
		assertEquals(NOW + 3 * 24 * H + 4 * H, c.ends.get("cookie"));
	}

	@Test
	void gardenTimersKeepTheirEndAway() {
		Chronicle c = new Chronicle();
		c.readTab(TabWidgets.parse(List.of("§2§lPests:", " Alive: §r§a0", " Spray: §r§aFine Flour §r§7(30m)", " Repellent: §r§7None",
				" Cooldown: §r§e2m 30s", "§b§lVisitors: §r§f(3)", " Next Visitor: §r§b5m")), NOW);
		assertEquals(NOW + H / 2, c.ends.get("garden:spray"));
		assertNull(c.ends.get("garden:repellent"));
		assertEquals(NOW + 150_000, c.ends.get("garden:pests"));
		assertEquals(NOW + 300_000, c.ends.get("garden:visitor"));
		assertEquals(List.of("§aGarden §7a new visitor arrived"), c.due(NOW + 400_000, new java.util.HashSet<>()).stream().filter(s -> s.contains("visitor")).toList());
		c.readTab(TabWidgets.parse(List.of("§b§lVisitors: §r§f(5)", " Next Visitor: §r§c§lQueue Full!")), NOW);
		assertNull(c.ends.get("garden:visitor"));
		assertEquals(NOW + H / 2, c.ends.get("garden:spray"), "away from the Garden the spray keeps counting");
	}

	@Test
	void coarseTimersDoNotJump() {
		Chronicle c = read();
		c.readFooter(TabWidgets.parse(FOOTER), NOW + H / 3);
		assertEquals(NOW + 4 * H, c.ends.get("god"));
		c.readFooter(TabWidgets.parse(List.of("§a§lActive Effects", "§7You have a §r§cGod Potion §r§7active! §r§d2 hours")), NOW + 3 * H + H / 2);
		assertEquals(NOW + 5 * H + H / 2, c.ends.get("god"));
		assertNull(c.ends.get("effect:Glowing Mush Mixin I"), "an effect no longer listed is gone");
	}

	@Test
	void tellsOnceWhenATimerRunsOut() {
		Chronicle c = read();
		Set<String> told = new HashSet<>();
		assertEquals(List.of("§7Forge 3: §fGemstone Mixture §ais ready"), c.due(NOW, told));
		assertTrue(c.due(NOW + 4 * H, told).contains("§cGod Potion §7ran out"));
		assertEquals(List.of(), c.due(NOW + 5 * H, told), "told only once");
		assertTrue(c.due(NOW + 49 * H, told).contains("§dGlowing Mush Mixin I §7ran out"));
		c.ends.put("god", NOW + 60 * H);
		c.due(NOW + 50 * H, told);
		assertEquals(List.of("§cGod Potion §7ran out"), c.due(NOW + 61 * H, told), "a new potion is told again");
	}

	@Test
	void readsTimersAndAccountFromTheTab() {
		Chronicle c = read();
		assertEquals(NOW + 3 * H, c.ends.get("interest"));
		assertEquals(NOW + 3 * H, c.ends.get("event"));
		assertNull(c.ends.get("forge:1"));
		assertEquals(NOW + 3 * H + 20 * 60_000, c.ends.get("forge:2"));
		assertEquals(NOW, c.ends.get("forge:3"));
		assertEquals("Refined Diamond", c.labels.get("forge:2"));
		assertEquals("Gemstone Mixture", c.labels.get("forge:3"));

		Group timers = group(c, "Dailies & timers");
		assertEquals("§a3h 0m", value(timers, "Hoppity's Hunt"));
		assertEquals("§a3h 0m", value(timers, "Bank interest"));
		assertTrue(TabWidgets.strip(timers.lines().stream().filter(l -> l.label().contains("Bank interest")).findFirst().orElseThrow().label()).contains("427k"));
		assertEquals("§aReady", value(timers, "Gemstone Mixture"));
		assertEquals("§r§c0%", value(timers, "Cliffside Veins Titanium"));

		Group acc = group(c, "Account");
		assertEquals("§r§645M", value(acc, "Bank"));
		assertEquals("§61,763,958", value(acc, "Purse"));
		assertEquals("§r§d14§r§7/§r§d15", value(acc, "Fairy Souls"));
		assertEquals("§r§2153,478", value(acc, "Mithril"));
		assertNull(value(acc, "Slayer"));
	}

	@Test
	void readsDailyNotesFromChat() {
		Chronicle c = new Chronicle();
		c.readChat("§eNew buff§r: §r§fGain §r§6+50 Fig Fortune§r§f.", NOW);
		c.readChat("§aYou have §b47 §aunclaimed leveling rewards!", NOW);
		c.readChat("§f       §7You have §31 §7pending §3Bestiary Milestone §7to be claimed!", NOW);
		c.readChat("§eYou haven't claimed your §r§6Holidays Rewards §r§eyet!", NOW);
		assertEquals("§fGain +50 Fig Fortune.", value(group(c, "Blessings"), "Lottery"));
		Group claim = group(c, "To claim");
		assertEquals("§e47", value(claim, "Leveling rewards"));
		assertEquals("§eclaim", value(claim, "Bestiary milestones"));
		assertEquals("§eclaim", value(claim, "Holidays Rewards"));
		assertNull(c.view(NOW + 25 * H).stream().filter(g -> g.title().equals("To claim")).findFirst().orElse(null));
	}

	@Test
	void survivesSaving() {
		Chronicle c = Chronicle.fromJson(read().toJson());
		assertEquals(NOW + 4 * H, c.ends.get("god"));
		assertEquals("Refined Diamond", c.labels.get("forge:2"));
		assertNotNull(group(c, "Account"));
		assertFalse(Chronicle.fromJson("{}").view(NOW).isEmpty(), "an empty file still shows the cookie line");
	}

	@Test
	void parsesDurations() {
		assertEquals(new Durations.Duration(14400, 3600), Durations.parse("active! 4 hours"));
		assertEquals(new Durations.Duration(98700, 60), Durations.parse("1d 3h 25m left"));
		assertEquals(new Durations.Duration(10800, 3600), Durations.parse("3 Hours (427k)"));
		assertNull(Durations.parse("Not active!"));
		assertEquals("4m 05s", Durations.format(245));
		assertEquals("2d 4h", Durations.format(2 * 86400 + 4 * 3600 + 59));
	}
}
