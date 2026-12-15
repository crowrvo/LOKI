package br.com.crowrvo.loki.dialogue.domain;

import br.com.crowrvo.loki.shared.skyblock.domain.TabWidgets;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Conversation {
	private static final Pattern NPC = Pattern.compile("^§e\\[NPC] (?:§r)?((?:§.)*)(.+?)§r§f: (?:§r)?(.*)$");
	private static final String PHONE = "§b✆ ";
	private static final int KEEP = 4;
	private static final long SILENCE_MS = 3_000, CHOOSE_MS = 30_000;
	public static final double CHARS_PER_SECOND = 45;

	public record Line(String speaker, String color, String text, boolean phone, long at) {
		public String plain() {
			return TabWidgets.strip(text);
		}
	}

	public record Option(String label, String command) {}

	private final List<Line> lines = new ArrayList<>();
	private List<Option> options = List.of();
	private long offeredAt;

	public static Line parse(String legacy, long at) {
		Matcher m = NPC.matcher(legacy);
		if (!m.matches()) return null;
		String color = m.group(1).replace("§r", "");
		String text = m.group(3);
		boolean phone = text.startsWith(PHONE);
		if (phone) text = text.substring(PHONE.length()).replaceFirst("^§r", "");
		return new Line(TabWidgets.strip(m.group(2)).strip(), color.isEmpty() ? "§e" : color, text, phone, at);
	}

	public boolean add(Line line) {
		boolean fresh = lines.isEmpty() || !lines.getLast().speaker().equals(line.speaker());
		if (fresh) lines.clear();
		options = List.of();
		lines.add(line);
		while (lines.size() > KEEP) lines.removeFirst();
		return fresh;
	}

	public static boolean prompt(String plain) {
		return plain.strip().startsWith("Select an option:");
	}

	public void offer(List<Option> options, long at) {
		if (lines.isEmpty() || options.isEmpty()) return;
		this.options = List.copyOf(options);
		offeredAt = at;
	}

	public List<Option> options() {
		return options;
	}

	public void choose() {
		options = List.of();
	}

	public List<Line> lines() {
		return lines;
	}

	public Line last() {
		return lines.isEmpty() ? null : lines.getLast();
	}

	public void clear() {
		lines.clear();
		options = List.of();
	}

	public long endsAt() {
		Line last = last();
		if (last == null) return 0;
		long end = last.at() + (long) Math.ceil(last.plain().length() * 1000 / CHARS_PER_SECOND) + SILENCE_MS;
		return options.isEmpty() ? end : Math.max(end, offeredAt + CHOOSE_MS);
	}

	public boolean over(long now) {
		return lines.isEmpty() || now >= endsAt();
	}

	public static int typed(Line line, long now) {
		return (int) Math.min(line.plain().length(), Math.max(0, now - line.at()) * CHARS_PER_SECOND / 1000);
	}
}
