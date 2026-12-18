package br.com.crowrvo.loki.calendar.domain;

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

class EventCalendarTest {
	private static final long NOW = 1_000_000L;

	static EventCalendar menu() {
		var in = EventCalendarTest.class.getResourceAsStream("/calendar/calendar.json");
		JsonObject menu = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		List<MenuSlot> slots = new ArrayList<>();
		for (JsonElement e : menu.getAsJsonArray("slots")) {
			JsonObject o = e.getAsJsonObject();
			List<String> lore = new ArrayList<>();
			if (o.has("lore")) o.getAsJsonArray("lore").forEach(l -> lore.add(l.getAsString()));
			slots.add(new MenuSlot(o.get("slot").getAsInt(), o.get("item").getAsString(), o.get("name").getAsString(), lore));
		}
		return EventCalendar.read(slots, NOW);
	}

	@Test
	void readsEventsAsStartTimes() {
		EventCalendar c = menu();
		assertEquals(14, c.events().size());
		var spooky = c.events().get(0);
		assertEquals("535th Spooky Festival", spooky.name());
		assertEquals('6', spooky.color());
		assertEquals(NOW + (6 * 3600 + 32 * 60 + 41) * 1000L, spooky.startsAt());
		assertEquals(spooky.startsAt() + 3600_000L, spooky.endsAt());
		assertTrue(spooky.about().startsWith("Autumn is in full swing"));
		var hoppity = c.events().stream().filter(e -> e.name().contains("Hoppity")).findFirst().orElseThrow();
		assertEquals(hoppity.startsAt() + (31 * 3600) * 1000L, hoppity.endsAt());
	}

	@Test
	void keepsTheOtherButtons() {
		EventCalendar c = menu();
		assertEquals(39, c.back());
		assertEquals(40, c.close());
		assertTrue(c.extras().stream().anyMatch(e -> e.name().equals("Calendar") && e.slot() == 41));
		assertTrue(c.extras().stream().anyMatch(e -> e.name().equals("Mayor Marina")));
	}
}
