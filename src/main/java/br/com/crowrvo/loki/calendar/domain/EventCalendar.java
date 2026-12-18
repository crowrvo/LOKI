package br.com.crowrvo.loki.calendar.domain;

import br.com.crowrvo.loki.chronicle.domain.Durations;
import br.com.crowrvo.loki.chronicle.domain.Durations.Duration;
import br.com.crowrvo.loki.shared.skyblock.domain.MenuSlot;
import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.List;

public record EventCalendar(List<Event> events, List<Extra> extras, Integer back, Integer close) {
	public record Event(int slot, String name, char color, long startsAt, long endsAt, String about, boolean running) {}

	public record Extra(int slot, String name) {}

	public static boolean is(String title) {
		return title.equals("Calendar and Events");
	}

	public static EventCalendar read(List<MenuSlot> slots, long now) {
		List<Event> events = new ArrayList<>();
		List<Extra> extras = new ArrayList<>();
		Integer back = null, close = null;
		for (MenuSlot s : slots) {
			String name = TabWidgets.strip(s.name()).strip();
			if (name.isEmpty() || s.item().endsWith("glass_pane")) continue;
			if (name.equals("Go Back")) back = s.slot();
			else if (name.equals("Close")) close = s.slot();
			else {
				Event e = event(s, name, now);
				if (e != null) events.add(e);
				else extras.add(new Extra(s.slot(), name));
			}
		}
		return new EventCalendar(List.copyOf(events), List.copyOf(extras), back, close);
	}

	private static Event event(MenuSlot s, String name, long now) {
		Duration starts = null, lasts = null, ends = null;
		StringBuilder about = new StringBuilder();
		boolean body = false;
		for (String raw : s.lore()) {
			String l = TabWidgets.strip(raw).strip();
			if (l.startsWith("Starts in:")) starts = Durations.parse(l.substring(10));
			else if (l.startsWith("Ends in:")) ends = Durations.parse(l.substring(8));
			else if (l.startsWith("Event lasts for")) lasts = Durations.parse(l.substring(15).replace("!", ""));
			else if (l.isEmpty()) body = about.length() > 0 ? false : starts != null || ends != null;
			else if (body) about.append(about.isEmpty() ? "" : " ").append(l);
		}
		if (starts == null && ends == null) return null;
		char color = s.name().length() > 1 && s.name().charAt(0) == '§' ? s.name().charAt(1) : 'f';
		long length = lasts == null ? 0 : lasts.seconds() * 1000;
		if (ends != null) return new Event(s.slot(), name, color, now, now + ends.seconds() * 1000, about.toString(), true);
		long start = now + starts.seconds() * 1000;
		return new Event(s.slot(), name, color, start, start + length, about.toString(), false);
	}
}
