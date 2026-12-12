package br.com.crowrvo.loki;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LokiConfigTest {
	@Test
	void resetRestoresOptionsButKeepsState() throws Exception {
		LokiConfig cfg = new LokiConfig();
		cfg.hud.enabled = false;
		cfg.hud.layoutVersion = 99;
		cfg.inventory.codexFavorites.add("DIAMOND");
		cfg.reset(LokiConfig.class.getField("hud"));
		assertTrue(cfg.hud.enabled);
		assertEquals(99, cfg.hud.layoutVersion);
		assertEquals(1, cfg.inventory.codexFavorites.size());
	}

	@Test
	void exportRoundTripsAndJunkIsRejected() {
		LokiConfig a = new LokiConfig();
		a.hud.enabled = false;
		a.prices.tooltip = false;
		LokiConfig b = new LokiConfig();
		assertTrue(b.importFrom(a.export()));
		assertFalse(b.hud.enabled);
		assertFalse(b.prices.tooltip);
		assertFalse(b.importFrom("hello"));
		assertFalse(b.importFrom("{\"x\":1}"));
		assertTrue(b.importFrom("{\"prices\":{\"tooltip\":true}}"));
		assertTrue(b.prices.tooltip);
		assertFalse(b.hud.enabled);
		b.chat.timestamps = false;
		assertTrue(b.importFrom("{\"hud\":{\"enabled\":true}}"));
		assertFalse(b.chat.timestamps);
	}
}
