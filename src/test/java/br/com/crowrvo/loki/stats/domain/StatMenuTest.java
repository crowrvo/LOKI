package br.com.crowrvo.loki.stats.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class StatMenuTest {
	static StatMenu menu(String file) {
		var in = StatMenuTest.class.getResourceAsStream("/stats/" + file);
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return StatMenu.read(menu.get("title").getAsString(), slots);
	}

	@Test
	void readsTheCharacterSheet() {
		StatMenu m = menu("sheet.json");
		assertEquals(List.of(10, 11, 19, 20, 28, 29, 38, 47), m.gear());
		assertEquals(8, m.categories().size());
		var combat = m.categories().get(0);
		assertEquals(14, combat.slot());
		assertEquals(14, combat.lines().size());
		assertTrue(combat.lines().get(0).contains("Health"));
		assertTrue(m.controls().stream().anyMatch(c -> c.name().equals("Active Effects")));
		assertTrue(m.controls().stream().anyMatch(c -> c.name().equals("Close")));
	}

	@Test
	void readsTheBreakdown() {
		StatMenu m = menu("breakdown.json");
		assertTrue(m.gear().isEmpty());
		assertEquals(10, m.stats().size());
		assertEquals(10, m.stats().get(0).slot());
		assertTrue(m.controls().stream().anyMatch(c -> c.name().equals("Toggle Show All Stats")));
	}
}
