package br.com.crowrvo.loki.viewer.domain;

import br.com.crowrvo.loki.viewer.domain.Collections.Category;
import br.com.crowrvo.loki.viewer.domain.Collections.Minion;
import br.com.crowrvo.loki.viewer.domain.Collections.Row;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CollectionsTest {
	private static List<Category> categories() throws IOException {
		try (var in = new InputStreamReader(CollectionsTest.class.getResourceAsStream("/viewer/collections.json"), StandardCharsets.UTF_8)) {
			return Collections.parse(JsonParser.parseReader(in).getAsJsonObject());
		}
	}

	@Test
	void readsTheHypixelResource() throws IOException {
		List<Category> c = categories();
		assertEquals(List.of("Farming", "Mining"), c.stream().map(Category::name).toList());
		Collections.Item cocoa = c.getFirst().items().getFirst();
		assertEquals("Cocoa Beans", cocoa.name());
		assertEquals(3, cocoa.maxTier());
		assertEquals("INK_SACK-3", cocoa.icon());
	}

	@Test
	void ranksEachCollection() throws IOException {
		Map<String, Integer> unlocked = Collections.unlocked(List.of("INK_SACK:3_1", "INK_SACK:3_2", "WHEAT_1"));
		assertEquals(2, unlocked.get("INK_SACK:3"));
		List<Row> rows = Collections.rows(categories().getFirst(), Map.of("INK_SACK:3", 350L, "WHEAT", 120L), unlocked);
		Row cocoa = rows.get(0), wheat = rows.get(1);
		assertEquals(2, cocoa.tier());
		assertEquals(500, cocoa.next());
		assertEquals(0.5, cocoa.progress(), 1e-9);
		assertTrue(wheat.maxed());
	}

	@Test
	void listsMinionTiers() {
		List<Minion> m = Collections.minions(List.of("GRAVEL_1", "GRAVEL_2", "GRAVEL_2", "ICE_11"),
				List.of("GRAVEL_GENERATOR_1", "GRAVEL_GENERATOR_11", "ICE_GENERATOR_1", "ICE_GENERATOR_11", "WHEAT_GENERATOR_12", "ENCHANTED_GRAVEL"));
		assertEquals(List.of("GRAVEL", "ICE", "WHEAT"), m.stream().map(Minion::type).toList());
		assertEquals(11, m.getFirst().max());
		assertEquals(2, m.getFirst().count());
		assertEquals("GRAVEL_GENERATOR_2", m.getFirst().icon());
		assertEquals(0, m.get(2).count());
		assertEquals(3, Collections.uniqueCrafts(List.of("GRAVEL_1", "GRAVEL_2", "GRAVEL_2", "ICE_11")));
	}
}
