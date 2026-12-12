package br.com.crowrvo.loki.chronicle.domain;

import br.com.crowrvo.loki.chronicle.domain.Journal.Kind;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

class JournalTest {
	private static final ZoneId UTC = ZoneOffset.UTC;

	private static long at(int day, int hour) {
		return LocalDateTime.of(2026, 12, day, hour, 30).toInstant(ZoneOffset.UTC).toEpochMilli();
	}

	@Test
	void groupsEntriesByDayNewestFirst() {
		Journal j = new Journal();
		j.add(at(5, 10), Kind.SOUL, "Fairy Soul in the Hub");
		j.add(at(8, 9), Kind.LEVEL, "Mining 24");
		j.add(at(9, 14), Kind.LOOT, "Judgement Core");
		var pages = j.pages(UTC, at(9, 20));
		assertEquals(3, pages.size());
		assertEquals("Today", pages.get(0).title());
		assertEquals("Yesterday", pages.get(1).title());
		assertEquals("Sat, Dec 5", pages.get(2).title());
		assertEquals("§6✦ Judgement Core", pages.get(0).lines().getFirst().label());
		assertEquals("§814:30", pages.get(0).lines().getFirst().value());
	}

	@Test
	void ignoresTheSameEventTwiceAndKeepsTheNewest() {
		Journal j = new Journal();
		j.add(1000, Kind.LEVEL, "Mining 24");
		assertFalse(j.add(5000, Kind.LEVEL, "Mining 24"));
		for (int i = 0; i < Journal.MAX + 10; i++) j.add(100_000L * i, Kind.LOOT, "Drop " + i);
		assertEquals(Journal.MAX, j.entries.size());
		assertEquals("Drop " + (Journal.MAX + 9), j.entries.getLast().text());
	}
}
