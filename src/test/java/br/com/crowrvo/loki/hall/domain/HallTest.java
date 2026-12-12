package br.com.crowrvo.loki.hall.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class HallTest {
	static List<MenuSlot> recorded(String path) {
		var in = HallTest.class.getResourceAsStream(path);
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

	static Map<HallEntry, HallPreview> menu() {
		Map<HallEntry, HallPreview> out = new EnumMap<>(HallEntry.class);
		for (MenuSlot s : recorded("/hall/skyblock_menu.json")) {
			HallEntry e = HallEntry.of(TabWidgets.strip(s.name()).strip());
			if (e != null) out.put(e, HallPreview.of(e, s.lore()));
		}
		return out;
	}

	@Test
	void everyMenuButtonIsKnown() {
		List<String> unknown = new ArrayList<>();
		for (MenuSlot s : recorded("/hall/skyblock_menu.json")) {
			String name = TabWidgets.strip(s.name()).strip();
			if (!name.isEmpty() && HallEntry.of(name) == null) unknown.add(name);
		}
		assertEquals(List.of(), unknown);
		assertEquals(19, menu().size());
	}

	@Test
	void riftMenuMapsToTheHall() {
		List<String> unknown = new ArrayList<>();
		Map<HallEntry, String> rift = new EnumMap<>(HallEntry.class);
		for (MenuSlot s : recorded("/hall/skyblock_menu_rift.json")) {
			String name = TabWidgets.strip(s.name()).strip();
			if (name.isEmpty()) continue;
			HallEntry e = HallEntry.of(name);
			if (e == null) unknown.add(name);
			else rift.put(e, name);
		}
		assertEquals(List.of("[Lvl 100] Montezuma"), unknown);
		assertEquals("Rift Guide", rift.get(HallEntry.QUESTS));
		assertEquals("Rift Storage", rift.get(HallEntry.STORAGE));
		assertEquals("Back to Hub", rift.get(HallEntry.FAST_TRAVEL));
	}

	@Test
	void previews() {
		Map<HallEntry, HallPreview> p = menu();
		assertEquals("25 avg", TabWidgets.strip(p.get(HallEntry.SKILLS).value()));
		assertEquals(0.722, p.get(HallEntry.COLLECTIONS).progress(), 1e-9);
		assertEquals("72.2% 65/90", TabWidgets.strip(p.get(HallEntry.COLLECTIONS).value()));
		assertEquals("56.3% 577/1k", TabWidgets.strip(p.get(HallEntry.RECIPES).value()));
		assertEquals("106", p.get(HallEntry.LEVELING).subject());
		assertEquals(0.52, p.get(HallEntry.LEVELING).progress(), 1e-9);
		assertEquals("Lv72 27.4%", TabWidgets.strip(p.get(HallEntry.PETS).value()));
		assertEquals("Wolf", TabWidgets.strip(p.get(HallEntry.PETS).subject()));
		assertEquals("§6Wolf", p.get(HallEntry.PETS).subject());
		assertEquals("2/4", TabWidgets.strip(p.get(HallEntry.PROFILES).value()));
		assertEquals("Strawberry", TabWidgets.strip(p.get(HallEntry.PROFILES).subject()));
		assertFalse(p.get(HallEntry.COOKIE).cookieActive());
		assertEquals("4,769", TabWidgets.strip(p.get(HallEntry.COOKIE).subject()));
		assertEquals("Requires Emerald Collection VI", TabWidgets.strip(p.get(HallEntry.BANK).locked()));
		assertEquals("18 days", TabWidgets.strip(p.get(HallEntry.ADVENT).value()));
	}

	@Test
	void calendarTimersAndStats() {
		Map<HallEntry, HallPreview> p = menu();
		HallPreview calendar = p.get(HallEntry.CALENDAR);
		assertEquals("13th Late Summer 530", TabWidgets.strip(calendar.subject()));
		assertEquals(List.of(new HallPreview.Timer("§d5th Grand Feast", 4 * 86400 + 3600 + 35 * 60 + 58),
				new HallPreview.Timer("§b443rd Election Booth Opens", 4 * 3600 + 35 * 60 + 59)), calendar.timers());
		List<HallPreview.Stat> stats = p.get(HallEntry.STATS).stats();
		assertEquals(7, stats.size());
		assertEquals(new HallPreview.Stat("Health", "2,144", 'c'), stats.get(5));
		assertEquals(new HallPreview.Stat("Crit Damage", "469.77%", '9'), stats.get(3));
	}

	@Test
	void snapshotRoundTrip() {
		HallSnapshot s = new HallSnapshot();
		assertTrue(s.update(menu(), 123));
		HallSnapshot back = HallSnapshot.fromJson(s.toJson());
		assertEquals(s.previews, back.previews);
		assertEquals(123, back.seenAt);
		assertFalse(back.update(menu(), 456));
	}

	static HallScene scene() throws IOException {
		return scene("hall_bg");
	}

	static HallScene scene(String name) throws IOException {
		try (var in = HallTest.class.getResourceAsStream("/assets/loki/textures/gui/hall/" + name + ".json")) {
			return HallScene.parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
		}
	}

	static int[] pixels(HallScene scene) throws IOException {
		return pixels(scene, "hall_bg");
	}

	static int[] pixels(HallScene scene, String name) throws IOException {
		BufferedImage img = ImageIO.read(HallTest.class.getResourceAsStream("/assets/loki/textures/gui/hall/" + name + ".png"));
		assertEquals(scene.width(), img.getWidth());
		assertEquals(scene.height(), img.getHeight());
		return img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth());
	}

	@Test
	void sceneMapsEveryObjectInsideTheImage() throws IOException {
		HallScene scene = scene();
		for (var e : scene.spots().entrySet()) {
			HallScene.Rect r = e.getValue().rect();
			assertTrue(r.x() >= 0 && r.y() >= 0 && r.x() + r.w() <= scene.width() && r.y() + r.h() <= scene.height(), e.getKey().name());
		}
		assertEquals(HallEntry.STATS, scene.at(174, 100));
		assertEquals(HallEntry.CODEX, scene.at(177, 150));
		assertNull(scene.at(1, 1));
		HallScene.Fit fit = scene.fit(0, 20, 700, 392);
		assertEquals(2.0, fit.scale(), 1e-9);
		assertEquals(174, fit.px(fit.sx(174)), 0.5);
	}

	@Test
	void riftSceneMapsItsObjectsAndFires() throws IOException {
		HallScene scene = scene("hall_rift_bg");
		assertFalse(scene.mirror());
		assertFalse(scene.paintedPet());
		for (var e : scene.spots().entrySet()) {
			HallScene.Rect r = e.getValue().rect();
			assertTrue(r.x() >= 0 && r.y() >= 0 && r.x() + r.w() <= scene.width() && r.y() + r.h() <= scene.height(), e.getKey().name());
		}
		assertEquals(HallEntry.STATS, scene.at(175, 110));
		assertEquals(HallEntry.LEVELING, scene.at(175, 40));
		assertEquals(HallEntry.FAST_TRAVEL, scene.at(295, 90));
		assertEquals(HallEntry.CRAFTING, scene.at(300, 160));
		assertEquals(HallEntry.STORAGE, scene.at(40, 135));
		int[] px = pixels(scene, "hall_rift_bg");
		for (HallScene.Fire f : scene.fires()) {
			int lit = 0;
			for (boolean b : scene.mask(px, f)) lit += b ? 1 : 0;
			assertTrue(lit >= 20, f + " has only " + lit + " flame pixels");
		}
	}

	@Test
	void firesArePaintedAndQuenched() throws IOException {
		HallScene scene = scene();
		int[] px = pixels(scene);
		for (HallScene.Fire f : scene.fires()) {
			boolean[] mask = scene.mask(px, f);
			int lit = 0;
			for (boolean b : mask) lit += b ? 1 : 0;
			assertTrue(lit >= 20, f + " has only " + lit + " flame pixels");
			int[] palette = scene.palette(px, f, 10);
			assertTrue(HallScene.luma(palette[9]) > HallScene.luma(palette[0]));
			HallFire fire = new HallFire(f.rect().w(), f.rect().h(), mask, palette, 1);
			for (int i = 0; i < 40; i++) fire.step();
			int burning = 0;
			for (int y = 0; y < fire.h; y++) for (int x = 0; x < fire.w; x++) if (fire.burning(x, y)) burning++;
			assertTrue(burning >= lit / 4, f + " burns " + burning + " of " + lit);
		}
		scene.quench(px);
		for (HallScene.Fire f : scene.fires()) for (boolean b : scene.mask(px, f)) assertFalse(b);
	}

	@Test
	void wolfLeavesTheFloor() throws IOException {
		HallScene scene = scene();
		int[] px = pixels(scene);
		HallScene.Rect r = scene.pet();
		int before = fur(scene, px, r);
		scene.clearPet(px);
		assertTrue(before > 300, "wolf fur " + before);
		assertTrue(fur(scene, px, r) < before / 10, "fur left " + fur(scene, px, r));
	}

	private static int fur(HallScene scene, int[] px, HallScene.Rect r) {
		int n = 0;
		for (int y = r.y(); y < r.y() + r.h(); y++) for (int x = r.x(); x < r.x() + r.w(); x++) if (HallScene.fur(px[y * scene.width() + x])) n++;
		return n;
	}
}
