package br.com.crowrvo.loki.storage.domain;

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

class StorageTest {
	private record Menu(String title, List<MenuSlot> slots) {}

	private static Menu recorded(String path) {
		var in = StorageTest.class.getResourceAsStream(path);
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return new Menu(menu.get("title").getAsString(), slots);
	}

	@Test
	void readsTheOverview() {
		Menu m = recorded("/storage/storage.json");
		assertTrue(Storage.overview(m.title()));
		List<Storage.Entry> entries = Storage.entries(m.slots());
		assertEquals(8 + 18, entries.size());
		Storage.Entry ec = entries.getFirst();
		assertEquals(new Storage.Page(Storage.Kind.ENDER_CHEST, 1), ec.page());
		assertEquals(9, ec.slot());
		assertEquals(5, ec.rows());
		assertTrue(ec.usable());
		Storage.Entry bp = entries.stream().filter(e -> e.page().kind() == Storage.Kind.BACKPACK).findFirst().orElseThrow();
		assertEquals(1, bp.page().number());
		assertEquals(27, bp.slot());
		assertEquals("§5Greater Backpack", bp.name());
		assertEquals(4, bp.rows());
		Storage.Nav nav = Storage.nav(m.slots());
		assertEquals(48, nav.back());
		assertEquals(49, nav.close());
		assertEquals(50, nav.toolkits());
	}

	@Test
	void readsOpenedPages() {
		Menu ec = recorded("/storage/ender_chest_1.json");
		assertEquals(new Storage.Opened(new Storage.Page(Storage.Kind.ENDER_CHEST, 1), 9), Storage.opened(ec.title()));
		assertEquals(0, Storage.nav(ec.slots()).close());
		Menu bp = recorded("/storage/backpack_18.json");
		assertEquals(new Storage.Page(Storage.Kind.BACKPACK, 18), Storage.opened(bp.title()).page());
		assertEquals(1, Storage.nav(bp.slots()).back());
		assertNull(Storage.opened("Storage"));
		assertNull(Storage.opened("Rift Storage (1/2)"));
	}

	@Test
	void pageKeysAndCommands() {
		Storage.Page p = new Storage.Page(Storage.Kind.BACKPACK, 12);
		assertEquals("bp12", p.key());
		assertEquals("backpack 12", p.command());
		assertEquals(p, Storage.Page.parse("bp12"));
		assertEquals("ec 3", Storage.Page.parse("ec3").command());
		assertNull(Storage.Page.parse("xx1"));
		assertEquals(4, Storage.rows(45));
		assertEquals(5, Storage.rows(54));
		assertTrue(Storage.content(9, 45));
		assertFalse(Storage.content(45, 45));
	}

	@Test
	void masonryFillsTheShortestColumn() {
		int[][] at = Storage.masonry(new int[] {100, 80, 50, 30}, 2, 4);
		assertArrayEquals(new int[] {0, 0}, at[0]);
		assertArrayEquals(new int[] {1, 0}, at[1]);
		assertArrayEquals(new int[] {1, 84}, at[2]);
		assertArrayEquals(new int[] {0, 104}, at[3]);
	}
}
