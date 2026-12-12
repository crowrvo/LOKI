package br.com.crowrvo.loki.prices.domain;

import br.com.crowrvo.loki.prices.domain.Networth.Piece;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class NetworthTest {
	private static final Prices PRICES = Prices.EMPTY
			.withBazaar(Map.of("RECOMBOBULATOR_3000", new Prices.Bazaar(0, 10_000_000), "HOT_POTATO_BOOK", new Prices.Bazaar(0, 100_000),
					"FUMING_POTATO_BOOK", new Prices.Bazaar(0, 1_000_000), "ENCHANTMENT_SHARPNESS_6", new Prices.Bazaar(0, 2_000_000),
					"FINE_JADE_GEM", new Prices.Bazaar(0, 50_000), "PERFECT_SAPPHIRE_GEM", new Prices.Bazaar(0, 9_000_000),
					"ENCHANTED_DIAMOND", new Prices.Bazaar(0, 1_000)), 1)
			.withLowestBin(Map.of("HYPERION", 500_000_000.0, "TIGER;4", 20_000_000.0, "PET_ITEM_TIER_BOOST", 30_000_000.0), 1);

	@Test
	void addsModifiersOnTopOfTheBasePrice() {
		Piece hype = new Piece("HYPERION", 1, null, Map.of("sharpness", 6), Map.of(), 1, 15, 0,
				Map.of("COMBAT_0", "PERFECT", "COMBAT_0_gem", "SAPPHIRE", "JADE_0", "FINE", "unlocked_slots", "x"), null, 0);
		Networth.Valued v = Networth.value(PRICES, hype);
		assertEquals(500_000_000.0, v.parts().get("Base"));
		assertEquals(0.85 * 2_000_000, v.parts().get("Enchantments"), 1e-6);
		assertEquals(0.8 * 10_000_000, v.parts().get("Recombobulator"), 1e-6);
		assertEquals(10 * 100_000 + 5 * 0.6 * 1_000_000, v.parts().get("Potato books"), 1e-6);
		assertEquals(9_050_000.0, v.parts().get("Gemstones"));
		assertEquals(v.parts().values().stream().mapToDouble(Double::doubleValue).sum(), v.total(), 1e-6);
	}

	@Test
	void stacksMultiplyAndUnknownItemsAreWorthNothing() {
		assertEquals(64_000.0, Networth.value(PRICES, Piece.of("ENCHANTED_DIAMOND", 64)).total());
		assertEquals(0.0, Networth.value(PRICES, Piece.of("NOPE", 1)).total());
		assertEquals(0.0, Networth.value(PRICES, null).total());
	}

	@Test
	void petsCountTheirHeldItem() {
		assertEquals(50_000_000.0, Networth.pet(PRICES, "TIGER", "LEGENDARY", "PET_ITEM_TIER_BOOST"));
		assertEquals(20_000_000.0, Networth.pet(PRICES, "TIGER", "LEGENDARY", null));
	}

	@Test
	void gemSlotsNameTheGemstone() {
		assertEquals(List.of("FLAWLESS_RUBY_GEM"), Networth.gems(Map.of("UNIVERSAL_1", "FLAWLESS", "UNIVERSAL_1_gem", "RUBY")));
		assertEquals(List.of("ROUGH_AMBER_GEM"), Networth.gems(Map.of("AMBER_0", "ROUGH")));
	}
}
