package br.com.crowrvo.loki.chronicle.domain;

import br.com.crowrvo.loki.chronicle.domain.Chronicle.Group;
import br.com.crowrvo.loki.chronicle.domain.Chronicle.Line;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class Journal {
	public static final int MAX = 400;
	private static final long SAME_MS = 10_000;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm"), DAY = DateTimeFormatter.ofPattern("EEE, MMM d", Locale.ENGLISH);

	public enum Kind {LOOT, LEVEL, COLLECTION, SLAYER, SEA_CREATURE, SOUL}

	public record Entry(long at, Kind kind, String text) {}

	public List<Entry> entries = new ArrayList<>();

	public boolean add(long at, Kind kind, String text) {
		for (int i = entries.size() - 1; i >= 0 && at - entries.get(i).at < SAME_MS; i--)
			if (entries.get(i).kind == kind && entries.get(i).text.equals(text)) return false;
		entries.add(new Entry(at, kind, text));
		if (entries.size() > MAX) entries.subList(0, entries.size() - MAX).clear();
		return true;
	}

	public List<Group> pages(ZoneId zone, long now) {
		List<Group> out = new ArrayList<>();
		LocalDate today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate(), day = null;
		List<Line> lines = null;
		for (int i = entries.size() - 1; i >= 0; i--) {
			Entry e = entries.get(i);
			var when = Instant.ofEpochMilli(e.at).atZone(zone);
			if (!when.toLocalDate().equals(day)) {
				day = when.toLocalDate();
				lines = new ArrayList<>();
				out.add(new Group(day.equals(today) ? "Today" : day.equals(today.minusDays(1)) ? "Yesterday" : DAY.format(day), lines));
			}
			lines.add(new Line(icon(e.kind) + e.text, "§8" + TIME.format(when)));
		}
		return out;
	}

	private static String icon(Kind kind) {
		return switch (kind) {
			case LOOT -> "§6✦ ";
			case LEVEL -> "§3▲ ";
			case COLLECTION -> "§e▲ ";
			case SLAYER -> "§4⚔ ";
			case SEA_CREATURE -> "§9≈ ";
			case SOUL -> "§d❂ ";
		};
	}
}
