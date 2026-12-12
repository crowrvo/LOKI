package br.com.crowrvo.loki.profiles.domain;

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

class ProfileCardTest {
	static List<ProfileCard> cards() {
		var in = ProfileCardTest.class.getResourceAsStream("/profiles/profile_management.json");
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<ProfileCard> out = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			ProfileCard c = ProfileCard.parse(o.get("slot").getAsInt(), o.get("name").getAsString(), lore);
			if (c != null) out.add(c);
		}
		return out;
	}

	@Test
	void readsProfileManagement() {
		List<ProfileCard> cards = cards();
		assertEquals(List.of(ProfileCard.Kind.PROFILE, ProfileCard.Kind.EMPTY, ProfileCard.Kind.EMPTY, ProfileCard.Kind.LOCKED),
				cards.stream().map(ProfileCard::kind).toList());
		ProfileCard peach = cards.getFirst();
		assertEquals("Peach", peach.name());
		assertEquals("Ironman", peach.mode());
		assertTrue(peach.current());
		assertEquals(11, peach.skills().size());
		assertEquals(new ProfileCard.Skill("Combat", 60), peach.skills().getFirst());
		assertEquals("98.9%", peach.collection());
		assertEquals("95%", peach.recipes());
		assertEquals(List.of("Mantid Fermento Helmet", "Mantid Fermento Chestplate", "Mantid Fermento Leggings", "Mantid Squash Boots"),
				peach.armor().stream().map(TabWidgets::strip).toList());
		assertEquals("1,367,092.4", peach.purse());
		assertEquals("3 years, 5 months", peach.age());
		assertEquals("3.4 years", peach.ageShort());
		assertEquals(1, peach.coop().size());
		assertEquals("2,750 SkyBlock Gems", TabWidgets.strip(cards.get(3).cost()));
		assertEquals(List.of("Combat", "Mining", "Enchanting"), peach.top(3).stream().map(ProfileCard.Skill::name).toList());
	}

	@Test
	void notesSurviveJson() {
		ProfileBook book = new ProfileBook();
		ProfileCard peach = cards().getFirst();
		assertTrue(book.remember(peach));
		assertFalse(book.remember(peach));
		book.note("Peach").nick = "Main";
		book.cycleColor("Peach", 1);
		ProfileBook back = ProfileBook.fromJson(book.toJson());
		assertEquals(peach, back.note("Peach").card);
		assertEquals('e', back.note("Peach").color);
		assertEquals("§eMain §8(Peach)", back.display("Peach"));
		assertEquals("Tomato", back.display("Tomato"));
	}
}
