package br.com.crowrvo.loki.quests.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CollectionCountsTest {
	@Test
	void readsTotalsFromCollectionMenus() {
		CollectionCounts c = new CollectionCounts();
		List<MenuSlot> slots = List.of(
				new MenuSlot(4, "paper", "§eCopper Ingot II", List.of("§7View all your §r§aCopper Ingot Collection", "", "§7Total Collected: §r§e1,151")),
				new MenuSlot(18, "lime_stained_glass_pane", "§aCopper Ingot I", List.of("§7Progress: §r§a100§r§a%")));
		assertTrue(c.read(slots, name -> name.equals("Copper Ingot") ? "COPPER_INGOT" : null));
		assertEquals(1151, c.get("COPPER_INGOT"));
		assertFalse(c.read(slots, name -> "COPPER_INGOT"));
	}

	@Test
	void neverGoesBackwards() {
		CollectionCounts c = new CollectionCounts();
		c.put("WHEAT", 500);
		assertTrue(c.merge(Map.of("WHEAT", 400L, "INK_SACK:3", 20L)));
		assertEquals(500, c.get("WHEAT"));
		assertEquals(20, c.get("INK_SACK-3"));
	}

	@Test
	void readsTheTabWidget() {
		CollectionCounts c = new CollectionCounts();
		Map<String, String> ids = Map.of("Copper Ingot", "COPPER_INGOT", "Sulphur", "SULPHUR_ORE", "Hemovibe", "HEMOVIBE");
		assertTrue(c.tab(List.of(" Copper Ingot IV: §r§e447§r§6/§r§e1k", " Sulphur IX: §r§c§lMAX", " Hemovibe IV: §r§e3.5k§r§6/§r§e5k", "Ends In: 2h"), ids::get, id -> 50_000L));
		assertEquals(447, c.get("COPPER_INGOT"));
		assertEquals(50_000, c.get("SULPHUR_ORE"));
		assertEquals(3450, c.get("HEMOVIBE"));
	}
}
