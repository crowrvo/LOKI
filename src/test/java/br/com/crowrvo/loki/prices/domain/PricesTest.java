package br.com.crowrvo.loki.prices.domain;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PricesTest {
	private static final String BAZAAR = """
			{"success":true,"lastUpdated":1,"products":{
			 "ENCHANTED_DIAMOND":{"product_id":"ENCHANTED_DIAMOND","quick_status":{"buyPrice":1305.4,"sellPrice":1250.1}},
			 "DEAD":{"product_id":"DEAD","quick_status":{"buyPrice":0,"sellPrice":0}},
			 "ENCHANTMENT_SHARPNESS_5":{"quick_status":{"buyPrice":9000,"sellPrice":7000}}}}""";

	@Test
	void readsBazaarQuickStatus() {
		var map = Prices.parseBazaar(BAZAAR);
		assertEquals(2, map.size());
		assertEquals(new Prices.Bazaar(1305.4, 1250.1), map.get("ENCHANTED_DIAMOND"));
		assertThrows(IllegalArgumentException.class, () -> Prices.parseBazaar("{\"success\":false}"));
	}

	@Test
	void bazaarWinsOverAuctionAndValueIsInstantSell() {
		Prices p = Prices.EMPTY.withBazaar(Prices.parseBazaar(BAZAAR), 1)
				.withLowestBin(Prices.parseLowestBin("{\"ENCHANTED_DIAMOND\":5,\"HYPERION\":1.2E9,\"BAD\":0}"), 2);
		assertEquals(Prices.Source.BAZAAR, p.quote("ENCHANTED_DIAMOND").source());
		assertEquals(1250.1, p.value("ENCHANTED_DIAMOND"));
		assertEquals(1305.4, p.cost("ENCHANTED_DIAMOND"));
		assertEquals(1.2e9, p.value("HYPERION"));
		assertEquals(1.2e9, p.cost("HYPERION"));
		assertNull(p.quote("BAD"));
		assertEquals(0, p.value("NOPE"));
	}

	@Test
	void keysFollowNeuNaming() {
		assertEquals(List.of("HYPERION"), Prices.keys("HYPERION", null, null, null));
		assertEquals(List.of("TIGER;4"), Prices.keys("PET", "{\"type\":\"TIGER\",\"tier\":\"LEGENDARY\",\"exp\":1}", null, null));
		assertEquals(List.of(), Prices.keys("PET", "{\"type\":\"TIGER\",\"tier\":\"WEIRD\"}", null, null));
		assertEquals(List.of("ENCHANTMENT_ULTIMATE_WISE_5", "ULTIMATE_WISE;5"), Prices.keys("ENCHANTED_BOOK", null, Map.of("ultimate_wise", 5), null));
		assertEquals(List.of("ENCHANTED_BOOK"), Prices.keys("ENCHANTED_BOOK", null, Map.of("a", 1, "b", 2), null));
		assertEquals(List.of("RUNE_MUSIC_3", "MUSIC_RUNE;3", "MUSIC_RUNE_3"), Prices.keys("RUNE", null, null, Map.of("MUSIC", 3)));
		Prices p = Prices.EMPTY.withLowestBin(Map.of("ULTIMATE_WISE;5", 3e6), 1);
		assertEquals(3e6, p.quote(Prices.keys("ENCHANTED_BOOK", null, Map.of("ultimate_wise", 5), null)).buy());
	}
}
