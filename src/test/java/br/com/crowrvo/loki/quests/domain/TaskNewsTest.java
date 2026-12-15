package br.com.crowrvo.loki.quests.domain;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class TaskNewsTest {
	private static TaskNews.News run(TaskNews news, String... lines) {
		TaskNews.News out = null;
		for (String line : lines) {
			TaskNews.News n = news.feed(line, 1000);
			if (n != null) out = n;
		}
		return out;
	}

	@Test
	void readsATaskWithItsReward() {
		TaskNews.News n = run(new TaskNews(), "  §b§lTASK COMPLETE", "    §6Golemforge§7 - §fChapter I", "    §r§7Buy a Better Pickaxe", "",
				"    §r§a§lREWARD", "    §r§7§8+§3100 §7Mining Experience", "", "  §6§lCLICK TO CLAIM", "");
		assertEquals(new TaskNews.News(TaskNews.Kind.TASK, "Golemforge", "Chapter I", "Buy a Better Pickaxe", List.of("§7§8+§3100 §7Mining Experience")), n);
	}

	@Test
	void readsAChapterUntilTheClosingBar() {
		TaskNews.News n = run(new TaskNews(), "§b§l▬▬▬▬▬▬", "  §r§b§lCHAPTER COMPLETE", "    §r§6Golemforge§r§7 - §r§fChapter I", "",
				"    §r§a§lREWARDS", "    §r§fChapter II", "    §r§7§9Travel Scroll to the Golemforge", "    §r§7§8+§b5 SkyBlock XP", "§b§l▬▬▬▬▬▬");
		assertEquals(TaskNews.Kind.CHAPTER, n.kind());
		assertNull(n.task());
		assertEquals(List.of("§fChapter II", "§7§9Travel Scroll to the Golemforge", "§7§8+§b5 SkyBlock XP"), n.rewards());
	}

	@Test
	void flushesWhenTheBlockNeverCloses() {
		TaskNews news = new TaskNews();
		assertNull(run(news, "  §b§lTASK COMPLETE", "    §6Deep Caverns§7 - §fChapter III", "    §r§7Enter Slimehill"));
		assertNull(news.flush(2000));
		assertEquals("Enter Slimehill", news.flush(3000).task());
	}

	@Test
	void ignoresOtherChat() {
		assertNull(run(new TaskNews(), "§aYou bought §r§fBeginner Mining Sack§r§a!", "    §6Golemforge§7 - §fChapter I"));
	}
}
