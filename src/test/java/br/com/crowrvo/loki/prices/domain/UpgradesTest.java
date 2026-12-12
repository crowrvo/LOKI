package br.com.crowrvo.loki.prices.domain;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class UpgradesTest {
	private static final Upgrades UPGRADES = Upgrades.parse(
			"{\"DRAGON_CLAW\":{\"reforgeName\":\"Fabled\"}}",
			"{\"HYPERION\":{\"type\":\"Wither\",\"1\":50,\"2\":100,\"3\":200,\"4\":300,\"5\":500,\"items\":{\"4\":[\"SKYBLOCK_COIN:10000\"]}},"
					+ "\"CRIMSON_CHESTPLATE\":{\"type\":\"Crimson\",\"1\":30,\"6\":100,\"items\":{\"6\":[\"HEAVY_PEARL:3\"]}}}");

	@Test
	void essenceCoinsAndMasterStars() {
		Map<String, Integer> items = UPGRADES.starItems("HYPERION", 7);
		assertEquals(1150, items.get("ESSENCE_WITHER"));
		assertEquals(10000, items.get("SKYBLOCK_COIN"));
		assertEquals(1, items.get("FIRST_MASTER_STAR"));
		assertEquals(1, items.get("SECOND_MASTER_STAR"));
		assertNull(items.get("THIRD_MASTER_STAR"));
	}

	@Test
	void itemsWithTenStarsUseTheirOwnCosts() {
		Map<String, Integer> items = UPGRADES.starItems("CRIMSON_CHESTPLATE", 6);
		assertEquals(130, items.get("ESSENCE_CRIMSON"));
		assertEquals(3, items.get("HEAVY_PEARL"));
		assertNull(items.get("FIRST_MASTER_STAR"));
	}

	@Test
	void networthAddsStoneAndStars() {
		Prices prices = Prices.EMPTY.withBazaar(Map.of("DRAGON_CLAW", new Prices.Bazaar(0, 1_000_000),
				"ESSENCE_WITHER", new Prices.Bazaar(0, 1_000), "FIRST_MASTER_STAR", new Prices.Bazaar(0, 5_000_000)), 1);
		Networth.Piece p = new Networth.Piece("HYPERION", 1, null, Map.of(), Map.of(), 0, 0, 0, Map.of(), "fabled", 6);
		Networth.Valued v = Networth.value(prices, p, UPGRADES);
		assertEquals(1_000_000.0, v.parts().get("Reforge"));
		assertEquals(1150 * 1_000 * 0.75 + 10_000 + 5_000_000, v.parts().get("Stars"), 1e-6);
		assertEquals("DRAGON_CLAW", UPGRADES.stone("Fabled"));
	}
}
