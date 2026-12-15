package br.com.crowrvo.loki.sacks.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class SacksTest {
	private record Menu(String title, List<MenuSlot> slots) {}

	private static Menu recorded(String path) {
		var in = SacksTest.class.getResourceAsStream(path);
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return new Menu(TabWidgets.strip(menu.get("title").getAsString()), slots);
	}

	@Test
	void readsAnItemSack() {
		Menu m = recorded("/sacks/mining.json");
		Sacks.Sack sack = Sacks.sack(m.title(), m.slots());
		assertNotNull(sack);
		assertEquals(14, sack.entries().size());
		Sacks.Entry coal = sack.entries().getFirst();
		assertEquals(10, coal.slot());
		assertEquals(25, coal.stored());
		assertEquals(640, coal.capacity());
		assertEquals(847, sack.total());
		assertEquals(5, sack.filled());
		assertEquals(32, sack.nav().pickupAll());
		assertEquals(31, sack.nav().close());
		assertNull(sack.nav().back());
		assertNull(Sacks.rack(m.title(), m.slots()));
	}

	@Test
	void readsAbbreviatedCapacity() {
		Menu m = recorded("/sacks/enchanted_mining.json");
		Sacks.Sack sack = Sacks.sack(m.title(), m.slots());
		assertEquals(40, sack.entries().size());
		assertEquals(20_200, sack.entries().getFirst().capacity());
		assertEquals(41_140, sack.total());
		assertEquals(15_472, sack.entries().get(16).stored());
	}

	@Test
	void readsTheSackOfSacks() {
		Menu m = recorded("/sacks/sack_of_sacks.json");
		assertNull(Sacks.sack(m.title(), m.slots()));
		Sacks.Rack rack = Sacks.rack(m.title(), m.slots());
		assertNotNull(rack);
		Sacks.Owned slayer = rack.sacks().stream().filter(s -> s.name().contains("Slayer")).findFirst().orElseThrow();
		assertEquals(List.of(3, 4), slayer.slots());
		assertEquals(40_320, slayer.capacity());
		assertEquals(Sacks.Group.COMBAT, slayer.group());
		Map<Sacks.Group, List<Sacks.Owned>> groups = rack.groups();
		assertEquals(Sacks.Group.COMBAT, groups.keySet().iterator().next());
		assertTrue(groups.get(Sacks.Group.MINING).stream().anyMatch(s -> s.name().contains("Gemstone")));
		assertEquals(50, rack.nav().insert());
		assertEquals(48, rack.nav().back());
	}

	@Test
	void matchesSackNamesAcrossMenus() {
		assertEquals(Sacks.key("§aSmall Dragon Sack"), Sacks.key("Dragons Sack"));
		assertEquals(Sacks.key("§5Large Combat Sack"), Sacks.key("Combat Sack"));
		assertEquals(Sacks.key("§5Witch's Sack"), Sacks.key("Witch Sack"));
		assertNotEquals(Sacks.key("Combat Sack"), Sacks.key("Enchanted Combat Sack"));
	}

	@Test
	void readsGemstoneTiers() {
		Sacks.Entry ruby = Sacks.entry(new MenuSlot(10, "player_head", "§cRuby Gemstones",
				List.of("§8Gemstone Sack", "", "§7Rough: §e1,200", "§aFlawed: §e30", "§9Fine: §e2")));
		assertEquals(1_232, ruby.stored());
		assertEquals(3, ruby.tiers().size());
		assertEquals(0, ruby.capacity());
	}

	@Test
	void readsTheGemstoneSackAndItsFilter() {
		Menu m = recorded("/sacks/gemstones.json");
		Sacks.Sack sack = Sacks.sack(m.title(), m.slots());
		assertNotNull(sack);
		Sacks.Entry jade = sack.entries().getFirst();
		assertEquals(List.of(new Sacks.Tier("Rough", 3979), new Sacks.Tier("Flawed", 155), new Sacks.Tier("Fine", 9)), jade.tiers());
		assertEquals(73_979, jade.stored());
		Sacks.Filter f = sack.filter();
		assertNotNull(f);
		assertEquals(41, f.slot());
		assertEquals(List.of("None", "Rough", "Flawed", "Fine"), f.options());
		assertEquals(0, f.current());
		assertEquals(1, f.step(1));
		assertEquals(1, f.step(2));
		assertEquals(-1, f.step(3));
		assertEquals(0, f.step(0));
		assertEquals("§9", Sacks.tierColor("Fine"));
		assertNull(Sacks.sack(recorded("/sacks/mining.json").title(), recorded("/sacks/mining.json").slots()).filter());
	}
}
