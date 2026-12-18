package br.com.crowrvo.loki.pets.domain;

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

class PetMenuTest {
	static PetMenu menu(String file) {
		var in = PetMenuTest.class.getResourceAsStream("/pets/" + file);
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return PetMenu.read(menu.get("title").getAsString(), slots);
	}

	@Test
	void readsTheSinglePage() {
		PetMenu m = menu("pets.json");
		assertEquals(1, m.pages());
		assertEquals(2, m.pets().size());
		var golem = m.pets().get(0);
		assertEquals("Copper Golem", golem.name());
		assertEquals(26, golem.level());
		assertEquals("Mining", golem.type());
		assertEquals(0.609, golem.progress(), 1e-9);
		assertTrue(golem.active());
		assertEquals("Metallic Affinity", golem.perk());
		assertFalse(m.pets().get(1).active());
		assertEquals(3, m.score());
		assertEquals("Rarity", m.sort());
		assertEquals(48, m.controls().back());
		assertEquals(8, m.controls().slots());
	}

	@Test
	void readsAPageWithRaritiesAndSkins() {
		PetMenu m = menu("pets_page.json");
		assertEquals(2, m.page());
		assertEquals(3, m.pages());
		assertEquals(28, m.pets().size());
		assertEquals(45, m.controls().previous());
		assertEquals(53, m.controls().next());
		var squid = m.pets().get(0);
		assertEquals('6', squid.color());
		assertEquals(74, squid.level());
		var chicken = m.pets().stream().filter(p -> p.name().equals("Chicken")).findFirst().orElseThrow();
		assertTrue(chicken.skinned());
		assertEquals('5', m.pets().stream().filter(p -> p.name().equals("Snail")).findFirst().orElseThrow().color());
	}
}
