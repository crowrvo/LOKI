package br.com.crowrvo.loki.wardrobe.domain;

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

class OutfitsTest {
	private record Menu(String title, List<MenuSlot> slots) {}

	private static Menu recorded(String path) {
		var in = OutfitsTest.class.getResourceAsStream(path);
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return new Menu(Outfits.strip(menu.get("title").getAsString()), slots);
	}

	@Test
	void wardrobe() {
		Menu m = recorded("/wardrobe/armor_sets.json");
		Outfits.Sets sets = Outfits.sets(m.title(), m.slots());
		assertEquals(Outfits.Kind.ARMOR, sets.kind());
		assertEquals(1, sets.page());
		assertEquals(3, sets.pages());
		assertEquals(9, sets.outfits().size());
		Outfits.Outfit third = sets.outfits().get(2);
		assertEquals(3, third.number());
		assertEquals(38, third.button());
		assertEquals(Outfits.State.EQUIPPED, third.state());
		assertEquals(Outfits.State.READY, sets.outfits().getFirst().state());
		assertTrue(sets.outfits().get(5).pieces().get(1).empty());
		assertFalse(sets.outfits().get(5).pieces().get(0).empty());
		assertEquals(53, sets.nav().next());
		assertEquals(49, sets.nav().close());
		assertNull(sets.nav().previous());
	}

	@Test
	void equipmentSets() {
		Menu m = recorded("/wardrobe/equipment_sets.json");
		Outfits.Sets sets = Outfits.sets(m.title(), m.slots());
		assertEquals(Outfits.Kind.EQUIPMENT, sets.kind());
		assertEquals(2, sets.pages());
		assertEquals(Outfits.State.EQUIPPED, sets.outfits().get(7).state());
		assertTrue(sets.outfits().get(2).pieces().getFirst().empty());
	}

	@Test
	void loadouts() {
		Menu m = recorded("/wardrobe/loadouts.json");
		Outfits.Loadouts l = Outfits.loadouts(m.title(), m.slots());
		assertEquals(3, l.pages());
		assertEquals(12, l.loadouts().size());
		Outfits.Loadout first = l.loadouts().stream().filter(x -> x.slot() == 14).findFirst().orElseThrow();
		assertEquals("Main Combat", first.name());
		assertEquals("Ancient Warden Helmet", first.field("Helmet"));
		assertFalse(first.empty());
		assertTrue(l.loadouts().stream().filter(x -> x.slot() == 41).findFirst().orElseThrow().empty());
		assertEquals(4, l.extras().size());
		assertEquals("Heart of the Forest 1", l.extras().getFirst().detail());
		assertEquals(9, l.worn().size());
		assertEquals(44, l.nav().next());
		assertNull(Outfits.sets(m.title(), m.slots()));
	}
}
