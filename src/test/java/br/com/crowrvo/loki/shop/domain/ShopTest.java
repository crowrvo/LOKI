package br.com.crowrvo.loki.shop.domain;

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

import static org.junit.jupiter.api.Assertions.*;

class ShopTest {
	private static Shop recorded(String path) {
		var in = ShopTest.class.getResourceAsStream(path);
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return Shop.read(TabWidgets.strip(menu.get("title").getAsString()), slots);
	}

	@Test
	void readsCoinOffersWithStock() {
		Shop shop = recorded("/shop/pickaxes_n_more.json");
		assertEquals("Pickaxes 'N More", shop.title());
		assertEquals(49, shop.sell());
		assertEquals(12, shop.offers().size());
		Shop.Offer wooden = shop.offers().getFirst();
		assertEquals(10, wooden.slot());
		assertEquals(List.of(new Shop.Price("§60 Coins", "Coins", 0, true)), wooden.cost());
		assertNull(wooden.stock());
		assertFalse(wooden.options());
		assertTrue(TabWidgets.strip(wooden.about().getLast()).contains("COMMON PICKAXE"));
		Shop.Offer copper = shop.offers().stream().filter(o -> o.slot() == 19).findFirst().orElseThrow();
		assertEquals(640L, copper.stock());
		assertTrue(copper.options());
		assertEquals(1, copper.cost().getFirst().amount());
	}

	@Test
	void readsItemCostsWithAmounts() {
		Shop shop = recorded("/shop/junker_joel.json");
		Shop.Offer hook = shop.offers().stream().filter(o -> o.slot() == 34).findFirst().orElseThrow();
		assertEquals(List.of("Bayou Water Orb", "Old Leather Boot", "Busted Belt Buckle", "Rusty Coin"),
				hook.cost().stream().map(Shop.Price::name).toList());
		assertEquals(List.of(1L, 4L, 32L, 256L), hook.cost().stream().map(Shop.Price::amount).toList());
		assertEquals("§6Bayou Water Orb", hook.cost().getFirst().label());
		assertEquals(new Shop.Nav(null, null, null, null), shop.nav());
	}

	@Test
	void ignoresMenusThatAreNotShops() {
		assertNull(Shop.read("Golemforge", List.of(new MenuSlot(49, "barrier", "§cClose", List.of()))));
	}
}
