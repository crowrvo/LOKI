package br.com.crowrvo.loki.viewer.domain;

import br.com.crowrvo.loki.viewer.domain.Bestiary.Island;
import br.com.crowrvo.loki.viewer.domain.Bestiary.Row;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class BestiaryTest {
	private static List<Island> islands() throws IOException {
		try (var in = new InputStreamReader(BestiaryTest.class.getResourceAsStream("/viewer/bestiary.json"), StandardCharsets.UTF_8)) {
			return Bestiary.parse(JsonParser.parseReader(in).getAsJsonObject());
		}
	}

	@Test
	void readsTheNeuBestiary() throws IOException {
		List<Island> i = islands();
		assertEquals(List.of("Hub", "Private Island"), i.stream().map(Island::name).toList());
		assertEquals("Crypt Ghoul", i.getFirst().families().getFirst().name());
		assertEquals(3, i.getFirst().families().getFirst().maxTier());
		assertEquals(1, i.get(1).families().size());
	}

	@Test
	void ranksEachFamily() throws IOException {
		List<Island> i = islands();
		Map<String, Long> kills = Map.of("unburried_zombie_30", 40L, "zombie_1", 30L, "zombie_2", 20L);
		List<Row> hub = Bestiary.rows(i.getFirst(), kills);
		assertTrue(hub.getFirst().maxed());
		assertEquals(50, hub.get(1).kills());
		assertEquals(2, hub.get(1).tier());
		assertEquals(60, hub.get(1).next());
		assertEquals(0.5, hub.get(1).progress(), 1e-9);
		assertEquals(5, Bestiary.tiers(i, kills));
	}
}
