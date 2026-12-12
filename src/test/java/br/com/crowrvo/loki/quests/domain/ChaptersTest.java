package br.com.crowrvo.loki.quests.domain;

import br.com.crowrvo.loki.quests.domain.Chapters.Chapter;
import br.com.crowrvo.loki.quests.domain.Chapters.State;
import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ChaptersTest {
	private static Chapter golemforge() {
		var in = ChaptersTest.class.getResourceAsStream("/quests/golemforge_chapter_1.json");
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return Chapters.read(menu.get("title").getAsString().replaceAll("§.", ""), slots);
	}

	@Test
	void readsChapterMenu() {
		Chapter c = golemforge();
		assertEquals("Golemforge", c.island());
		assertEquals("I", c.number());
		assertEquals(7, c.tasks().size());
		assertEquals("Enter the Copper Mine", c.tasks().getFirst().name());
		assertEquals(State.TODO, c.tasks().getFirst().state());
		assertEquals(State.DONE, c.tasks().get(2).state());
		assertEquals(1, c.done());
		assertFalse(c.rewardsClaimed());
		assertTrue(c.tasks().get(4).hint().startsWith("You can find the Golemheart Mine"));
	}

	@Test
	void learnsChapterCommands() {
		Chapters book = new Chapters();
		assertEquals("chapters caverns", book.command("Deep Caverns"));
		assertEquals("chapters", book.command("Crimson Isle"));
		assertTrue(book.learn(List.of(new MenuSlot(24, "player_head", "§cCrimson Isle", List.of("§8/chapters crimson", "", "§7Progress...")))));
		assertEquals("chapters crimson", book.command("Crimson Isle"));
		assertFalse(book.learn(List.of(new MenuSlot(24, "player_head", "§cCrimson Isle", List.of("§8/chapters crimson")))));
		assertFalse(Chapters.claimable(golemforge()));
	}

	@Test
	void chatTicksTask() {
		Chapters book = new Chapters();
		book.put(golemforge());
		String msg = "\n  §b§lTASK COMPLETE\n    §6Golemforge§7 - §fChapter I\n    §r§7Enter the Copper Mine\n\n    §r§a§lREWARD";
		assertTrue(book.chat(msg));
		Chapter c = book.shown("Copper Mine", false).getFirst();
		assertEquals(State.CLAIM, c.tasks().getFirst().state());
		assertEquals(2, c.done());
		assertTrue(book.shown("Hub", false).isEmpty());
		assertEquals(1, book.shown("Hub", true).size());
	}

	@Test
	void chatAcrossSeparateLines() {
		Chapters book = new Chapters();
		book.put(golemforge());
		book.chat("§b§lTASK COMPLETE");
		book.chat("§6Golemforge§7 - §fChapter I");
		assertTrue(book.chat("§r§7Extract a Golemheart"));
	}

	@Test
	void trackerLines() {
		List<String> lines = Chapters.lines(golemforge(), 3);
		assertEquals(4, lines.size());
		assertTrue(lines.getFirst().contains("(1/7)"));
		assertTrue(lines.get(1).endsWith("Enter the Copper Mine"));
	}

	@Test
	void olderChapterDoesNotReplaceNewer() {
		Chapters book = new Chapters();
		Chapter one = golemforge();
		book.put(new Chapter("Golemforge", "II", one.tasks(), false));
		book.put(one);
		assertEquals("II", book.shown("Golemforge", false).getFirst().number());
		assertEquals(4, Chapters.roman("IV"));
	}

	@Test
	void survivesJson() {
		Chapters book = new Chapters();
		book.put(golemforge());
		Gson gson = new Gson();
		Chapters back = gson.fromJson(gson.toJson(book), Chapters.class);
		assertEquals(7, back.shown("Golemforge", false).getFirst().tasks().size());
	}
}
