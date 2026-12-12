package br.com.crowrvo.loki.discovery.domain;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class DiscoveriesTest {
	@Test
	void readsTheTitle() {
		assertTrue(Discoveries.banner("§6§lNEW AREA DISCOVERED!"));
		assertFalse(Discoveries.banner("§6§lNEW AREA"));
		assertEquals(new Discoveries.Area("§b", "Village"), Discoveries.area("§bVillage"));
		assertEquals(new Discoveries.Area("§6", "Mining District"), Discoveries.area("§r§6Mining District"));
		assertEquals(new Discoveries.Area("§f", "Hub"), Discoveries.area("Hub"));
		assertNull(Discoveries.area("§b "));
	}

	@Test
	void readsTheTipsFromChat() {
		Discoveries.Notes notes = new Discoveries.Notes();
		List<String> tips = new ArrayList<>();
		for (String line : List.of("§7Unrelated ■ line", "", " §r§6§lNEW AREA DISCOVERED!", "  §r§7 §r§6Mining District", "",
				"§7   ■ §r§fTalk to the Lazy Miner§r§f.", "§7   ■ §r§fPurchase Mining Tools §r§ffrom the §r§6Mining Merchant§r§f.", "",
				"§7   ■ §r§fnot a tip")) {
			String tip = notes.feed(line);
			if (tip != null) tips.add(tip);
		}
		assertEquals(List.of("§fTalk to the Lazy Miner§r§f.", "§fPurchase Mining Tools §r§ffrom the §r§6Mining Merchant§r§f."), tips);
	}

	@Test
	void stopsWhenThereAreNoTips() {
		Discoveries.Notes notes = new Discoveries.Notes();
		notes.feed(" §r§6§lNEW AREA DISCOVERED!");
		notes.feed("  §r§7 §r§bVillage");
		notes.feed("");
		assertNull(notes.feed("§aYou picked up something"));
		assertNull(notes.feed("§7   ■ §r§fstray"));
	}
}
