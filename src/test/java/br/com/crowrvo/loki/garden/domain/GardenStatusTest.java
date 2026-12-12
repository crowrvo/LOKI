package br.com.crowrvo.loki.garden.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GardenStatusTest {
	private static final List<String> TAB = List.of(
			"§4§lPests:",
			"Alive: §r§48",
			"Plots: §r§b1§r§f, §r§b2§r§f, §r§b8§r§f, §r§b14§r§f, §r§b16§r§f, §r§b17",
			"Spray: §r§7None",
			"Repellent: §r§7None",
			"Bonus: §r§c§lINACTIVE ",
			"Cooldown: §r§c§lMAX PESTS",
			"§b§lVisitors: §r§f(5)",
			"§r§9Lumina",
			"§r§9Cold Enjoyer",
			"§r§aVex",
			"§r§aJacob",
			"§r§aTrevor",
			"Next Visitor: §r§c§lQueue Full!",
			"§e§lJacob's Contest:",
			"Starts In: §r§e9m");

	@Test
	void readsTheLoggedGardenWidgets() {
		GardenStatus g = GardenStatus.read(TabWidgets.parse(TAB), List.of());
		assertEquals(8, g.pests());
		assertEquals(List.of("1", "2", "8", "14", "16", "17"), g.pestPlots());
		assertEquals("MAX PESTS", g.cooldown());
		assertEquals("None", g.spray());
		assertEquals(5, g.visitors().size());
		assertEquals(new GardenStatus.Visitor("Lumina", '9'), g.visitors().getFirst());
		assertEquals('a', g.visitors().get(2).color());
		assertTrue(g.queueFull());
		assertEquals("Starts In: 9m", g.contest());
	}

	@Test
	void readsAVisitorOffer() {
		GardenStatus.Offer o = GardenStatus.offer(List.of("§7Items Required:", " §aEnchanted Hay Bale §8x12", " §fWheat §8x64", "",
				"§7Rewards:", " §8+§c20 Copper", " §8+§21.6k §7Farming XP", " §8+§24 §7Garden Experience", " §9Fruit Bowl", "", "§eClick to give!"));
		assertEquals(List.of(new GardenStatus.Stack("Enchanted Hay Bale", 12), new GardenStatus.Stack("Wheat", 64)), o.required());
		assertEquals(20, o.copper());
		assertEquals(1600, o.farmingXp());
		assertEquals(4, o.gardenXp());
		assertEquals(List.of(new GardenStatus.Stack("Fruit Bowl", 1)), o.items());
	}
}
