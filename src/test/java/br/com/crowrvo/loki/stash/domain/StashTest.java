package br.com.crowrvo.loki.stash.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StashTest {
	@Test
	void findsEveryPageHoldingAnItemWithACommandToOpenIt() {
		Stash s = new Stash();
		s.put(Stash.SACKS, "DIAMOND", 1000);
		s.put(Stash.STORAGE + "Ender Chest (3/9)", "DIAMOND", 200);
		s.put(Stash.STORAGE + "Jumbo Backpack (Slot #2)", "DIAMOND", 34);
		s.put(Stash.INVENTORY, "DIAMOND", 5);
		s.put(Stash.STORAGE + "Ender Chest (1/9)", "DIRT", 64);
		List<Stash.Spot> spots = s.spots("DIAMOND");
		assertEquals(List.of("Sacks", "Ender Chest 3", "Jumbo Backpack (Slot #2)", "Inventory"), spots.stream().map(Stash.Spot::label).toList());
		assertEquals("/ec 3", spots.get(1).command());
		assertEquals("/bp 2", spots.get(2).command());
		assertEquals(null, spots.get(3).command());
	}

	@Test
	void readsTheSacksMessageHover() {
		String hover = """
				Added items:
				  +1,234 Enchanted Diamond (Mining Sack, Enchanted Mining Sack)
				  +5 Mystery Item (Mining Sack)
				Removed items:
				  -64 Compost (Agronomy Sack)
				This message can be disabled in the settings.""";
		Map<String, String> ids = Map.of("Enchanted Diamond", "ENCHANTED_DIAMOND", "Compost", "COMPOST");
		assertEquals(Map.of("ENCHANTED_DIAMOND", 1234L, "COMPOST", -64L), Stash.sackChanges(hover, ids::get));
	}

	@Test
	void readsSackMenuItems() {
		assertEquals(Map.of("Mithril", 15392L), Stash.sackItem("Mithril", List.of("Stored: 15,392/2.2k", "", "Click to pickup!")));
		assertEquals(Map.of("Rough Ruby Gemstone", 120L, "Flawed Ruby Gemstone", 3L),
				Stash.sackItem("Ruby Gemstones", List.of(" Rough: 120", " Flawed: 3", "Stored: 123/1M")));
	}

	@Test
	void countsAcrossSources() {
		Stash s = new Stash();
		s.set(Stash.INVENTORY, Map.of("DIAMOND", 10L));
		s.put(Stash.SACKS, "DIAMOND", 100);
		s.set(Stash.STORAGE + "Ender Chest (1/9)", Map.of("DIAMOND", 5L));
		s.set(Stash.STORAGE + "Ender Chest (2/9)", Map.of("DIAMOND", 1L));
		s.add(Stash.SACKS, "DIAMOND", -200);
		assertEquals(16, s.count("DIAMOND"));
		assertEquals(Map.of("inventory", 10L, "storage", 6L), s.where("DIAMOND"));

		s.set(Stash.WARDROBE + "Wardrobe (1/2)", Map.of("NECRON_HELMET", 1L));
		s.set(Stash.WARDROBE + "Wardrobe (2/2)", Map.of("NECRON_HELMET", 1L));
		s.set(Stash.ARMOR, Map.of("NECRON_HELMET", 1L));
		s.set(Stash.EQUIPMENT, Map.of("NECRON_HELMET", 1L));
		assertEquals(Map.of("wardrobe", 2L, "armor", 1L, "equipment", 1L), s.where("NECRON_HELMET"));
	}
}
