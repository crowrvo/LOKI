package br.com.crowrvo.loki.quests.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.*;

class GoalsTest {
	private static final Goals.Tracker NONE = goal -> 0;
	private static final Function<String, String> NAME = id -> id.equals("ENCHANTED_DIAMOND") ? "Enchanted Diamond" : id;

	@Test
	void tracksOwnGoals() {
		Goals g = new Goals();
		assertTrue(g.add("§aKill 100 zealots"));
		assertTrue(g.add("Buy a Terminator"));
		assertFalse(g.add("   "));
		assertTrue(g.toggle(1));
		assertFalse(g.toggle(3));
		assertEquals(List.of("§6My Quests §7(1/2)", "§e• §fBuy a Terminator"), g.lines(3, NONE, NAME));
		assertEquals(1, g.clearDone(NONE));
		assertTrue(g.remove(1));
		assertEquals(List.of(), g.lines(3, NONE, NAME));
	}

	@Test
	void followsItemsInTheStash() {
		Goals g = new Goals();
		Map<String, String> ids = Map.of("enchanted diamond", "ENCHANTED_DIAMOND");
		g.add("1.5k Enchanted Diamond", name -> ids.get(name.toLowerCase()));
		g.add("100 zealots", name -> ids.get(name.toLowerCase()));
		assertEquals("ENCHANTED_DIAMOND", g.all().getFirst().item());
		assertEquals(1500, g.all().getFirst().amount());
		assertNull(g.all().get(1).item());
		assertEquals("§e• §fEnchanted Diamond §7(40/1,500)", g.lines(3, (Goals.Tracker) goal -> 40, NAME).get(1));
		assertEquals(List.of("§6My Quests §7(1/2)", "§e• §f100 zealots"), g.lines(3, (Goals.Tracker) goal -> 2000, NAME));
	}

	@Test
	void readsAmountAfterTheNameAndCollections() {
		Goals g = new Goals();
		Map<String, String> ids = Map.of("copper ingot", "COPPER_INGOT");
		g.add("Copper Ingot 50k", name -> ids.get(name.toLowerCase()));
		g.add("50k Copper Ingot collection", name -> ids.get(name.toLowerCase()));
		g.add("copper 50k", name -> ids.get(name.toLowerCase()));
		assertEquals(new Goals.Goal("Copper Ingot 50k", false, "COPPER_INGOT", 50_000, false), g.all().getFirst());
		assertTrue(g.all().get(1).collection());
		assertFalse(g.all().get(2).tracked());
		assertTrue(g.anyCollection());
		assertEquals("§e• §fCopper Ingot Collection §7(151/50,000)", g.lines(3, (Goals.Tracker) goal -> goal.collection() ? 151 : 0, id -> "Copper Ingot").get(2));
	}

	@Test
	void followsEveryCollectionTier() {
		Goals g = new Goals();
		g.add("Copper Ingot collection", name -> name.equalsIgnoreCase("copper ingot") ? "COPPER_INGOT" : null);
		Goals.Goal goal = g.all().getFirst();
		assertTrue(goal.allTiers());
		long[] have = {151};
		Goals.Tracker t = new Goals.Tracker() {
			public long count(Goals.Goal x) {
				return have[0];
			}

			public long[] tiers(String id) {
				return new long[] {50, 100, 250, 1000};
			}
		};
		assertEquals("§e• §fCopper Ingot Collection III §7(151/250) §82/4", g.lines(3, t, id -> "Copper Ingot").get(1));
		have[0] = 1000;
		assertTrue(goal.finished(t));
		assertFalse(goal.finished(x -> 5000));
	}

	@Test
	void saysWhenEverythingIsDone() {
		Goals g = new Goals();
		g.add("Reach Combat 50");
		g.toggle(1);
		assertEquals(List.of("§6My Quests §7(1/1)", "§a✔ §7All done"), g.lines(3, NONE, NAME));
	}

	@Test
	void addsStructuredGoalsAndReorders() {
		Goals g = new Goals();
		assertTrue(g.track("ENCHANTED_DIAMOND", "Enchanted Diamond", 1500, false));
		assertFalse(g.track("ENCHANTED_DIAMOND", "Enchanted Diamond", 0, false));
		assertFalse(g.track(null, "Zealot", 10, false));
		assertTrue(g.track("MITHRIL_ORE", "Mithril", 0, true));
		assertEquals("1,500 Enchanted Diamond", g.all().getFirst().text());
		assertEquals("Mithril collection", g.all().get(1).text());
		assertTrue(g.all().get(1).allTiers());
		assertTrue(g.move(2, -1));
		assertEquals("MITHRIL_ORE", g.all().getFirst().item());
		assertFalse(g.move(1, -1));
		assertFalse(g.move(2, 1));
	}

	@Test
	void countsOwnKillsOfAMob() {
		Goals g = new Goals();
		Map<String, String> families = Map.of("zombie", "Zombie");
		g.add("500 Zombie kills", name -> "ZOMBIE_ITEM", name -> families.get(name.toLowerCase()));
		g.add("Kill 2 zealots");
		g.add("Zombie kills");
		Goals.Goal goal = g.all().getFirst();
		assertEquals("Zombie", goal.mob());
		assertTrue(goal.kills());
		assertEquals(500, goal.amount());
		assertNull(goal.item());
		assertFalse(g.all().get(2).tracked());
		assertTrue(g.anyKills());
		assertTrue(g.killed("Graveyard Zombie"));
		assertTrue(g.killed("Zealot"));
		assertTrue(g.killed("Zealot"));
		assertFalse(g.killed("Zealot"));
		assertFalse(g.killed("Skeleton"));
		assertEquals(1, g.all().getFirst().killed());
		assertTrue(g.all().get(1).finished(NONE));
		assertEquals(List.of("§6My Quests §7(1/3)", "§e• §fZombie Kills §7(1/500)", "§e• §fZombie kills"), g.lines(3, NONE, NAME));
	}

	@Test
	void followsBestiaryFamilies() {
		Goals g = new Goals();
		Map<String, String> families = Map.of("zombie", "Zombie");
		g.add("Zombie bestiary", name -> null, name -> families.get(name.toLowerCase()));
		g.add("1k Zombie bestiary", name -> null, name -> families.get(name.toLowerCase()));
		g.add("Zealot bestiary", name -> null, name -> families.get(name.toLowerCase()));
		assertTrue(g.trackMob("Wolf", 0, true));
		assertFalse(g.trackMob("Wolf", 0, false));
		assertTrue(g.trackMob("Wolf", 50, false));
		assertEquals("50 Wolf kills", g.all().getLast().text());
		assertTrue(g.all().getFirst().allTiers());
		assertEquals(1000, g.all().get(1).amount());
		assertFalse(g.all().get(2).tracked());
		assertTrue(g.anyBestiary());
		Goals.Tracker t = new Goals.Tracker() {
			public long count(Goals.Goal x) {
				return x.bestiary() ? 150 : 0;
			}

			public long[] bestiaryTiers(String family) {
				return new long[] {10, 100, 1_000};
			}
		};
		assertEquals("§e• §fZombie Bestiary III §7(150/1,000) §82/3", g.lines(5, t, NAME).get(1));
		assertEquals("§e• §fZombie Bestiary §7(150/1,000)", g.lines(5, t, NAME).get(2));
		assertTrue(g.toggle(1));
		assertTrue(g.all().getFirst().done());
		assertEquals("Zombie", g.all().getFirst().mob());
	}

	@Test
	void matchesMobNamesLoosely() {
		assertTrue(Goals.sameMob("Zombies", "Zombie"));
		assertTrue(Goals.sameMob("witches", "Witch"));
		assertTrue(Goals.sameMob("Wetwing", "aCorrupted Wetwing a"));
		assertFalse(Goals.sameMob("Zombie", "Zombified Pigman"));
		assertFalse(Goals.sameMob("", "Zombie"));
	}
}
