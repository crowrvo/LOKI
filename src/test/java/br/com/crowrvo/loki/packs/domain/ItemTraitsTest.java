package br.com.crowrvo.loki.packs.domain;

import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ItemTraitsTest {
	@Test
	void readsDrillFuel() {
		assertEquals(2_500L, ItemTraits.fuel(List.of("Breaking Power 10", "Fuel: 2,500/3k")));
		assertEquals(0L, ItemTraits.fuel(List.of("Fuel: 0/20k")));
		assertEquals(1_500_000L, ItemTraits.number("1.5m"));
		assertNull(ItemTraits.fuel(List.of("Damage: +100")));
	}

	@Test
	void readsPersonalAccessoryToggleAboveTheHint() {
		assertTrue(ItemTraits.accessoryActive(List.of("Enabled: On", "Right-click to toggle!")));
		assertFalse(ItemTraits.accessoryActive(List.of("Enabled: Off", "", "x", "Enabled: Off", "Right-click to toggle!")));
		assertNull(ItemTraits.accessoryActive(List.of("Enabled: On")));
	}

	@Test
	void skinAndDyeFallbacksAlsoLookAtTheNameMarks() {
		assertTrue(ItemTraits.skinFallback("Wither Goggles ✦", false));
		assertTrue(ItemTraits.skinFallback("Wither Goggles", true));
		assertFalse(ItemTraits.skinFallback("Wither Goggles", false));
		assertTrue(ItemTraits.dyeFallback("✿ Necron's Chestplate", false));
		assertFalse(ItemTraits.dyeFallback("Necron's Chestplate", false));
	}

	@Test
	void readsGemsOfTypedAndGenericSlots() {
		Map<String, String> tag = new LinkedHashMap<>();
		tag.put("unlocked_slots", "");
		tag.put("AMBER_0", "FINE");
		tag.put("COMBAT_0", "PERFECT");
		tag.put("COMBAT_0_gem", "RUBY");
		tag.put("JADE_1", "FLAWLESS");
		var gems = ItemTraits.gems(tag);
		assertEquals(List.of(new ItemTraits.Gem("AMBER", "FINE"), new ItemTraits.Gem("RUBY", "PERFECT"), new ItemTraits.Gem("JADE", "FLAWLESS")), gems);
		assertTrue(ItemTraits.hasGems(gems, 1, "AMBER", null));
		assertFalse(ItemTraits.hasGems(gems, 1, "SAPPHIRE", null));
		assertTrue(ItemTraits.hasGems(gems, 1, "COMBAT", "PERFECT"));
		assertTrue(ItemTraits.hasGems(gems, 2, "MINING", null));
		assertFalse(ItemTraits.hasGems(gems, 4, null, null));
	}
}
