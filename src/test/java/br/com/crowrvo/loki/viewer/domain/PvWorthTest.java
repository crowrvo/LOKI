package br.com.crowrvo.loki.viewer.domain;

import br.com.crowrvo.loki.prices.domain.Networth;
import br.com.crowrvo.loki.prices.domain.Prices;
import br.com.crowrvo.loki.prices.domain.Upgrades;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PvWorthTest {
	private static SkyPlayer.Profile peach() {
		var in = PvWorthTest.class.getResourceAsStream("/viewer/active.json");
		return SkyPlayer.parse(JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject()).profiles().getFirst();
	}

	@Test
	void sumsCoinsBagsSacksPetsAndEssence() {
		SkyPlayer.Profile p = peach();
		String sack = p.sacks().keySet().iterator().next();
		Prices prices = Prices.EMPTY
				.withBazaar(Map.of("HYPE_PART", new Prices.Bazaar(0, 1000), sack, new Prices.Bazaar(0, 2), "ESSENCE_UNDEAD", new Prices.Bazaar(0, 10)), 1)
				.withLowestBin(Map.of("CHICKEN;4", 5000.0), 1);
		PvWorth w = PvWorth.of(p, prices, Upgrades.NONE, data -> data == null ? List.of() : List.of(new PvWorth.Named("Part", Networth.Piece.of("HYPE_PART", 1))), 5);
		assertEquals(p.purse(), w.categories().get("Purse"), 1e-6);
		assertEquals(p.bank(), w.categories().get("Bank"), 1e-6);
		assertEquals(1000.0, w.categories().get("Armor"));
		assertEquals(1000.0, w.categories().get("Backpacks"));
		assertEquals(1000.0, w.categories().get("Accessories"));
		assertEquals(2.0 * p.sacks().get(sack), w.categories().get("Sacks"), 1e-6);
		assertEquals(5000.0, w.categories().get("Pets"));
		assertEquals(24_400.0, w.categories().get("Essence"));
		assertEquals(w.categories().values().stream().mapToDouble(Double::doubleValue).sum(), w.total(), 1e-6);
		assertEquals(5, w.top().size());
		assertEquals("Pets", w.top().getFirst().category());
		assertFalse(w.partial());
	}

	@Test
	void profilesWithoutApisArePartial() {
		SkyPlayer.Profile fresh = SkyPlayer.parse(JsonParser.parseReader(new InputStreamReader(
				PvWorthTest.class.getResourceAsStream("/viewer/active.json"), StandardCharsets.UTF_8)).getAsJsonObject()).profiles().getLast();
		assertTrue(PvWorth.of(fresh, Prices.EMPTY, Upgrades.NONE, d -> List.of(), 5).partial());
	}
}
