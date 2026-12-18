package br.com.crowrvo.loki.travel.domain;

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

class FastTravelTest {
	private static final FastTravel MENU = FastTravel.read(recorded());

	static List<MenuSlot> recorded() {
		var in = FastTravelTest.class.getResourceAsStream("/travel/fast_travel.json");
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return slots;
	}

	private static FastTravel.Island island(String name) {
		return MENU.islands().stream().filter(i -> i.name().equals(name)).findFirst().orElseThrow();
	}

	@Test
	void readsEveryIslandAndTheControls() {
		assertEquals(19, MENU.islands().size());
		assertEquals(45, MENU.browser());
		assertEquals(50, MENU.advanced());
		assertTrue(MENU.advancedOn());
		assertEquals(48, MENU.back());
		assertEquals(49, MENU.close());
	}

	@Test
	void readsWhatEachIslandSays() {
		var home = island("Private Island");
		assertTrue(home.here());
		assertEquals("/warp home", home.warp());
		var mines = island("Dwarven Mines");
		assertEquals("Spawn", mines.spot());
		assertEquals("Mining", mines.skill());
		assertEquals("3", mines.tier());
		assertTrue(mines.spots());
		assertFalse(mines.locked());
		var den = island("Spider's Den");
		assertTrue(den.locked());
		assertEquals("Collection: Gravel 8", den.requirement());
		var rift = island("The Rift");
		assertTrue(rift.locked());
		assertTrue(rift.requirement().startsWith("Scroll bought from NPC!"));
		assertTrue(island("Jerry's Workshop").limited());
	}
}
