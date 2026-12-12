package br.com.crowrvo.loki.quests.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.viewer.domain.Bestiary;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BestiaryCountsTest {
	private static final Bestiary.Family ZOMBIE = new Bestiary.Family("Zombie", 2_500, List.of("zombie_1", "zombie_villager_1"), new long[] {10, 100, 1_000, 2_500, 5_000});
	private static final List<Bestiary.Island> HUB = List.of(new Bestiary.Island("Hub", List.of(ZOMBIE)));

	@Test
	void readsTheTabWidget() {
		BestiaryCounts c = new BestiaryCounts();
		assertTrue(c.tab(List.of(" Slime 0§r§f: §r§b0/5", " Bat 5§r§f: §r§b§lMAX", " Zombie 3§r§f: §r§b1.2k§r§3/§r§b2.5k", "Ends In: 2h"),
				name -> name.equals("Bat") ? 250L : null));
		assertEquals(250, c.get("bat"));
		assertEquals(1150, c.get("Zombie"));
		assertEquals(0, c.get("Slime"));
	}

	@Test
	void readsFamilyKillsFromTheMenuAndNeverGoesBack() {
		BestiaryCounts c = new BestiaryCounts();
		List<MenuSlot> slots = List.of(
				new MenuSlot(10, "player_head", "§aZombie IV", List.of("§7Kills: §a1,516", "§7Deaths: §a3")),
				new MenuSlot(4, "writable_book", "§3Bestiary", List.of("§7Families Found: §r§e37.3%")));
		assertTrue(c.read(slots));
		assertEquals(1516, c.get("Zombie"));
		assertFalse(c.merge(HUB, Map.of("zombie_1", 1_000L)));
		assertTrue(c.merge(HUB, Map.of("zombie_1", 1_500L, "zombie_villager_1", 100L)));
		assertEquals(1600, c.get("zombie"));
	}

	@Test
	void findsFamiliesAndTheirTiers() {
		assertSame(ZOMBIE, BestiaryCounts.family(HUB, "zombie"));
		assertSame(ZOMBIE, BestiaryCounts.family(HUB, "Zombies"));
		assertNull(BestiaryCounts.family(HUB, "Zealot"));
		assertArrayEquals(new long[] {10, 100, 1_000, 2_500}, BestiaryCounts.tiers(ZOMBIE));
	}
}
